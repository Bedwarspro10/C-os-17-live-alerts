-keep class com.livealerts.capsule.service.** { *; }
-keep class com.airbnb.lottie.** { *; }

# OEM libgaussgraphic.so JNI bridge: class, package and native method names must survive minification.
-keep class com.oplus.launcher.graphic.GaussianBlur { *; }
