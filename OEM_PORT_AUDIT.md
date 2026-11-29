# ColorOS 17 Seedling Music Live Alert — OEM-first port audit

## Project target

This package modifies the uploaded **`C-os-17-live-alerts-main (3).zip`** project in place. It does not use the earlier `ColorOS17-Seedling-Music-LiveAlert-Port.zip` as the project base.

The runtime scope is intentionally limited to one feature: a compact **music capsule** and its corresponding horizontal **Seedling expanded music card**. General notification types such as calls, charging, timers, hotspot, screen recording, rides and delivery alerts are no longer routed into the overlay.

## Source set inspected

The source investigation used the following supplied material:

- `extracted.zip` — decompiled SystemUI resource tree, including `res/`, `assets/` and raw DEX.
- `SystemUIPlugin.apk_Decompiler.com.zip` — the separately installed Seedling SystemUI plugin source/resources.
- `classes.dex_Decompiler.com.zip` through `classes9.dex_Decompiler.com.zip` — all nine DEX decompiler archives were scanned for Seedling, Live Alert, media-controller, plugin, shader and related symbols.
- The user's Phase 1 morph investigation report and prior source-inventory/portability notes.
- The earlier generated port ZIP was used as a comparison/reference only.

### DEX cross-reference map

| Archive | Relevant discoveries / use |
|---|---|
| `classes.dex` | Supporting OPlus media/artwork and framework references; no substitute for the plugin renderer. |
| `classes2.dex` | `SeedlingPlugin` interface and `MediaSeedlingControlEx` bridge contract; also the ConicLight shader host/renderer support classes. |
| `classes3.dex` | `MediaSeedlingControlExImpl` and COUI seek-bar / ConicLight support classes. |
| `classes4.dex` | Main media Live Alert producer/provider path: `MediaLiveAlertController`, `MediaLiveAlertProvider`, `OplusMediaSeedlingController`, `MediaSeedling`, `SeedlingCardProvider`, artwork-colour code and related controller classes. |
| `classes5.dex` | Supporting references found in the broad symbol scan; no primary Seedling renderer source was identified here. |
| `classes6.dex` | Supporting media/framework references found by cross-scan; not treated as the primary implementation. |
| `classes7.dex` | Separate `CapsulePlugin` contract. It is not the interface implemented by `SeedlingPluginService`; this distinction prevents using the wrong plugin interface. |
| `classes8.dex` | Supporting COUI seek-bar / ConicLight generated callbacks and related classes. |
| `classes9.dex` | Supplementary media-controller/action and media seek-bar callback code; used to cross-check the media action path. |

The scan was broad across the nine archives. Decompiled identifiers can be obfuscated or synthetic, so absence of a named class in an archive is not proof that the archive has no indirect dependency.

## The actual Seedling media renderer was found

The separately supplied plugin APK contains the renderer, not just SystemUI's media-data producer.

The source trace is:

`MediaLiveAlertController` → `SeedlingCardServerProvider` → `DefaultLiveAlertProvider` → `NotificationDataParser` → `MediaStyleDataConverter` → `LACardSectionStyle.MEDIA_PLAYER_STYLE` → `media_card_section.xml` → `MediaPlayerSection` (`s1.java`).

Important original source paths:

- `com/oplus/systemui/plugins/shared/template/section/media/s1.java` — `MediaPlayerSection`.
- `resources/res/layout/media_card_section.xml` — original expanded media-card layout.
- `com/oplus/systemui/plugins/shared/template/component/light/f.java` — original `MultiLightDrawable`.
- `com/oplus/systemui/plugins/shared/template/component/light/g.java` — original MultiLight `RuntimeShader` and uniform model.
- `com/oplus/systemui/plugins/shared/template/component/view/coniclight/b.java` — original ConicLight/SpreadLight AGSL shader host.
- `com/oplus/systemui/plugins/shared/template/component/view/coniclight/c.java` — ConicLight effect orchestration.
- `com/oplus/systemui/plugins/shared/template/component/media/view/MediaBackGroundView.java` — OEM media-card background host.
- `com/oplus/systemui/plugins/shared/template/component/media/view/DirectionAwareSeekBar.java` — OEM media progress/seek host.

The plugin's `MediaPlayerSection` has direct call sites for both effects on the Seedling music card:

- It constructs a `MultiLightDrawable` for `MediaBackGroundView` when the original feature flag is enabled.
- It applies the media background's source-defined bottom inner-shadow preset (`k.r`) and outline preset (`i.u`).
- It calls `DirectionAwareSeekBar.setConicLightColor(...)` using the artwork-derived media colour when ConicLight is enabled.

This supersedes the earlier incomplete assumption that these effects were only proven in Quick Settings.

## Original files reused

### Original assets retained

The full `MediaControl.upk` package from `extracted.zip` is copied byte-for-byte to:

`app/src/main/assets/coloros_seedling/MediaControl.upk`

SHA-256:

`b712f6c43ba9b7dc781752bd662c8102496d7c604aeb7b09ef25b0b2630bec62`

Its decoded assets/config/template are also retained under:

`app/src/main/assets/coloros_seedling/`

That folder includes the original SVG artwork/control icons, Lottie animation JSON, PNGs, config, card config, locale resources and page template. The Lottie files used by the card are copied as raw assets/resources; original SVG files remain available as references, while Android-runtime vector resources are used where an Android `ImageView` cannot load SVG directly.

### Original AGSL shader source

The AGSL source strings from the plugin's `RuntimeShader` constructors are included directly as Android raw resources:

- `app/src/main/res/raw/seedling_multilight.agsl`  
  SHA-256: `4f64bd7de2186c81922e4270accec342aed300532c3ec438e691969c8838ca65`
- `app/src/main/res/raw/seedling_conic_light.agsl`  
  SHA-256: `748e80d2aa206f78540b249adaa39766978ce4dc782c88a61799d419cd4b2226`

These are original shader bodies, not newly drawn lookalikes. Their host/uniform wiring is adapted to the app-owned Views described below.

### Original XML and capsule resources retained

Original plugin XML references are preserved under:

`app/src/main/assets/coloros_seedling/oem/layout/`

This includes `media_card_section.xml`, the original capsule container/view layouts, capsule image/text and icon sections, and card root/page layouts.

Original capsule background/foreground and left/right moon drawable XMLs are preserved under:

`app/src/main/assets/coloros_seedling/oem/drawable/`

The runtime capsule uses the original `capsule_view_bg_ic.xml` and `capsule_view_fg_ic.xml` drawables directly (the two XML files in `res/drawable` are byte-identical to the plugin originals). Their exact original values are supplied in app resources: black fill (`#FF000000`), 20dp corners, 1.3dp stroke and `#40959595` stroke color. The OEM private `CapsuleContainer`/moon-animation host is not loaded directly.

### MultiLight circle and artwork pulse — original model values verified

The original plugin sources were checked together, not just the shader uniform declaration:

- `MediaPlayerSection_s1.java` creates a `MultiLightDrawable` spread-light model at `PositionEnum.SPECIFIED`, using the measured artwork center, with the spread-circle repeat count set to `1`.
- `MultiLightAnimationParams_b.java` (`b.e`) supplies the card preset `(speed=0.6, frequency=1000, fadeIn=1000)`.
- `MultiLightDrawable_f.java` runs a linear `ValueAnimator`; `MultiLightShaderParams_g.java` computes the finite animation duration from repeat count, frequency and speed. For this card preset it is approximately **1,667ms**, and the ring-radius uniform moves from **2,000 to 200** over the pulse.
- The shader time seed is `(frequency × 3) / (speed × 4000)`, which evaluates to `1.25s` for this preset.
- The app adapter uses these same circle preset values, the 1,667ms pulse duration and the measured album-centre anchor. The View/Drawable lifecycle and frame scheduling are app-hosted adaptations rather than the OEM `Drawable` instance.

The 12 retained plugin Java source references in `assets/coloros_seedling/oem/source/` were checked against their exact decompiler paths; the retained copies are byte-identical. Their filenames are descriptive wrappers around the original obfuscated class names, and they are reference files, not app-compiled source.

## Direct port, adaptation and unavoidable replacement

| Area | Treatment | Details |
|---|---|---|
| MultiLight AGSL body | **Direct original source** | Included byte-for-byte as `seedling_multilight.agsl`. |
| ConicLight AGSL body | **Direct original source** | Included byte-for-byte as `seedling_conic_light.agsl`. |
| MediaControl UPK | **Direct original asset package** | Preserved byte-for-byte; original Lottie/SVG/PNG/config resources retained. |
| Media card XML | **Original reference + adapted runtime layout** | Original `media_card_section.xml` is retained. Runtime layout follows its hierarchy/order/dimensions but replaces OPlus-only custom widgets with app-owned Android Views. |
| MultiLightDrawable | **Adapted host** | Shader source and card-specific preset intent are retained. The OEM Drawable depends on plugin/SystemUI lifecycle and custom shape/profile providers, so an app-owned `MultiLightCardBackground` hosts the same AGSL and source-derived shadow/outline/circle uniforms. |
| ConicLight | **Adapted host** | Original AGSL and enabled-state uniform profile are used by `SeedlingConicSeekBar`. The OEM `DirectionAwareSeekBar`/COUI internals are not loaded into the app. |
| Artwork colour | **Source-derived port** | Follows the OEM `ArtWorkOption` sampling path: reduce artwork to a maximum 36px edge, use dominant Palette colour, clamp saturation to at least 0.60, set value to 0.80, and apply the 0x1A alpha tint separately. |
| Media controls | **Public API adapter** | Uses the active Android `MediaController` and real transport actions, seek support, optional heart rating, custom session actions and output picker fallback. |
| Music capsule | **Direct XML + adapted host** | Uses original capsule background/foreground drawable XMLs and Seedling voiceprint assets directly; Compose supplies the app-owned capsule host and state. The private OPlus capsule container, plugin controller and left/right moon animation host cannot be instantiated by an ordinary Motorola app. |
| Capsule/card transition | **Source-derived app adaptation** | Ports the source timings, interpolators, scale/alpha/blur values and cutout-to-card translation anchor. The private OEM scene engine/window controller is replaced with coordinated app overlay/Compose/Android View animators. |
| SystemUI plugin hosting | **Unavoidable replacement** | The original plugin service is non-exported and loaded by OPlus SystemUI with private host callbacks/window privileges. A normal Motorola app cannot register itself as that SystemUI plugin. |
| Alert source | **Unavoidable public-API replacement** | The app listens to `MediaSessionManager`; it does not invoke the privileged OPlus Card Server provider or copy its SystemUI singleton/controller chain. |

## Morph details carried into the app

The Phase 1 investigation established distinct OEM scenes:

- `C0785t` — capsule → expanded card.
- `Q` — normal card → capsule.
- `P` — interruption-aware card → capsule.
- `H` / `I` — standard per-card appear/collapse.
- `G` / `C0821k` — current-state/interruption-aware card fragments.
- `C0801j` — normal four-stage capsule reveal.
- `C0802k` — interruption-aware capsule reveal.

Source-derived timing and values carried into the app:

- Normal card appear: 300ms; scale `0.4 → 1.03`; content alpha `0 → 1`; blur `12dp → 0`; foreground overlay `1 → 0` over 200ms after a 100ms delay.
- Normal card collapse: 400ms; scale to `0.4`; content alpha to zero over 150ms; blur to 12dp; overlay to one over 150ms.
- Per-card stagger in the OEM scene: 33ms.
- Normal capsule reveal: four sequential stages of 50ms + 200ms + 300ms + 400ms = 950ms.
- Normal card/capsule scene tracks run as parallel siblings in the original scene engine.
- Interrupted capsule reveal is conditional: nominally 700ms or 900ms based on measured current width.
- OEM interpolator values used where ported: `g.b=(.33,0,.67,1)`, `g.c=(.3,0,.1,1)`, `g.e=(.6,0,.1,1)`, `g.h=(.3,0,.83,.88)`, `g.i=(.17,.12,.67,1)`.
- The app's card transition now computes its initial/final translation from the measured screen-space cutout center rather than shrinking in place.

### Morph work that is still adapted, not byte-identical

The private OPlus scene engine also orchestrates measured card bounds, the full capsule container rectangle, left/right moon views, resource-dependent geometry and state-machine callbacks. The app carries the source durations/easing and the principal card transforms, but does not reproduce every private keyframe/callback or the complete OEM moon-view choreography. The interruption-specific 700ms/900ms capsule reveal path is documented but not fully wired as a separate app state route.

## Runtime scope and existing app architecture

- The target project's existing application-owned overlay/window architecture is retained.
- The expanded card and capsule use the same selected `LiveAlert`/media-session model.
- Only `AlertKind.MEDIA` is accepted by `AlertRepository`.
- General notifications are ignored by the notification listener; the active media-session list is the source of playback metadata/state.
- The old test-alert UI, notification parser/router and charging monitor source files were removed from the target project.
- The app keeps permission/setup controls for notification access, app overlay, lock-screen display and battery handling.
- `Other media apps` remains an optional setting for sessions not in the preselected music-app list.

## Known limits

1. The OEM plugin is not installed into or invoked by the Motorola app. That requires OPlus SystemUI plugin privileges, host callbacks and private provider infrastructure unavailable to an ordinary app.
2. The OEM custom view classes (`MediaBackGroundView`, `DirectionAwareSeekBar`, COUI/OPlus view wrappers) are adapted to app-owned Android Views.
3. The original MultiLight and ConicLight shader programs are retained, but the app-owned renderer is not the original proprietary Drawable/View host.
4. The plugin's private shaped blur/ViewRootManager behavior cannot be used directly. The app uses public Android cross-window blur-behind where available and a `RenderEffect` content blur adapter.
5. Media recommendation images are not generally exposed through the public `MediaSession` metadata contract; the card supports the slot but it may remain absent.
6. Source-level similarity is not a claim of visual equivalence. The app has not been built or tested on the Motorola device in this environment.

## Build and verification status

**Not built. Not emulator-tested. Not phone-tested.**

This environment has no installed Gradle executable, no Gradle wrapper JAR in the supplied project, no Android SDK/SDK environment and no `adb`. I therefore cannot honestly claim a successful APK build or runtime verification.

Checks completed here:

- All supplied ZIP archives were opened and their ZIP CRC/test checks passed.
- The adapted Android XML resources parsed as well-formed XML.
- All `R.raw`, `R.drawable` and `R.layout` references found in Kotlin sources resolved to files in the project.
- `SeedlingMediaCardView` view IDs resolved against its adapted layout.
- The final project archive is checked for ZIP integrity after packaging.

## Recommended device verification

On the Motorola device, verify notification-listener access, overlay permission and lock-screen accessibility before testing playback. Test a supported media session through: start playback → capsule appears → expand card → play/pause/previous/next/seek → album art changes → collapse back to capsule → pause timeout/session removal. Compare the result with the original ColorOS reference images, especially shader glow, blur strength, capsule morph alignment and per-app artwork tint.

## Final package notes

The runtime capsule's base and foreground are the original plugin `capsule_view_bg_ic.xml` and `capsule_view_fg_ic.xml` drawables, copied byte-for-byte into the app's `res/drawable` folder. Their original color/stroke/corner resource values are supplied in app `values` resources. The original left/right moon drawables and original capsule/layout XML remain retained as OEM source references; the private moon animation/window host is not included as an app runtime dependency.

The adapted media-card layout preserves the plugin media section's structure and measured dimension values, including the 14dp placeholder/footer spacing. The source card's leading heart/favorite action slot remains visible but disabled when the active media session exposes neither a rating nor a custom action for that slot; it is enabled only when a real action is available. This avoids presenting a nonfunctional button as working.

The deliverable retains the complete supplied application source project (excluding local Gradle/cache/build artifacts), the original UPK and extracted assets used by the app, the exact original shader bodies, selected byte-identical plugin source references, original XML references, Phase 1 morph findings, and this audit. It does not embed the large raw firmware/decompiler ZIPs inside the app project; those were used as the external source set for the port.

Static validation was repeated after the final source edits: Android resource XML parsing, project resource-reference checks, card layout ID checks, Kotlin delimiter/string/comment balance checks, and final ZIP CRC verification. These are static checks only. They do not replace a Gradle compile, emulator test or Motorola runtime test.
