# RecreateTM Live Alerts — ColorOS 17 Seedling music card port

## Build status

**Not built and not device-tested.** This environment has no Android SDK or Gradle executable. The supplied base project contains `gradle-wrapper.properties` only; it does not include `gradlew` or `gradle-wrapper.jar`. Static validation and OEM-source comparisons are documented in `OEM_PORT_AUDIT.md`.

## What this revision implements

The existing Live Alerts project remains the base. Media alerts now route through the new Android-view Seedling card host:

- `ui/SeedlingMusicCard.kt` embeds the active card into the Compose stack.
- `ui/SeedlingMediaCardView.kt` binds artwork, app icon, title, artist, elapsed/duration, heart/custom action, previous, play/pause, next and audio output controls.
- `res/layout/seedling_media_card_port.xml` adapts the OEM `media_card_section.xml` geometry and uses public Android views plus Lottie views.
- `ui/SeedlingShaderViews.kt` hosts the OEM progress ConicLight shader and OEM MultiLight background shader through Android `RuntimeShader` APIs.
- `res/raw/seedling_progress_conic.agsl` and `seedling_multilight.agsl` contain the original decoded OEM AGSL shader strings.
- The seven matching player Lottie JSON resources are direct UPK byte copies. Five are wired into current app flows (four expanded-card control transitions plus compact-capsule voiceprint); the two Spotify-specific transition files are retained as original resources but are not currently invoked by the generic public MediaSession path. The five primary transport/playback control vectors use OEM-identical path data; the heart/like vector is byte-for-byte identical to the OEM SystemUI drawable.

## Progress bar and V-light

The progress bar uses the actual music-card COUI ConicLight source path, with the OEM `C0394n7` shader rather than the unrelated Quick Settings/barglow shader. It has the source-derived initialized uniform values, PLAYING/DRAGGING/OFF profiles, artwork-derived color, 6 dp background track, 4 dp progress, no thumb, 450 px shader height, 300 px side overdraw and SCREEN blend. No separate synthetic white gradient is layered over the OEM shader.

The V-shaped ambient backlight uses the original `MultiLightShaderParams` shader and the media card's original bottom shadow/outline tuples. The proprietary OPlus drawable is replaced by an app-owned View that updates the same shader uniforms and one-shot pulse lifecycle.

## Original functionality retained

No original app source or resource file was removed. Ten existing files were modified: four project documentation files, `app/build.gradle.kts`, `CapsuleWindowHost.kt`, `AlertCards.kt`, `LiveAlertStack.kt`, `SeedlingMusicCard.kt`, and the fallback `seedling_artwork_dark.xml` resource. The new active app implementation consists of two Kotlin source files, one layout XML, four drawable XML resources, and two AGSL resources. The 49-file OEM reference bundle is outside `app/src/main` and is not counted as implementation. The base app's other alert types, notification routing, overlay service and settings remain in the source tree.

## Known host adaptations and limits

- The app uses Android public `MediaSession` data/actions instead of OPlus-private Seedling provider payloads.
- OPlusPalette is replaced by AndroidX Palette's highest-population swatch.
- OPlus plugin/SystemUI window attachment and blur-host APIs are not portable; the existing app overlay/window is used and its blur is rectangular when available.
- Recommendations and the private content-label slot stay hidden when the public session has no equivalent data.
- OEM `RotatableImageView`'s private rotation/shake provider callbacks are not included.
- RuntimeShader effects require API 33+. On API 31–32 the rounded dark host surface remains, but the two OEM shader effects do not render.
- The OEM material effect feature bit is private; this app enables the source-derived progress effect while playing to match the provided target screenshot.

## Static validation

See `OEM_PORT_AUDIT.md` and `OEM_FILE_CHANGE_MANIFEST.txt` for asset identity checks, XML/JSON parsing results, source-to-app wiring, exact additions/modifications and limitations. The manifest includes SHA-256 hashes for all added and modified files. A successful APK build and screenshot comparison are still required before calling this finished or pixel-identical.
