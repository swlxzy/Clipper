# Chaquopy
-keep class com.chaquo.python.** { *; }
-dontwarn com.chaquo.python.**

# FFmpegKit
-keep class com.arthenica.ffmpegkit.** { *; }
-dontwarn com.arthenica.ffmpegkit.**

# WebView JS Bridge
-keepclassmembers class com.swlxzy.clipper.ui.home.MainActivity$YouTubeJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
