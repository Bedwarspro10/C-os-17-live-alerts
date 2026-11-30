# Live Alerts — ColorOS 17 Seedling music card port

Open this project folder in Android Studio with JDK 17. The project pins Gradle 8.13 in `gradle/wrapper/gradle-wrapper.properties`, but the supplied project does not contain `gradlew` or `gradle-wrapper.jar`; use Android Studio's Gradle sync or provide a compatible Gradle wrapper before command-line builds.

## First run

1. Grant Display over other apps, Notification access, and unrestricted battery use. Accessibility is optional for the lock-screen bridge.
2. Use **Test alerts → Full stack** to check the existing alert cards and stack behavior.
3. Start playback in a media app and expand the media alert to exercise the Seedling music card.

## OEM port files

- `app/src/main/java/com/livealerts/capsule/ui/SeedlingMediaCardView.kt` — active card host and session binding.
- `app/src/main/java/com/livealerts/capsule/ui/SeedlingShaderViews.kt` — active progress-glow and MultiLight V-light Android hosts.
- `app/src/main/res/raw/seedling_progress_conic.agsl` — original COUI card progress shader.
- `app/src/main/res/raw/seedling_multilight.agsl` — original OEM MultiLight shader.
- `app/src/main/res/raw/seedling_*.json` — player Lottie animations reused from `MediaControl.upk`.
- `app/src/main/res/drawable/seedling_*.xml` — control and fallback vectors.
- `OEM_SOURCE_REFERENCE/` — original `MediaControl.upk` and extracted source assets for provenance; this folder is outside Android source sets and is not packaged into the APK.

## Documentation

- `OEM_PORT_AUDIT.md` — source path tracing, direct/adapted/reference-only/rebuilt classification, exact parameters and limitations.
- `SOURCE_MAP.md` — active app runtime path and OEM source-to-app mapping.
- `IMPLEMENTATION_REPORT.md` — project integration and test status.
- `OEM_FILE_CHANGE_MANIFEST.txt` — exact added/modified paths relative to the supplied project ZIP.

**Important:** the project has passed archive, XML/JSON and file-identity checks, but has not been compiled or tested on the Motorola device. Do not treat this ZIP as a verified APK or a guaranteed pixel-identical rendering yet. RuntimeShader rendering requires Android API 33 or newer for the OEM glow and V-light effects.

## OEM port verification boundary

The OEM source-reference archive is not counted as code integration. Only Kotlin under `app/src/main/java`, Android resources under `app/src/main/res`, and Gradle integration in the app module are part of the active app implementation. The source manifest distinguishes those app files from the separate reference material. This source-level port has not been compiled or device-tested because the supplied project has no Gradle wrapper script/JAR and this environment has no installed Gradle or Android SDK.
