# ColorOS 17 Seedling Music Live Alert — implementation report

**Current project:** this report describes the current contents of this project ZIP, not the earlier short-route media-card package.

## Scope
The project has been narrowed to the ColorOS Seedling Music Live Alert: one live music-session model drives the compact camera-cutout capsule and the horizontal expanded card. The existing app-owned overlay, permissions and accessibility/lock-screen plumbing are retained. Non-music notification events are not routed to the UI.

## OEM source work
The current `OEM_PORT_AUDIT.md` is the detailed source/portability report. Highlights:
- The separately decompiled `SystemUIPlugin.apk` contains the actual Seedling `MediaPlayerSection` and direct MultiLight / ConicLight call sites.
- Original `media_card_section.xml`, Capsule drawable XML, `MediaControl.upk`, Lottie/PNG/SVG assets and shader bodies are preserved in the project.
- MultiLight and ConicLight AGSL bodies are exact source copies. Their Android view/drawable hosts are app-owned adaptations.
- OEM morph source classes and timings are referenced in `assets/coloros_seedling/oem/PHASE1_MORPH_SOURCE_FINDINGS.md`; the app host ports the principal card scale, translation, alpha, blur and interpolator values while replacing SystemUI-owned scene/window/controller integration.

## Runtime code
The active app path is:
`MediaSessionManager` → `LiveNotificationListener` → `AlertRepository` → `LiveAlertCapsule` / `SeedlingMediaCardView`.

The capsule and card are driven by the same selected media alert. The card provides metadata/artwork, playback controls, seek, OEM asset-backed button animation, artwork-derived tint and shader effects.

## Verification status
- XML resources parsed successfully.
- Kotlin `R.raw`, `R.drawable`, `R.layout` and view-ID references were checked against project resources.
- ZIP integrity is checked on the delivered package.
- **No APK build, emulator test or Motorola device test is claimed.** This environment does not have Gradle, Gradle wrapper scripts/JAR, Android SDK or `adb`. The first Gradle sync/build must be run in Android Studio or a configured Android build environment.

See `OEM_PORT_AUDIT.md` for direct-reuse/adaptation/replacement classifications and known limits.
