# Clipper — Android YouTube Video Clipper

Clipper, YouTube videolarından belirlenen zaman aralıklarını keserek bağımsız MP4 klip dosyaları üreten, tamamen cihaz üzerinde çalışan (yerel) bir Android uygulamasıdır. Hiçbir video, çerez (`cookies.txt`) veya kullanıcı verisi harici sunucuya gönderilmez.

- **Paket Adı:** `com.swlxzy.clipper`
- **Platform:** Android (Kotlin + XML Views)
- **Min SDK:** API 26 (Android 8.0) / **Target SDK:** API 35
- **Varsayılan Dil:** Türkçe (`values/strings.xml`), İngilizce şablon (`values-en/strings.xml`)
- **Lisans:** MIT

---

## Doğrulanmış Bileşen Sürümleri

Proje oluşturulmadan önce tüm bağımlılık adları ve sürümleri resmi kaynaklardan doğrulanmıştır:

| Bileşen | Doğrulanmış Paket / Sürüm | Not |
|---|---|---|
| **Chaquopy** | `com.chaquo.python` `17.2.0` | Python `3.13` desteği, 16 KB sayfa boyutu uyumlu, AGP `7.3.x–9.5.x` uyumlu |
| **FFmpegKit** | `dev.ffmpegkit-maintained:ffmpeg-kit-min` `8.1.9` | `arthenica/ffmpeg-kit` emekli edildiği için (`arthenica/ffmpeg-kit-next` yalnızca Nix/yerel derleme sunuyor) Maven Central'daki aktif LGPL 3.0 fork kullanılmıştır (16 KB sayfa boyutu + MediaCodec desteği) |
| **yt-dlp** | `yt-dlp` `2026.12.12` (PyPI) | Saf Python; uygulama içinden dinamik olarak güncellenebilir |
| **yt-dlp-ejs** | `yt-dlp-ejs` `0.9.0` (PyPI) | YouTube EJS challenge çözücü betikleri |
| **QuickJS-NG** | `quickjs-ng/quickjs` `v0.18.0` | GitHub Actions üzerinde NDK ile `libqjs.so` olarak derlenir |
| **Android NDK** | `30.0.16248370` (r30 LTS) | 16 KB sayfa boyutu hizalaması |
| **AGP / Gradle / Kotlin** | AGP `8.7.3` · Gradle `8.11.1` · Kotlin `2.1.0` | Java 17 hedefi |

---

## Mimari ve Android 10+ W^X Uyumu

- **W^X Politikası:** Android 10 ve üzerinde uygulamalar kendi yazılabilir dizinlerinden çalıştırılabilir ikili (executable binary) başlatamaz. Bu nedenle:
  - **QuickJS-NG (`libqjs.so`):** `jniLibs/arm64-v8a/libqjs.so` olarak APK içinde paketlenir ve `android:extractNativeLibs="true"` ile `nativeLibraryDir` dizinine çıkarılır. `yt-dlp`, `--js-runtimes quickjs:<nativeLibraryDir>/libqjs.so` parametresi ile çalıştırır.
  - **FFmpeg:** `dev.ffmpegkit-maintained:ffmpeg-kit-min` native `.so` kütüphaneleriyle APK içinde gelir.
  - **yt-dlp & yt-dlp-ejs:** Saf Python paketleri olduğu için `filesDir/ytdlp_dynamic/active` dizinine indirilip `sys.path` başına eklenerek dinamik olarak güncellenebilir.
- **APK Boyutu Stratejisi:** `arm64-v8a` ABI split ve LGPL minimal FFmpeg (`ffmpeg-kit-min`) kullanılarak temel APK boyutu ~30-40 MB aralığında tutulur.
- **Kesim Stratejisi:** Öncelik `-ss ... -i ... -t ... -c copy` (stream copy) ile kayıpsız ve hızlı kesimdir. Hassas kesim gerektiğinde önce donanım `h264_mediacodec`, desteklenmiyorsa yazılımsal `mpeg4` fallback kullanılır.
- **Güvenli Çerez Saklama:** `cookies.txt` Netscape formatında doğrulanır ve Android Keystore (AES-256-GCM) ile şifrelenerek saklanır; loglara yazılmaz.
- **Arka Plan Güvenilirliği:** İndirme, kesim ve SAF aktarımı `WorkManager` + `ForegroundService` (`dataSync`) üzerinden yürütülür.

---

## GitHub Actions ile Derleme ve Release (Önerilen)

Tüm derleme, test, native `.so` üretimi ve imzalı release süreçleri `.github/workflows/` altındaki iş akışlarıyla otomatikleştirilmiştir:

1. **`native-dependencies.yml`**
   - `quickjs-ng` (`v0.18.0`) kaynağını NDK `30.0.16248370` ile `arm64-v8a` için derler ve `app/src/main/jniLibs/arm64-v8a/libqjs.so` dosyasını üretir.
   - `actions/cache@v4` ile önbellekler (`quickjs-ng-v0.18.0-ndk-30.0.16248370-arm64-v8a-16kb`). Sürüm veya NDK değişmedikçe yeniden derlenmez.
2. **`build.yml`**
   - `main` dalına push, PR veya manuel tetiklemede (`workflow_dispatch`) çalışır.
   - Birim testleri (`testDebugUnitTest`) ve Debug APK (`assembleDebug`) derlemesini çalıştırır; çıktıyı 3 gün saklar (`retention-days: 3`).
3. **`release.yml`**
   - `v*` etiketlerinde (ör. `v1.0.0`) veya manuel tetiklemede çalışır.
   - Aşağıdaki 4 GitHub Secret'ın tanımlı olduğunu doğrular; biri bile eksikse derlemeyi durdurur (**debug key ile release imzalama kesinlikle yapılmaz**).
   - Keystore'u geçici dosyaya çözer, `assembleRelease` ile imzalı APK üretir, geçici keystore dosyasını `always()` adımında siler, temiz `Clipper.zip` arşivini (`git archive`) oluşturur ve GitHub Releases'e yükler.

### GitHub Secrets Kurulumu

Yeni bir release imzalama anahtarı (keystore) oluşturmak için yerel makinenizde:

```bash
keytool -genkeypair -v -keystore clipper-release.jks -alias clipper \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 clipper-release.jks > keystore.b64.txt
```

GitHub deponuzda **Settings → Secrets and variables → Actions** altına şu 4 sırrı ekleyin:

- `KEYSTORE_BASE64`: `keystore.b64.txt` içeriği
- `KEYSTORE_PASSWORD`: Keystore parolası
- `KEY_ALIAS`: Anahtar takma adı (ör. `clipper`)
- `KEY_PASSWORD`: Anahtar parolası

> **İmza Sürekliliği:** Uygulamayı cihazda eski sürümün üzerine sorunsuz güncelleyebilmek için tüm `v*` sürümlerinde aynı keystore dosyasını kullanın. Keystore dosyasını asla Git deposuna eklemeyin.

---

## Termux / Yerel Ortamda `.so` Derleme (Alternatif)

GitHub Actions yerine yerel olarak `libqjs.so` üretmek isterseniz Android NDK (`30.0.16248370`) ve CMake ile:

```bash
git clone --depth 1 --branch v0.18.0 https://github.com/quickjs-ng/quickjs.git
cmake -S quickjs -B build-qjs \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-26 \
  -DCMAKE_BUILD_TYPE=Release \
  -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON \
  -DQJS_BUILD_CLI=ON
cmake --build build-qjs --target qjs -j4
mkdir -p app/src/main/jniLibs/arm64-v8a
cp build-qjs/qjs app/src/main/jniLibs/arm64-v8a/libqjs.so
```

---

## yt-dlp Dinamik Güncelleme Mantığı

**Ayarlar → yt-dlp'yi Güncelle** düğmesine basıldığında:
1. PyPI JSON API üzerinden `yt-dlp` ve `yt-dlp-ejs` için en güncel `py3-none-any.whl` bağlantıları ve `SHA-256` özetleri alınır.
2. Paketler HTTPS üzerinden indirilir ve `SHA-256` doğrulamasından geçirilir.
3. Doğrulanan paketler geçici klasöre açılır, atomik olarak `filesDir/ytdlp_dynamic/active` dizinine alınır ve `import yt_dlp` ile test edilir.
4. Herhangi bir hata durumunda yedek geri yüklenir; mevcut çalışan sürüm korunur.
