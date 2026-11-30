# ColorOS 17 Seedling Music Live Alert — source map

**Current source-of-truth audit:** [`OEM_PORT_AUDIT.md`](OEM_PORT_AUDIT.md). This file supersedes the earlier preliminary statement that the card did not use the ConicLight renderer. That earlier conclusion was based on an incomplete method trace and is not valid for the actual `MediaPlayerSection` path.

## Active implementation path

1. `AlertCards.kt` routes `AlertKind.MEDIA` to `SeedlingMusicCard`.
2. `SeedlingMusicCard.kt` creates/updates `SeedlingMediaCardView` through `AndroidView`.
3. `SeedlingMediaCardView.kt` inflates `seedling_media_card_port.xml`, binds artwork/title/artist/times and media controls, plays the OEM Lottie transitions, and applies artwork-derived color.
4. `SeedlingShaderViews.kt` contains two active shader hosts:
   - `SeedlingConicSeekBar`: OEM `C0394n7` ConicLight AGSL, adapted COUI seek-bar host and PLAYING/DRAGGING/OFF state handling.
   - `MultiLightCardBackground`: OEM `MultiLightShaderParams` AGSL, adapted OPlus drawable host for the V-shaped card lighting.
5. Active resources are in `app/src/main/res/`: OEM-matched Lottie JSON, control-vector path data, and the two AGSL shaders.

## OEM source-to-app mapping

| OEM source | App target | Classification |
|---|---|---|
| `MediaControl.upk` / `pages/index.json` | `SeedlingMediaCardView`, `seedling_media_card_port.xml` | Host/page structure adapted from OEM design |
| `media_card_section.xml`, `MediaPlayerSection` | `seedling_media_card_port.xml`, `SeedlingMediaCardView.kt` | Layout/logic adapted |
| `DirectionAwareSeekBar` → `COUIIntentSeekBar` | `SeedlingConicSeekBar` | View and host adapted |
| `C0366m7` / `C0394n7` | `SeedlingConicSeekBar` / `seedling_progress_conic.agsl` | Original renderer shader direct; host adapted |
| `MediaBackGroundView` / `MultiLightDrawable` / `MultiLightShaderParams` | `MultiLightCardBackground` / `seedling_multilight.agsl` | Original shader direct; drawable host adapted |
| Player Lottie files in `MediaControl.upk` | `res/raw/seedling_*.json` | Direct byte reuse |
| Five primary control SVGs | `res/drawable/seedling_*.xml` | Path-data port verified equal |
| `button_oval_shape.xml` | `seedling_play_button_bg.xml` | Direct byte reuse |
| `SeedlingPluginService` / plugin runtime / SystemUI overlay | Existing app overlay window | Proprietary host boundary replaced with app host |

## Historical preliminary finding

A prior Phase 1 note classified the card's progress ConicLight path as not found and described the visible `barglow.agsl`/Quick Settings shader as the only path. The later full trace through `MediaPlayerSection` and `DirectionAwareSeekBar` established the actual card path through `COUIIntentSeekBar` → `C0366m7` → `C0394n7`. Use `OEM_PORT_AUDIT.md` for the corrected trace and values.

## Limits

The plugin runtime, private SystemUI window integration, OPlus blur host and private media data providers are not ordinary app APIs. See the audit for adapted behaviors and features intentionally left unavailable. The project has not been assembled or run on a device; no visual-parity claim is made before that validation.
