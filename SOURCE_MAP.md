# ColorOS 17 Seedling Music Live Alert — source map

This is the current source map for the modified app. For full method-level source findings, see:
- `OEM_PORT_AUDIT.md`
- `app/src/main/assets/coloros_seedling/oem/PHASE1_MORPH_SOURCE_FINDINGS.md`
- `app/src/main/assets/coloros_seedling/oem/source/README.md`

## OEM source layers
1. `extracted.zip`: SystemUI resources, raw multidex and `assets/MediaControl.upk`.
2. `SystemUIPlugin.apk_Decompiler.com.zip`: the dynamically hosted Seedling plugin implementation, including the actual media section, custom view classes, MultiLight and ConicLight.
3. `classes.dex` … `classes9.dex` decompiler archives: host integration, plugin contract, media-session/controller paths and COUI shader/seek support.
4. `MediaControl.upk`: Seedling media-card template/data assets, including control animations and icons.

## Key source locations
- Plugin media section: `sources/com/oplus/systemui/plugins/shared/template/section/media/s1.java`
- Media card layout: `resources/res/layout/media_card_section.xml`
- MultiLight: `sources/com/oplus/systemui/plugins/shared/template/component/light/f.java`, `g.java`, `k.java`, `i.java`
- ConicLight: `sources/com/oplus/systemui/plugins/shared/template/component/view/coniclight/a.java`, `b.java`, `c.java`
- Media background / seekbar: `sources/com/oplus/systemui/plugins/shared/template/component/media/view/MediaBackGroundView.java`, `DirectionAwareSeekBar.java`
- SystemUI producer: `com/oplus/systemui/media/seedling/livealert/MediaLiveAlertController.java`
- SystemUI provider/bridge: `MediaLiveAlertProvider.java`, `SeedlingCardProvider.java`, `OplusMediaSeedlingController.java`
- Actual plugin contract: `com.android.systemui.plugins.statusbar.SeedlingPlugin` (classes2)
- Separate `CapsulePlugin` interface is not the Seedling plugin contract (classes7).

## App-side adapter paths
- `app/src/main/java/com/livealerts/capsule/service/LiveNotificationListener.kt`: public Android active-media-session listener.
- `app/src/main/java/com/livealerts/capsule/data/AlertRepository.kt`: shared media-session/alert state.
- `app/src/main/java/com/livealerts/capsule/ui/LiveAlertCapsule.kt`: compact Seedling-style music capsule.
- `app/src/main/java/com/livealerts/capsule/ui/SeedlingMediaCardView.kt`: adapted media-card binding, controls and source-derived card morph.
- `app/src/main/java/com/livealerts/capsule/ui/SeedlingShaderViews.kt`: app-owned hosts for the original AGSL bodies.
- `app/src/main/res/layout/seedling_media_card_port.xml`: app-compatible adaptation of the original `media_card_section.xml`.

## Port boundary
The OEM plugin service is private to OPlus SystemUI and requires host callbacks, privileged window type/flags, ContextHandler and plugin manager. Those cannot be invoked by an ordinary Motorola app. The project therefore ports reusable assets, XML structure, shader bodies, card behavior and animation values while replacing only the unavailable host/window/provider integration with the existing app's overlay and public Android media-session APIs.

**Do not interpret this adapter as the original OEM plugin APK running on Motorola.**
