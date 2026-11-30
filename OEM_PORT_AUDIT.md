# ColorOS 17 Seedling Music Card — OEM-first port audit

## Status and scope

This is a source-level OEM-first port of the **expanded Seedling music card** shown in the supplied reference screenshots. The base remains the supplied `C-os-17-live-alerts-main` project. The original app source and resources are retained; the changes are additive or limited to the five active routing/build files listed in `OEM_FILE_CHANGE_MANIFEST.txt`.

**Build/device status: NOT BUILT and NOT DEVICE-VERIFIED.** The work environment has no Android SDK, no Gradle executable, and the supplied project has no `gradlew` script or wrapper JAR. XML/JSON parsing, source-asset identity checks, and ZIP integrity checks passed. This report does not claim pixel-perfect parity or a successful APK.

## Source classification

### A. Directly reused OEM material in the active APK source set

| Active app file/resource | OEM source | Verification |
|---|---|---|
| `res/raw/seedling_progress_conic.agsl` | `C0394n7` COUI ConicLight `RuntimeShader` body | Verbatim decoded AGSL; SHA-256 `995d0be113e53cfdfccb81430e47481726d978c604804962292333d215b963f6` |
| `res/raw/seedling_multilight.agsl` | `MultiLightShaderParams.AGSL_CODE` (`g.java`) | Verbatim decoded AGSL; SHA-256 `4f64bd7de2186c81922e4270accec342aed300532c3ec438e691969c8838ca65` |
| `res/raw/seedling_next_anim.json` | `MediaControl.upk/assets/images/next_anim.json` | Byte-for-byte match |
| `res/raw/seedling_previous_anim.json` | `.../previous_anim.json` | Byte-for-byte match |
| `res/raw/seedling_pause_transition_dark.json` | `.../pauseTransitionDark.json` | Byte-for-byte match |
| `res/raw/seedling_play_transition_dark.json` | `.../playTransitionDark.json` | Byte-for-byte match |
| `res/raw/seedling_spotify_transition_to_pause.json` | `.../spotifyTransitionToPause.json` | Byte-for-byte match |
| `res/raw/seedling_spotify_transition_to_play.json` | `.../spotifyTransitionToPlay.json` | Byte-for-byte match |
| `res/raw/seedling_voiceprint_dark.json` | `.../voiceprintDark.json` | Byte-for-byte match |
| `res/drawable/seedling_previous_dark.xml` | `previousDark.svg` | Vector path `d` equals Android `pathData` |
| `res/drawable/seedling_next_dark.xml` | `nextDark.svg` | Vector path `d` equals Android `pathData` |
| `res/drawable/seedling_play_dark.xml` | `playDark.svg` | Vector path `d` equals Android `pathData` |
| `res/drawable/seedling_pause_dark.xml` | `pauseDark.svg` | Vector path `d` equals Android `pathData` |
| `res/drawable/seedling_spotify_devices.xml` | `spotifyDevices.svg` | Vector path `d` equals Android `pathData` |
| `res/drawable/seedling_play_button_bg.xml` | plugin `button_oval_shape.xml` | Byte-for-byte match |
| `res/drawable/seedling_app_icon_dark.xml` | `appIconDark.svg` | OEM SVG path and fill colors ported to an Android VectorDrawable for the no-app-icon fallback |

The reference-only extraction under `OEM_SOURCE_REFERENCE/MediaControl_assets/` contains 47 image assets. All 47 match the corresponding `assets/images/` entries in the original `MediaControl.upk`. The UPK and extraction are kept outside `app/src/main`; they are not compiled or packaged into the APK.

### B. OEM code adapted and wired into the app

| OEM source path | App-side port | Adaptation boundary |
|---|---|---|
| `DirectionAwareSeekBar` → `COUIIntentSeekBar` → `C0366m7` → `C0394n7` → `C0667x1` | `SeedlingConicSeekBar` in `SeedlingShaderViews.kt` | The OEM AGSL is direct; the Android `View`, canvas draw, event handling and COUI spring host are adapted to public Android APIs. |
| `MediaBackGroundView` → `MultiLightDrawable` (`f.java`) → `MultiLightShaderParams` (`g.java`) | `MultiLightCardBackground` in `SeedlingShaderViews.kt` | OEM AGSL and source-derived parameter tuples are retained; OPlus Drawable/SystemUI attachment and invalidation are replaced by an app-owned hardware-accelerated `View`. |
| OEM `media_card_section.xml` and `MediaControl.upk` page geometry | `seedling_media_card_port.xml` + `SeedlingMediaCardView.kt` | Geometry, card information hierarchy, control order, dimensions, typography and colors are transferred. `OplusLottieAnimationView`, `RotatableImageView`, `MediaBackGroundView`, and plugin-specific host views are replaced by Android/AppCompat-compatible hosts. |
| OEM `MediaPlayerSection` model/controller data | `SeedlingMediaCardView.bind()` and `MediaInfo` | Public Android `MediaSession` metadata/actions are mapped to OEM card slots. Private Seedling provider objects cannot be called from an ordinary app. |
| OEM `OplusPalette` artwork color selection | `Palette.from(bitmap).generate()` | AndroidX highest-population swatch is the public-API substitute. It is not guaranteed to choose the same color as OPlusPalette. |
| OEM Seedling card open/close fragments | `animateSeedlingAppear()` / `animateSeedlingCollapse()` | Source-recovered durations/interpolators are applied to this app's overlay boundary. The OEM SystemUI window/plugin transition coordinator itself is not portable. |

### C. Host-only / proprietary behavior that cannot be directly imported

- `SeedlingPluginService`, `SeedlingPlugin`, plugin manager/provider loader, SystemUI `ViewRootManager`, and the private OPlus overlay attachment lifecycle are SystemUI-owned. The app uses its existing overlay service/window as the host instead.
- The OEM per-card blur host is not exposed to normal apps. The app uses the existing stack window blur-behind where available; this is rectangular window blur, not the exact OPlus card-local blur implementation.
- The OEM model's private recommendation payload and content-label bitmap are not part of the app's public `MediaSession` data. Those optional slots remain hidden rather than fabricated.
- OEM-specific artwork rotation/shake triggers depend on private `RotatableImageView` state/provider callbacks. The screenshot's static album-art tile is implemented, but that optional provider-driven rotation behavior is not claimed as ported.
- Android `RuntimeShader` is available from API 33. On API 31–32, the card retains a dark rounded surface, but the OEM AGSL V-light and progress-glow renderers are not available. On API 33+, the app creates hardware `RuntimeShader` hosts.

## Exact source behavior carried into the app

### Progress glow

The true music-card path is `DirectionAwareSeekBar` → `COUIIntentSeekBar` → `C0366m7` (`ConicLightEffectRenderer`) → `C0394n7` (`RuntimeShader`) → `C0667x1` (`Paint` host). It is **not** the unrelated `barglow.agsl` guide-bar shader and not the separate Quick Settings ConicLight host.

The app uses the exact `C0394n7` shader string. The card's `Wg(7)` paint host overrides the lower-level shader defaults, so the initialized uniform set is used: `u_basicParams = [3, 1, 2, 0.2]`, spot radius `500`, and `w0 = 0.008`. `MediaPlayerSection` supplies artwork-derived RGB through `setConicLightColor`, which writes the same RGB to the shader start and end colors. The app maps the OEM PLAYING target to shape `[0.6, 0.6, 0.2, 0.2, 0.008]` and alpha `[1.0, 0.6]`; DRAGGING to shape `[0.2, 2.0, 0, 0, 0.014]` and alpha `[0.3, 0.3]`; OFF targets the inactive state. It uses the source-recovered 0.9 s and 0.3 s / 0.4 s spring response parameters as an app-side critically damped response approximation.

The renderer uses the OEM post-draw placement: horizontal overdraw of 300 px on each side, 450 px shader height, y-centering around the track, and SCREEN blending. The standard track is 6 dp, progress is 4 dp, progress padding is 0 dp, and no thumb is drawn. **There is no extra white linear-gradient overlay**; the OEM shader itself supplies the lit leading edge.

### V-shaped album-art backlight

The true card path is `MediaBackGroundView` → `MultiLightDrawable` → `MultiLightShaderParams`. `seedling_multilight.agsl` is the source shader, not a hand-painted gradient. The app-side host transfers the OEM card's bottom inner-shadow preset and its separate outline tuple. The card's outline model has a null position, so the app deliberately keeps the raw outline fade tuple instead of applying position-based normalization to it. The bottom inner-shadow placement receives the OEM size normalization. Artwork RGB is normalized to 0–1 for the shader uniforms.

The spread-light pulse uses the OEM one-shot configuration (speed 0.6, frequency 1000, fade-in 1000, repeat 1). Its expected duration is about 1667 ms; its ring-mask radius moves from 2000 to 200, and shader time begins at the OEM reset offset 1.25 s. The view updates the same uniforms using the app-owned frame lifecycle.

### Card geometry and assets

The `MediaControl.upk` design width is 328 dp. The port uses the OEM layout values: 44 dp album art, 10 dp artwork radius, 16 dp top/start margins, 24 dp app icon, 6 dp seek-row top margin, 14 dp seek row, 6 dp track / 4 dp progress, 42 dp control hot areas, 36 dp side controls, 42 dp play/pause target, 21 dp play margins, and 14 dp bottom placeholder. The source text styles are 16 dp medium title, 14 dp regular artist, and 10 dp regular elapsed/duration. The right output glyph remains visible in its OEM slot; when Android cannot open an output panel, it is disabled rather than removing the visual control.

## Remaining visual differences / unknowns

- The app host is not the proprietary OPlus plugin renderer/window, so subtle blur, clipping, color-management, texture and frame-timing differences may remain.
- Artwork palette selection may differ from `OplusPalette`.
- The screenshot's live app icon and album artwork are session-provided runtime data, not fixed OEM artwork assets. The app shows the media session app icon/art when available and the OEM neutral placeholder when not.
- The native recommendation and content-label extensions are hidden because their source data is unavailable to a normal media session.
- The progress effect is enabled by the app's active PLAYING state. The OEM `setUseMaterialEffect` is gated by a private SystemUI feature bit, whose value is not exposed in the `.upk` page definition; this app-side activation is an explicit compatibility choice to match the supplied target screenshot.
- Exact device screenshot comparison, runtime shader compilation and APK compilation remain unverified in this environment.

## Validation performed

- Original project ZIP: archive integrity passed; 85 non-directory entries.
- `MediaControl.upk`: archive integrity passed; 131 entries.
- 47/47 extracted image assets matched their UPK source bytes.
- 7/7 active player Lottie JSON files matched their UPK source bytes.
- 5/5 primary transport/playback control vector path strings matched the OEM SVG path strings; the active heart/like VectorDrawable also matches the OEM SystemUI heart drawable byte-for-byte.
- `seedling_play_button_bg.xml` matched the OEM `button_oval_shape.xml` byte-for-byte.
- 27 Android XML files parsed; 13 JSON files parsed; no parser errors.
- The final source comparison found 60 additions (49 OEM reference-only files, 9 active Android app source/resource files, and 2 audit/manifest documents), 10 modified files, and 0 missing non-cache files. The 10 omitted entries from the original ZIP are `.gradle` cache files only. No original app source or resource files were removed.

### Animation wiring distinction

All seven matching player Lottie JSON files were verified against the OEM UPK. Five are currently invoked by the app: previous/next control animations, play/pause transitions, and the compact-capsule voiceprint. The two Spotify-specific transition Lotties are retained as OEM-derived resources but are not currently invoked by the generic public `MediaSession` implementation. Their mere presence is not counted as a working runtime feature.
