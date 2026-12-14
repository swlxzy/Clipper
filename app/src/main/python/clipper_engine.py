import hashlib
import json
import os
import shutil
import ssl
import sys
import urllib.request
import zipfile
from typing import Any, Callable, Optional

try:
    import certifi
except ImportError:
    certifi = None

ALLOWED_RESOLUTIONS = (2160, 1440, 1080, 720, 480, 360)


def _ensure_dynamic_path(dynamic_dir: Optional[str]) -> bool:
    if not dynamic_dir:
        return False
    active_dir = os.path.join(dynamic_dir, "active")
    if os.path.isdir(active_dir):
        if active_dir not in sys.path:
            sys.path.insert(0, active_dir)
        return True
    return False


def _reload_yt_dlp():
    for mod_name in list(sys.modules.keys()):
        if mod_name == "yt_dlp" or mod_name.startswith("yt_dlp.") or mod_name == "yt_dlp_ejs" or mod_name.startswith("yt_dlp_ejs."):
            del sys.modules[mod_name]
    import yt_dlp  # noqa: F401
    return sys.modules["yt_dlp"]


def get_versions(dynamic_dir: Optional[str] = None) -> str:
    is_dynamic = _ensure_dynamic_path(dynamic_dir)
    yt_dlp = _reload_yt_dlp()
    yt_dlp_version = getattr(yt_dlp.version, "__version__", "unknown")
    ejs_version = "unknown"
    try:
        import yt_dlp_ejs  # type: ignore
        ejs_version = getattr(yt_dlp_ejs, "__version__", "installed")
    except Exception:
        ejs_version = "unavailable"
    return json.dumps({
        "yt_dlp": yt_dlp_version,
        "yt_dlp_ejs": ejs_version,
        "is_dynamic": is_dynamic,
    })


def _build_base_opts(
    cookies_path: Optional[str],
    qjs_path: Optional[str],
) -> dict[str, Any]:
    opts: dict[str, Any] = {
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
        "nocheckcertificate": False,
        "socket_timeout": 20,
        "retries": 2,
    }
    if cookies_path and os.path.isfile(cookies_path):
        opts["cookiefile"] = cookies_path
    if qjs_path and os.path.isfile(qjs_path):
        opts["js_runtimes"] = {"quickjs": {"path": qjs_path}}
    return opts


def _classify_error(exc: Exception) -> tuple[str, str]:
    msg = str(exc)
    lower = msg.lower()
    if "sign in" in lower or "confirm you're not a bot" in lower or "cookies" in lower:
        return "VIDEO_RESTRICTED", msg
    if "private video" in lower or "members-only" in lower or "age" in lower or "unavailable" in lower:
        return "VIDEO_RESTRICTED", msg
    if "cookie" in lower and ("invalid" in lower or "parse" in lower):
        return "INVALID_COOKIES", msg
    if "timed out" in lower or "network" in lower or "getaddrinfo" in lower or "connection" in lower or "ssl" in lower:
        return "NETWORK_ERROR", msg
    return "INFO_FETCH_FAILED", msg


def _codec_score(vcodec: Optional[str], ext: Optional[str]) -> int:
    vc = (vcodec or "").lower()
    ex = (ext or "").lower()
    score = 0
    if "avc1" in vc or "h264" in vc:
        score += 30
    elif "vp9" in vc or "vp09" in vc:
        score += 20
    elif "av01" in vc:
        score += 10
    if ex == "mp4":
        score += 5
    return score


def fetch_video_info(
    url: str,
    cookies_path: Optional[str] = None,
    qjs_path: Optional[str] = None,
    dynamic_dir: Optional[str] = None,
) -> str:
    _ensure_dynamic_path(dynamic_dir)
    yt_dlp = _reload_yt_dlp()

    opts = _build_base_opts(cookies_path, qjs_path)
    opts["skip_download"] = True

    try:
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url, download=False)
            if not info:
                return json.dumps({"ok": False, "error_code": "INFO_FETCH_FAILED", "error_detail": "Empty info"})

            formats = info.get("formats") or []
            available_heights: dict[int, dict[str, Any]] = {}

            for fmt in formats:
                vcodec = fmt.get("vcodec")
                if not vcodec or vcodec == "none":
                    continue
                height = fmt.get("height")
                if not isinstance(height, int) or height <= 0 or height > 2160:
                    continue

                matched_res = None
                for res in ALLOWED_RESOLUTIONS:
                    if height == res:
                        matched_res = res
                        break
                if matched_res is None:
                    continue

                score = _codec_score(vcodec, fmt.get("ext"))
                existing = available_heights.get(matched_res)
                if existing is None or score > existing["score"]:
                    available_heights[matched_res] = {
                        "height": matched_res,
                        "label": f"{matched_res}p",
                        "vcodec": vcodec,
                        "ext": fmt.get("ext") or "mp4",
                        "fps": fmt.get("fps") or 0,
                        "filesize": fmt.get("filesize") or fmt.get("filesize_approx") or 0,
                        "score": score,
                    }

            sorted_resolutions = [
                available_heights[h] for h in sorted(available_heights.keys(), reverse=True)
            ]

            return json.dumps({
                "ok": True,
                "id": info.get("id") or "",
                "title": info.get("title") or "YouTube Video",
                "duration": int(info.get("duration") or 0),
                "thumbnail": info.get("thumbnail") or "",
                "uploader": info.get("uploader") or "",
                "playable_in_embed": bool(info.get("playable_in_embed", True)),
                "resolutions": sorted_resolutions,
            })
    except Exception as exc:
        code, detail = _classify_error(exc)
        return json.dumps({"ok": False, "error_code": code, "error_detail": detail})


class _DownloadCancelled(Exception):
    pass


def download_for_clip(
    url: str,
    max_height: int,
    output_dir: str,
    cookies_path: Optional[str] = None,
    qjs_path: Optional[str] = None,
    dynamic_dir: Optional[str] = None,
    progress_cb: Optional[Callable[[float, str], None]] = None,
    cancel_check_cb: Optional[Callable[[], bool]] = None,
) -> str:
    _ensure_dynamic_path(dynamic_dir)
    yt_dlp = _reload_yt_dlp()

    os.makedirs(output_dir, exist_ok=True)
    effective_max = min(max_height, 2160) if max_height > 0 else 2160

    downloaded_files: list[str] = []

    def _hook(d: dict[str, Any]) -> None:
        if cancel_check_cb and cancel_check_cb():
            raise _DownloadCancelled("Cancelled by user")
        status = d.get("status")
        if status == "downloading":
            total = d.get("total_bytes") or d.get("total_bytes_estimate") or 0
            downloaded = d.get("downloaded_bytes") or 0
            pct = (downloaded * 100.0 / total) if total > 0 else 0.0
            speed_str = d.get("_speed_str") or ""
            if progress_cb:
                progress_cb(min(100.0, max(0.0, pct)), str(speed_str).strip())
        elif status == "finished":
            fname = d.get("filename")
            if fname and fname not in downloaded_files:
                downloaded_files.append(fname)

    # Prefer separate video (H.264/MP4 first for fast stream-copy) + audio (M4A/AAC first),
    # without invoking external ffmpeg binary inside yt-dlp. FFmpegKit will mux+clip in 1 pass.
    format_spec = (
        f"bestvideo[height<={effective_max}][vcodec^=avc1]+bestaudio[ext=m4a]/"
        f"bestvideo[height<={effective_max}][ext=mp4]+bestaudio[ext=m4a]/"
        f"bestvideo[height<={effective_max}]+bestaudio/"
        f"best[height<={effective_max}]"
    )

    opts = _build_base_opts(cookies_path, qjs_path)
    opts["format"] = format_spec
    opts["outtmpl"] = os.path.join(output_dir, "%(id)s_%(format_id)s.%(ext)s")
    opts["progress_hooks"] = [_hook]
    opts["postprocessors"] = []
    # Prevent yt-dlp from attempting to invoke external ffmpeg merge
    opts["allow_unplayable_formats"] = False

    # Override ydl._ffmpeg_location check by disabling postprocessor merge:
    # When format has '+', yt-dlp checks for ffmpeg before downloading unless we download
    # video and audio separately if ffmpeg is absent. Let's handle both cleanly!
    try:
        with yt_dlp.YoutubeDL({**opts, "skip_download": True}) as probe_ydl:
            info = probe_ydl.extract_info(url, download=False)
            if not info:
                return json.dumps({"ok": False, "error_code": "INFO_FETCH_FAILED", "error_detail": "Empty info"})

        requested = info.get("requested_formats")
        if requested and len(requested) >= 2:
            # Download video stream and audio stream individually so yt-dlp never looks for ffmpeg CLI
            video_fmt_id = requested[0]["format_id"]
            audio_fmt_id = requested[1]["format_id"]

            v_opts = {**opts, "format": video_fmt_id, "outtmpl": os.path.join(output_dir, "stream_video.%(ext)s")}
            with yt_dlp.YoutubeDL(v_opts) as ydl_v:
                ydl_v.download([url])

            if cancel_check_cb and cancel_check_cb():
                raise _DownloadCancelled("Cancelled by user")

            a_opts = {**opts, "format": audio_fmt_id, "outtmpl": os.path.join(output_dir, "stream_audio.%(ext)s")}
            with yt_dlp.YoutubeDL(a_opts) as ydl_a:
                ydl_a.download([url])

            video_path = next((f for f in downloaded_files if "stream_video." in os.path.basename(f)), None)
            audio_path = next((f for f in downloaded_files if "stream_audio." in os.path.basename(f)), None)

            if not video_path or not os.path.isfile(video_path):
                return json.dumps({"ok": False, "error_code": "DOWNLOAD_FAILED", "error_detail": "Video stream missing"})

            return json.dumps({
                "ok": True,
                "video_path": video_path,
                "audio_path": audio_path if (audio_path and os.path.isfile(audio_path)) else None,
                "title": info.get("title") or "Clip",
                "height": requested[0].get("height") or effective_max,
            })
        else:
            # Single muxed format
            s_opts = {**opts, "format": f"best[height<={effective_max}]", "outtmpl": os.path.join(output_dir, "stream_muxed.%(ext)s")}
            with yt_dlp.YoutubeDL(s_opts) as ydl_s:
                ydl_s.download([url])

            video_path = downloaded_files[0] if downloaded_files else None
            if not video_path or not os.path.isfile(video_path):
                return json.dumps({"ok": False, "error_code": "DOWNLOAD_FAILED", "error_detail": "Muxed stream missing"})

            return json.dumps({
                "ok": True,
                "video_path": video_path,
                "audio_path": None,
                "title": info.get("title") or "Clip",
                "height": info.get("height") or effective_max,
            })

    except _DownloadCancelled:
        return json.dumps({"ok": False, "error_code": "CANCELLED", "error_detail": "Cancelled"})
    except Exception as exc:
        code, detail = _classify_error(exc)
        return json.dumps({"ok": False, "error_code": code, "error_detail": detail})


def _fetch_pypi_wheel_info(package_name: str, ssl_ctx: ssl.SSLContext) -> tuple[str, str, str]:
    api_url = f"https://pypi.org/pypi/{package_name}/json"
    req = urllib.request.Request(api_url, headers={"User-Agent": "Clipper-Android/1.0"})
    with urllib.request.urlopen(req, context=ssl_ctx, timeout=20) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    version = data["info"]["version"]
    for file_entry in data.get("urls", []):
        if file_entry.get("packagetype") == "bdist_wheel" and file_entry.get("filename", "").endswith("py3-none-any.whl"):
            return version, file_entry["url"], file_entry["digests"]["sha256"]
    raise RuntimeError(f"No pure-Python wheel found for {package_name}")


def _download_and_verify(url: str, expected_sha256: str, dest_path: str, ssl_ctx: ssl.SSLContext) -> None:
    req = urllib.request.Request(url, headers={"User-Agent": "Clipper-Android/1.0"})
    sha = hashlib.sha256()
    with urllib.request.urlopen(req, context=ssl_ctx, timeout=60) as resp, open(dest_path, "wb") as f:
        while True:
            chunk = resp.read(65536)
            if not chunk:
                break
            sha.update(chunk)
            f.write(chunk)
    actual = sha.hexdigest().lower()
    if actual != expected_sha256.lower():
        raise RuntimeError(f"SHA-256 mismatch: expected {expected_sha256}, got {actual}")


def update_yt_dlp(dynamic_root_dir: str) -> str:
    os.makedirs(dynamic_root_dir, exist_ok=True)
    staging_dir = os.path.join(dynamic_root_dir, "staging")
    active_dir = os.path.join(dynamic_root_dir, "active")
    backup_dir = os.path.join(dynamic_root_dir, "backup")

    if os.path.exists(staging_dir):
        shutil.rmtree(staging_dir, ignore_errors=True)
    os.makedirs(staging_dir, exist_ok=True)

    ssl_ctx = ssl.create_default_context(cafile=certifi.where()) if certifi else ssl.create_default_context()

    try:
        ytdlp_ver, ytdlp_url, ytdlp_sha = _fetch_pypi_wheel_info("yt-dlp", ssl_ctx)
        ejs_ver, ejs_url, ejs_sha = _fetch_pypi_wheel_info("yt-dlp-ejs", ssl_ctx)

        ytdlp_whl = os.path.join(staging_dir, "yt_dlp.whl")
        ejs_whl = os.path.join(staging_dir, "yt_dlp_ejs.whl")

        _download_and_verify(ytdlp_url, ytdlp_sha, ytdlp_whl, ssl_ctx)
        _download_and_verify(ejs_url, ejs_sha, ejs_whl, ssl_ctx)

        extract_dir = os.path.join(staging_dir, "pkg")
        os.makedirs(extract_dir, exist_ok=True)

        with zipfile.ZipFile(ytdlp_whl, "r") as zf:
            zf.extractall(extract_dir)
        with zipfile.ZipFile(ejs_whl, "r") as zf:
            zf.extractall(extract_dir)

        # Atomic-like swap with rollback safety
        if os.path.exists(backup_dir):
            shutil.rmtree(backup_dir, ignore_errors=True)
        if os.path.exists(active_dir):
            os.rename(active_dir, backup_dir)

        os.rename(extract_dir, active_dir)

        # Verify import works
        _ensure_dynamic_path(dynamic_root_dir)
        _reload_yt_dlp()

        # Cleanup backup and staging
        if os.path.exists(backup_dir):
            shutil.rmtree(backup_dir, ignore_errors=True)
        shutil.rmtree(staging_dir, ignore_errors=True)

        return json.dumps({
            "ok": True,
            "yt_dlp": ytdlp_ver,
            "yt_dlp_ejs": ejs_ver,
        })
    except Exception as exc:
        # Rollback on failure so existing working version is preserved
        if not os.path.exists(active_dir) and os.path.exists(backup_dir):
            os.rename(backup_dir, active_dir)
        shutil.rmtree(staging_dir, ignore_errors=True)
        return json.dumps({
            "ok": False,
            "error_code": "YTDLP_UPDATE_FAILED",
            "error_detail": str(exc),
        })
