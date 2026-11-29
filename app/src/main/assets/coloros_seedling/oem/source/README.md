# Original ColorOS Seedling media-card source references

These are read-only decompiled OEM source references copied from the supplied `SystemUIPlugin.apk_Decompiler.com.zip`. They are included for traceability; they are **not compiled directly** into this app because the original classes depend on the non-exported OPlus SystemUI plugin runtime, OPlus custom views, private resource IDs and host interfaces.

| Retained file | Exact source path in plugin decompilation | Port relevance |
|---|---|---|
| `MediaPlayerSection_s1.java` | `sources/com/oplus/systemui/plugins/shared/template/section/media/s1.java` | Actual native Seedling media section; direct MultiLight and ConicLight call sites |
| `MultiLightDrawable_f.java` | `sources/com/oplus/systemui/plugins/shared/template/component/light/f.java` | Original MultiLight Drawable lifecycle, animation and drawing |
| `MultiLightShaderParams_g.java` | `sources/com/oplus/systemui/plugins/shared/template/component/light/g.java` | Original MultiLight RuntimeShader and uniform model |
| `MultiLightAnimationParams_b.java` | `sources/com/oplus/systemui/plugins/shared/template/component/light/b.java` | Original circle animation preset values |
| `MultiLightShadowParams_k.java` | `sources/com/oplus/systemui/plugins/shared/template/component/light/k.java` | Original inner-shadow presets including `k.r` |
| `MultiLightOutlineParams_i.java` | `sources/com/oplus/systemui/plugins/shared/template/component/light/i.java` | Original outline presets including `i.u` |
| `ConicLightShaderParams_a.java` | `sources/com/oplus/systemui/plugins/shared/template/component/view/coniclight/a.java` | Original ConicLight shader configuration/host |
| `ConicLightRuntimeShader_b.java` | `sources/com/oplus/systemui/plugins/shared/template/component/view/coniclight/b.java` | Original ConicLight/SpreadLight AGSL program |
| `ConicLightEffectRenderer_c.java` | `sources/com/oplus/systemui/plugins/shared/template/component/view/coniclight/c.java` | Original ConicLight effect orchestration |
| `ConicLightEffectParams_f.java` | `sources/com/oplus/systemui/plugins/shared/template/component/view/coniclight/f.java` | Original ConicLight effect parameter model |
| `DirectionAwareSeekBar.java` | `sources/com/oplus/systemui/plugins/shared/template/component/media/view/DirectionAwareSeekBar.java` | OEM horizontal media seek-bar host |
| `MediaBackGroundView.java` | `sources/com/oplus/systemui/plugins/shared/template/component/media/view/MediaBackGroundView.java` | OEM media card background view |

The app-owned Kotlin adapters live in `SeedlingShaderViews.kt` and `SeedlingMediaCardView.kt`. The two `.agsl` files under `res/raw` are the extracted original shader source strings; see `OEM_PORT_AUDIT.md` for the exact SHA-256 values and the unavoidable host adaptations.
