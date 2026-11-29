# ColorOS 17 Seedling Music Live Alert — Phase 1 OEM Morph Source Trace

**Status:** Phase 1 source investigation complete  
**Scope:** Original Seedling plugin morph implementation: capsule ↔ expanded card, including normal and interrupted branches.  
**No project files were modified during this phase.** This report is an investigation artifact, not an implementation or runtime-test claim.

---

## 1. Executive result

The OEM morph is not one monolithic animation and it is not accurately described by a single duration. It is a coordinated Android `Animator` scene containing independent capsule and card tracks, with the capsule track itself sometimes containing a four-stage sequential reveal. The decompiled plugin contains the actual card property animators, capsule geometry/content animators, interpolator constants, scene builders, interruption handling, and controller callbacks.

**The most important result for the port:** a substantial portion of the morph is ordinary Android `Animator`, `AnimatorSet`, `ValueAnimator`, `View`, `Drawable`, and `PathInterpolator` code. Those animation algorithms and values are candidates for direct port/adaptation. The OEM window manager, controller singletons, status-bar animation bridge, context handler, and OPlus view/resource integration are not ordinary app APIs and must be replaced at the host boundary for Motorola.

### What is now source-traced

- `CAPSULE_TO_CARD` builder and `CARD_TO_CAPSULE` / `CARD_TO_CAPSULE_BY_INTERRUPT` builders.
- Root-scene sequential/parallel behavior.
- Per-card stagger and card view properties.
- Normal and interrupted capsule collapse behavior.
- Four-stage capsule expansion geometry, content alpha/scale/translation/blur, and paired moon movement.
- Status-bar side-effect fragments and their timing envelopes.
- State-machine pre-animation, running, completion and interruption hooks.
- The private OPlus window/context boundary and the classes that must not be copied unchanged into a normal Motorola app.

### Important correction to the earlier shorthand

The earlier progress notes mentioned `800 ms` and `600 ms` timing envelopes. Those values belong to **status-bar animation payloads**, not necessarily the complete visible UI morph. The visible card/capsule pieces have their own durations. The four-stage capsule expansion itself is 50 + 200 + 300 + 400 = **950 ms**. The root scene can run that capsule expansion concurrently with the card disappear animation.

---

## 2. Source set inspected

Primary source archive: `SystemUIPlugin.apk_Decompiler.com.zip`  
Extracted source root: `sources/com/oplus/systemui/plugins/seedling/`  
Additional multiplexed helper source: `sources/com/heytap/log/collect/auto/d.java`

The relevant plugin classes are present in the separate `com.oplus.systemui.plugins` package, including the Seedling plugin service and renderer. The following source files were directly examined for this phase:

| Source path (relative to plugin source root) | Role in morph |
|---|---|
| `seedling/animatorscenes/C0785t.java` | `CAPSULE_TO_CARD` scene builder |
| `seedling/animatorscenes/P.java` | `CARD_TO_CAPSULE_BY_INTERRUPT` scene builder |
| `seedling/animatorscenes/Q.java` | Normal `CARD_TO_CAPSULE` scene builder |
| `seedling/animatorscenes/AnimatorSceneType.java` | Enumerated scene states and IDs |
| `seedling/engine/animatorengine/h.java` | Root animator-scene execution and AnimatorSet composition |
| `seedling/card/animation/l.java` | Standard card appear orchestration |
| `seedling/card/animation/H.java` | Per-card standard appear animation |
| `seedling/card/animation/C0819i.java` | Alternate/special appear timing configuration |
| `seedling/card/animation/C0820j.java` | Interrupted/continuation card appear orchestration |
| `seedling/card/animation/G.java` | Per-card interrupted appear animation |
| `seedling/card/animation/m.java` | Card disappear orchestration and stagger |
| `seedling/card/animation/I.java` | Per-card collapse-to-capsule animation |
| `seedling/card/animation/C0821k.java` | Interrupt-aware card collapse variant |
| `seedling/card/animation/C0812b.java`, `J.java`, `K.java` | Property and bounds/translation animation helpers |
| `seedling/capsule/animation/A.java` | Capsule disappear scene selection and status-bar dispatch |
| `seedling/capsule/animation/y.java` | Normal capsule disappear visual fragment |
| `seedling/capsule/animation/s.java` | Interrupted capsule disappear visual fragment |
| `seedling/capsule/animation/C0801j.java` | Four-stage capsule appear-with-offset fragment |
| `seedling/capsule/animation/C0805n.java`, `C0806o.java` | Capsule content state / alpha, scale, position and blur helpers |
| `seedling/capsule/animation/N.java`, `K.java`, `Z.java` | Status-bar animation notification and timing/condition fragments |
| `seedling/util/g.java` | OEM interpolator constants |
| `seedling/card/window/i.java` | Seedling card system-window controller |
| `seedling/card/ui/view/e.java`, `CardContainer.java`, `CardView.java` | Card root/container and animated card view hierarchy |
| `seedling/capsule/ui/view/CapsuleContainer.java`, `CapsuleView.java` | Capsule container and capsule geometry/content |
| `com/heytap/log/collect/auto/d.java` | Decompiled multifunction helper; includes scene composition and capsule reveal scene construction paths |

The separate `classes7.dex_Decompiler.com.zip` was also available for a cross-check. The key morph builders/property fragments are present in the plugin APK source tree above; a search of the extracted `classes7` source/Smali archive did not reveal a second copy of these named morph builders. This supports treating the plugin APK as the primary source for this part of the implementation, without claiming that every SystemUI interaction lives there.

---

## 3. Transition state inventory

`AnimatorSceneType.java` declares distinct states for:

- `CAPSULE_TO_CARD` (scene ID 106)
- `CARD_TO_CAPSULE` (scene ID 115)
- `CARD_TO_CAPSULE_BY_INTERRUPT` (scene ID 116)
- `CARD_TO_CAPSULE_WITHOUT_ANIM` (scene ID 117)
- Separate `CARD_APPEAR`, `CARD_DISAPPEAR`, `CARD_TO_START`, instant-card transitions, and further interruption/fadeout variants.

The enum source contains a JADX SSA/enum reconstruction warning. The state names and visible constructor arguments are useful, but raw numeric IDs should be treated as secondary metadata, not the core basis for reconstructing the animation.

The plugin also registers a wider transition vocabulary in its capsule state/action machinery: start/capsule/card/instant transitions and return transitions are distinct actions. The port should keep the three morph cases above separate; merging all of them into one generic show/hide animation would lose OEM behavior.

---

## 4. Scene-composition semantics: what runs together

The animation engine `seedling/engine/animatorengine/h.java` creates an Android `AnimatorSet` from child fragments:

- When its internal `q` flag is `true`, it calls `AnimatorSet.playSequentially(...)`.
- When `q` is `false`, it calls `AnimatorSet.playTogether(...)`.

The helper `com/heytap/log/collect/auto/d.java`, method `R(fragment)`, controls that flag. Adding the second fragment to a root scene changes the root to parallel mode; subsequent fragments are added to that parallel scene. `S(fragment, delay)` wraps a fragment with a start delay. This is confirmed by the actual helper and engine code, not inferred from the visual result.

**Consequences:**

1. In `C0785t`, the capsule-disappear track and card-appear track are parallel siblings.
2. In `Q` and `P`, the card-collapse track and capsule-reveal track are parallel siblings.
3. Inside `C0801j`, by contrast, the four capsule expansion stages are explicitly sequenced with `playSequentially`.
4. The status-bar timing fragment may be a sibling track and need not be the same duration as the on-screen geometry.

---

## 5. Capsule → expanded card (`CAPSULE_TO_CARD`)

### 5.1 Scene builder

`animatorscenes/C0785t.java` is the builder for `CAPSULE_TO_CARD`.

It constructs the capsule track through `capsule.animation.A`. It then obtains the current card container and card views from `SeedlingCardWindowController`. If the card container is unavailable, it returns the capsule track by itself. If card views are available, it sets the card container alpha to 1 and chooses one of two card appearance implementations:

- **Normal path:** `card.animation.l` creates an `H` fragment for each card and applies the optional `C0819i` timing configuration when the feature utility condition selects it.
- **Toggle/continuation path:** `card.animation.C0820j` creates `G` fragments that recover each card from its current animator state/alpha rather than assuming a clean initial state.

The normal scene root adds capsule first and card second using the helper's `t(...).R(...)` sequence. That second addition switches the root to parallel playback. In toggle mode an optional `N` status-bar fragment is added with `SHRINK_IN`, durations `[300, 500]`, total 800 ms, and zero delay.

The builder's `l()` returns 300 ms, but that is a scene interface/config value. It is **not** a reliable statement that the entire visible capsule-to-card morph lasts 300 ms.

### 5.2 Standard card appearance

`card/animation/l.java` builds one `H` animation fragment per card. The card fragments are scheduled at `33 ms × cardIndex` (first card starts at 0 ms, next at 33 ms, etc.).

`card/animation/H.java` animates the following properties:

| Property | From → to | Timing / details |
|---|---|---|
| Card scale | 0.4 → 1.03 | 300 ms standard; 240 ms alternate mode |
| Card translation X | Current/starting offset → 0 | Same main duration |
| Card translation Y | Card-start location offset → 0 | Same main duration |
| Card bounds/size | Compact/capsule-related geometry → measured card geometry | Size/bounds fragment uses the main duration |
| Card foreground black overlay alpha | 1 → 0 | 200 ms standard or 140 ms alternate; starts after 100 ms |
| Content alpha | 0 → 1 | 300 ms standard or 240 ms alternate |
| Content blur radius | 12 dp → 0 | 300 ms standard or 240 ms alternate |
| Shadow/other card state | Restored to expanded-card state | Separate card property fragment |

For the alternate `C0819i` configuration, the key values visible in source are 240 ms for the principal scale/translation/content operations and 140 ms for the foreground fade, with the fade still delayed 100 ms. This alternate mode is conditional; it is not the universal card-appear timing.

### 5.3 Interrupted/continuation card appearance

`C0820j` creates `G` per-card fragments. The `G` fragment reads current card state, including scale and `AnimatorState`, and animates back toward expanded-card state:

- Scale returns to 1.03, with a lower bound of 0.4 for the starting state.
- Translation X/Y return to zero.
- Width/height recover to the measured card size.
- Shadow recovers toward the expanded-card value.
- Foreground overlay fades away.
- Content alpha returns to 1 and content blur returns to 0.

The appear duration envelope is up to 400 ms, with 33 ms index-dependent offsets. Cards that were still transparent are assigned stagger offsets relative to the last zero-alpha card; this is a recovery path, not simply the normal `H` sequence replayed from the beginning.

### 5.4 Capsule disappear side

`capsule/animation/A.java` chooses the actual capsule disappear fragment:

- If the call is marked interrupted, it uses `capsule.animation.s` (`AppearByInterrupt`/interrupt-aware counterpart class naming aside, it is selected as the disappear branch here).
- If the capsule container is in its mini state, it selects the mini-capsule branch `E`.
- Otherwise it uses `capsule.animation.y`, the normal `DisappearAnimatorFragment`.

In the normal `y` branch:

- Capsule container bounds animate toward the centered cutout-sized rectangle using a `LinearInterpolator`.
- Capsule content alpha moves to 0, scale to 0.1, translation is recalculated from measured geometry, and blur moves toward 9 dp.
- Paired left/right “moon” views reposition/fade as a separate parallel property track.
- The main collapse uses 300 ms, or 150 ms when the special `C0792a` configuration is provided.
- A final 50 ms linear stage moves the capsule bounds from the cutout-sized rectangle to a center point.

Thus, the normal visible capsule geometry is about 350 ms for the normal 300 ms branch (or about 200 ms for the 150 ms branch), separate from the status-bar payload.

`A.java` separately creates a `StatusBarAnimationData` payload of type `SHRINK_IN` with durations `[300, 500]`. This totals 800 ms. When the relevant flag disables the status-bar effect, the durations are zeroed. The `N` status-bar fragment / listener bridge is not the same thing as the capsule view's own local collapse animator.

---

## 6. Expanded card → capsule (`CARD_TO_CAPSULE`)

### 6.1 Scene builder and track ordering

`animatorscenes/Q.java` is the normal builder. If the card container exists, it creates:

1. A capsule track through `com.heytap.log.collect.auto.d(context, C0753c(...)).k()`.
2. A card track through `card.animation.m(cardViews, cardContainer, false, 28).k()`.

The root adds the capsule track and then the card track. By the confirmed `R()`/engine behavior above, they run **together**, not one after the other.

The pre-animation hook updates the capsule controller to `CARD_TO_CAPSULE`, requests the capsule state, and hands the scene name/completion callback into the OEM capsule controller. Start/end callbacks toggle controller state and clean up the scene state. The accepted event types are checked in the builder's `r(...)` method; feature-flagged fluid events are handled conditionally.

### 6.2 Per-card collapse (`card.animation.m` → `I`)

The standard `m` builder creates one per-card `I` fragment and schedules each card with 33 ms offsets. The fragment animates toward the capsule's compact location:

| Property | OEM source behavior |
|---|---|
| Scale X | 1.0 (or current scale for recovery) → 0.4 |
| Translation X | Current/initial offset → 0 |
| Translation Y | Current/initial offset → `cardStartLocation - itemCenter` |
| Width and height | Current/measured dimensions → 12% of card width for both target dimensions |
| Shadow | Expanded shadow state (default source value 0.8, or saved current state) → 0 |
| Foreground overlay | 0 (or saved current alpha) → 1 over 150 ms |
| Content alpha | 1 (or saved current alpha) → 0 over 150 ms |
| Content blur radius | 0 (or saved state) → 12 dp over up to 400 ms |
| Optional whole-card alpha | Can fade to 0 when the fragment flag is set; normal builder path does not request that option |

The scale/bounds path uses the OEM `g.b` PathInterpolator, `(.33, 0, .67, 1)`. The translation path uses `g.e`, `(.6, 0, .1, 1)`. The principal 400 ms operations use `max(400 - 33 × index, 0)` in recovery-aware mode; the 150 ms overlay/content-alpha operations use the corresponding 150 ms index adjustment where the fragment selects that mode.

The fragment uses the card root's `getCardStartLocation()` and the per-item center positions supplied by the container. The final target is therefore geometry-derived from the active device/layout, not a fixed screen coordinate.

### 6.3 Capsule appear track (`C0801j`)

The capsule reveal is created in the overloaded helper `com/heytap/log/collect/auto/d.java` (constructor path selecting mode 7). This code constructs `C0801j(capsuleContainer, capsuleView, contentView, 0)`, adds an `EXPAND_OUT` status-bar fragment with `[200, 400]`, total 600 ms, 50 ms delay, and adds a `Z` condition/timer fragment configured with 950 ms and a 250 ms callback threshold.

`C0801j` is the actual four-stage `AppearWithOffsetAnimatorFragment`. It reads measured capsule/container dimensions and resource dimensions at runtime. Its sequence is:

| Stage | Duration | Main action |
|---|---:|---|
| 1 | 50 ms | Start at a center-point/offset geometry and expand to the capsule cutout rectangle; paired moon positions begin moving |
| 2 | 200 ms | Expand toward `capsule_middle_state_width` and the configured extra expansion height; container rectangle and moon tracks animate together |
| 3 | 300 ms | Expand toward `capsule_appear_extra_expansion_width + capsule width`; reveal content (alpha), scale it into place, offset it, and reduce blur from 9 dp |
| 4 | 400 ms | Settle container to final capsule bounds; normalize content scale and translation and finish paired moon movement |

The four inner `AnimatorSet`s are explicitly joined with `playSequentially`. Within each stage, rectangle, content-state, and moon animators run together. The resource selection can differ for dewdrop-screen mode (`capsule_appear_extra_reduce_height_for_dewdrop_screen` versus the regular reduce-height resource). This is a good example of why the port should preserve the resource-driven geometry and not replace it with hardcoded pixels.

The `Z(950 ms, threshold 250 ms)` fragment is a state/condition callback, not an extra visible 950 ms animation after the four stages. The `N` fragment is a status-bar bridge, not the same as `C0801j`'s on-screen capsule bounds/content animation.

---

## 7. Interrupted card → capsule (`CARD_TO_CAPSULE_BY_INTERRUPT`)

`animatorscenes/P.java` is a separate builder, not just a boolean flag inside the normal path.

### 7.1 Selection and scene composition

- It filters the active card list to `CardView`s whose `scaleX > 0`, so already invisible/fully collapsed items are excluded.
- Its card side selects `C0821k` for the non-toggle interrupted branch; the toggle/recovery branch can select `card.animation.m` with a different configuration.
- Its capsule side selects one of two helper-built capsule scenes, depending on the interrupted toggle state.
- The root adds capsule/card tracks in parallel.
- In toggle mode, it may also add an `EXPAND_OUT` status-bar fragment with `[200, 400]`, total 600 ms, zero delay.

The pre-animation hook sets the capsule controller's active scene to `CARD_TO_CAPSULE_BY_INTERRUPT`, records the previous `CAPSULE_TO_CARD` state, enables the relevant transition state, and passes the scene completion callback into the capsule controller. The callback fields are used to advance the state machine when both required sub-events complete. The `m()`/completion path restores the card window/container state except where a special event path delegates to the base scene handler.

### 7.2 Interrupt-aware card collapse (`C0821k`)

For each still-visible card, `C0821k` starts from current `CardView` values and `AnimatorState` where available. It moves:

- current scale → 0.4;
- current translations → capsule-aligned translation;
- current bounds → 12%-width compact bounds;
- shadow → 0;
- foreground overlay → 1;
- content alpha → 0;
- content blur → 12 dp.

The principal geometry/scale/shadow/content operations use `max(400 - 33 × index, 0)`; the overlay uses `max(200 - 33 × index, 0)`. Those index-adjusted durations preserve the current partially animated state and let an interrupted set of cards converge without replaying the entire clean-start timeline.

### 7.3 Interrupt-aware capsule collapse

`capsule.animation.s` is the interrupt-specific capsule disappearance fragment. It checks current measured container/capsule dimensions and chooses its collapse path based on whether the current capsule width exceeds its initial compact width. When larger, it first animates toward the cutout-sized state and then collapses to the center point; when already small enough, it can skip the wider intermediate phase. Its state helper animates content alpha/scale/offset/blur and moon positions alongside container geometry. The `s` class contains separate constructor modes with different 300/250/500 ms or 200 ms + 50 ms envelopes; do not reduce every interrupt case to one universal 600 ms timeline.

---

## 8. OEM interpolator constants recovered

From `seedling/util/g.java`:

| Name used in source | PathInterpolator control points |
|---|---|
| `g.b` | `(.33, 0, .67, 1)` |
| `g.c` | `(.3, 0, .1, 1)` |
| `g.e` | `(.6, 0, .1, 1)` |
| `g.f` | `(.17, .23, .83, .95)` |
| `g.g` | `(.17, .56, .1, 1)` |
| `g.h` | `(.3, 0, .83, .88)` |
| `g.i` | `(.17, .12, .67, 1)` |

The same utility also has additional static path definitions that are not all used by the specific primary morph tracks described in this report. Do not assign names like “spring” or “bounce” to these curves without a source-backed mapping; they are Android PathInterpolator cubic control points.

---

## 9. Controller lifecycle and state coordination

The scene builders do more than create animators. Their hooks are important to replicate correct behavior:

- `p(...)` runs pre-animation setup: resolve whether this is normal or toggle/recovery mode; tell the capsule controller which `AnimatorSceneType` is active; prepare card window/card container state; pass transition completion callbacks; and, for some capsule events, save a touch hot area from the capsule container's measured bounds.
- `n(...)` handles transition start/activation state, including event-dependent controller flags and capsule state.
- `o(...)` handles transition completion and clears controller flags.
- `m(...)` handles cleanup/reset; interruption and selected fluid event types can delegate to the base builder instead of taking the default reset path.
- `r(...)` filters/recognizes event types. Some fluid event cases are feature-flag gated.
- `P.x(...)` advances the state machine only when both internal completion booleans are true.

Several controller methods are obfuscated (`u`, `v`, `x`, `y`, `p`, `B`), and a decompiled Java call site does not establish the full semantic contract of every method. The report therefore records the call ordering and visible arguments, but does not invent human-readable meanings for every obfuscated method.

---

## 10. Host / window architecture: what cannot be ported unchanged

`card/window/i.java` is `SeedlingCardWindowController`. It:

- obtains `ContextHandler.Companion.getInstance().getSysUiCtx()`;
- obtains the `WindowManager` from that SystemUI context;
- inflates `R.layout.seedling_card_root` into the card root;
- adds/removes/updates the root through `WindowManager`;
- creates `WindowManager.LayoutParams` with type **2017**, full-screen dimensions, plugin flags, title `SeedlingCard`, gravity `TOP`, `layoutInDisplayCutoutMode = 3`, and `setFitInsetsTypes(0)`.

This is an OPlus SystemUI plugin window path. A normal third-party Motorola app cannot assume access to the OPlus `ContextHandler`, the SystemUI process context, the plugin's private window type/flags, or the OPlus capsule singleton. Copying this controller literally into an ordinary app would not make the morph work.

Other OPlus dependencies on this side include:

- capsule controller/singleton and status-bar listener infrastructure;
- `ChangeListenerManager` and the Seedling status-bar animation bridge;
- OPlus plugin resource IDs and dimensions;
- COUI/OPlus view classes and view managers in the card/capsule hierarchy;
- private/SystemUI state-machine events and view-models;
- some blur/window behavior (e.g. OPlus `ViewRootManager` paths in adjacent card/instant rendering classes).

### Portability decision

| Component | Port strategy | Why |
|---|---|---|
| `H`, `I`, `G`, `C0821k`, `C0801j`, capsule state helpers | **Port original logic first** | Their animation math is predominantly standard Android View/Animator behavior. |
| OEM cubic interpolators and timing values | **Keep verbatim** | Plain Android `PathInterpolator` values. |
| Geometry calculations using measured sizes and resource dimensions | **Keep algorithm; adapt resource access** | Preserve responsive measurement; move OEM dimension constants into app resources only if the OEM resource table cannot be directly consumed. |
| Card/capsule visual view classes | **Reuse/adapt original layout and view behavior** | Depends on COUI widgets/OPlus classes; replace only those unavailable dependencies. |
| `SeedlingCardWindowController` / type-2017 SystemUI window | **Replace host/window layer** | Requires OEM SystemUI privileges/context. Use an app-owned permitted presentation host on Motorola. |
| Capsule singleton, SystemUI status-bar bridge, `ChangeListenerManager` | **Replace integration callbacks** | These interfaces are private to OPlus SystemUI/plugin process. Keep the scene contract and timing, adapt the bridge. |
| OEM state machine and event/view-model classes | **Map to app media/capsule state machine** | App cannot receive the exact private OPlus events. Preserve transition states and completion synchronization. |
| Optional blur/render-manager path | **Use source-preserving adapter/fallback** | Keep the 9 dp / 12 dp targets and state interpolation; adapt the rendering API if the Motorola host lacks OPlus blur. |

**Phase 1 decision:** there is no source-based reason to rewrite the core capsule/card property animation from scratch. The animation fragments are strong candidates for direct Kotlin/Java adaptation. The main unavoidable reconstruction is the SystemUI-host, window, singleton/controller, resource and event integration—not the visual interpolation math itself.

---

## 11. Source decompilation caveats and confidence

- This report is based on the decompiled source extracted from the uploaded plugin APK archive, not on source code from an official public repository.
- Several identifiers are obfuscated or synthetic. Where a semantic name is not visible in source, this report keeps the class/method name and describes only observable operations.
- `AnimatorSceneType.java` includes a JADX enum/SSA reconstruction warning. Scene names are clear; treat numeric codes cautiously.
- Some Kotlin default-argument/bitmask constructor calls are rendered awkwardly by JADX. The report describes visible selected branches and property values, but avoids over-interpreting every synthetic flag.
- Values that depend on runtime measurements, resource dimensions, number of cards, feature flags, current `AnimatorState`, or capsule state cannot be reduced to a universal fixed pixel/timing value.
- No Android build, emulator run, or Motorola device test was performed as part of Phase 1. This is a source trace, not an execution verification.

---

## 12. Phase 1 completion checklist

- [x] Reopen the actual decompiled Seedling plugin source archive.
- [x] Identify capsule-to-card, card-to-capsule and interrupt scene builders.
- [x] Resolve the root AnimatorSet sequential/parallel behavior from engine source.
- [x] Trace per-card appear and disappear properties, timings and stagger.
- [x] Trace capsule disappear normal and interrupt variants.
- [x] Trace the four-stage capsule appear geometry/content sequence.
- [x] Record the OEM PathInterpolator constants used by the morph.
- [x] Trace scene lifecycle hooks and state-machine coordination at call-site level.
- [x] Identify OPlus-only window/controller/status-bar dependencies.
- [x] Produce a source-backed portability decision for Phase 2.
- [x] Leave the app project unchanged.

**Phase 1 is complete.** Phase 2 can now port the original animation fragments and values, while replacing only the unavailable OPlus host/integration boundary. The source trace does not by itself prove that the animation has been integrated or run on Motorola.

---

## 13. Continuation of the interrupted DEX/plugin investigation

This section records the continuation work performed after reopening the supplied SystemUI DEX decompiler archives and the separate `SystemUIPlugin.apk_Decompiler.com.zip`. It is not merely a restatement of the earlier morph summary.

### 13.1 Plugin contract resolved from the actual SystemUI DEX files

The actual renderer service is:

`com.oplus.systemui.plugins.seedling.plugin.SeedlingPluginService`

It extends Android `Service` and implements:

`com.android.systemui.plugins.statusbar.SeedlingPlugin`

The interface is in `classes2.dex_Decompiler.com.zip` and declares:

- Plugin action: `com.android.systemui.action.OPLUS_PLUGIN_SEEDLING`
- Interface version: `1`
- `bindStub(IStub)`
- `onCreateView(int, ViewGroup)`
- `onStateChange(Bundle)`
- `call(Bundle)`
- change-listener and dump methods
- IStub host callbacks including `dispatchEvent`, `getBackgroundColor`, `getProxy`, `onSeedingNotificationDataChange`, `requestScreenState`, and `startPopupMenu`.

The service manifest in the plugin APK independently confirms the `OPLUS_PLUGIN_SEEDLING` service action and declares `SeedlingPluginService` as a non-exported, direct-boot-aware service. `SeedlingPluginService.bindStub` distributes the host stub to the card/capsule view models, AOD model, capsule controller, notification manager and call handler. Its `onCreateView` creates the capsule root hierarchy for view types `0` and `1`, and a `FakePluginFrame` for type `4`. It does not expose a general-purpose third-party overlay API.

### 13.2 The similarly named `CapsulePlugin` is a different interface

`classes7.dex_Decompiler.com.zip` contains:

`com.android.systemui.plugins.statusbar.CapsulePlugin`

Its action is `com.android.systemui.action.PLUGIN_CAPSULE`. It is not the interface implemented by `SeedlingPluginService`.

The actual SystemUI loader path in `classes4.dex_Decompiler.com.zip` calls:

`PluginManager.addPluginListener(this, SeedlingPlugin.class, false)`

and, when connected, stores the plugin, creates a `SeedlingHost`, calls `seedlingPlugin.bindStub(seedlingHost)`, calls `checkAvailable`, and starts `notificationLiveAlertInteractor` with that `SeedlingPlugin`. This is direct evidence that the Seedling renderer service is loaded through the `SeedlingPlugin` API, not the separate `CapsulePlugin` contract.

### 13.3 Focused DEX archive map

A targeted source/Smali symbol search across the supplied `classes.dex` through `classes9.dex` decompiler archives produced this mapping:

| Archive | Identifiable relevant classes / role |
|---|---|
| `classes2.dex_Decompiler.com.zip` | `SeedlingPlugin` contract and `MediaSeedlingControlEx` base type |
| `classes3.dex_Decompiler.com.zip` | `MediaSeedlingControlExImpl`, the listener that observes Seedling plugin load/remove events and tracks whether Fluid/Seedling is loaded |
| `classes4.dex_Decompiler.com.zip` | `SeedlingPluginManager`, `OplusMediaSeedlingController`, `OplusSeedlingMediaDataCombineLatest`, media clients, `MediaLiveAlertController`, and `MediaLiveAlertProvider` |
| `classes7.dex_Decompiler.com.zip` | Separate `CapsulePlugin` contract plus generated/default `SeedlingPlugin` interface companions/types |
| `classes9.dex_Decompiler.com.zip` | Supplementary/synthetic media action and media-data helper code |
| `classes.dex`, `classes5.dex`, `classes6.dex`, `classes8.dex` | No direct hit for the focused named symbols searched in this cross-check. This is not proof that those DEX files contain no related code; obfuscated or indirectly named code may not be identified by a symbol search. |

The plugin APK is the primary source for the actual capsule/card renderer and morph classes. The SystemUI DEX files provide the API contract, plugin loader, media-session pipeline and integration points. They are separate source layers and should not be mistaken for one monolithic implementation.

### 13.4 Media-session/controller integration found in DEX

`OplusMediaSeedlingController` constructs a `SeedlingMediaData` model and selects either `SpotifyMediaBrowserClient` or `MediaControllerClient` according to the Spotify/OPlus controller compatibility check. It exposes distinct operations for:

- media button actions (`executeMediaAction`),
- recommendation actions (`executeRecommendationAction`), and
- seek (`executeSeekToAction`).

The seek path checks the `PlaybackState` action bit for seek support before calling `MediaController.TransportControls.seekTo`; the Spotify fallback has an additional client refresh branch. This establishes the OEM data/control source that feeds the Live Alert media notification, but it does not mean this SystemUI controller can be copied into an ordinary Motorola app.

`MediaLiveAlertController.sendLiveAlertData` constructs a real Android `Notification.MediaStyle` notification, puts its model bundle under the `oplus.mediaData` extra, builds a `StatusBarNotification`, then calls the Card Server provider authority `com.oplus.card.server.systemui.provider` with the send/cancel method and the SBN in the request bundle. The distinct `MediaLiveAlertProvider` in the SystemUI media DEX handles button-click, size-change and destroy callback methods. Keep these provider callbacks separate from the Seedling plugin's service loader contract.

**Integration boundary caution:** these sources prove the media-data producer, provider call and Seedling plugin loader separately. They do not, by themselves, prove that a single direct method call runs from `MediaLiveAlertController` into `SeedlingPluginService`; the Card Server/provider/interactor layers sit between those responsibilities. The port should reproduce the observable app-side data/control contract rather than imitate an unproven direct call chain.

---

## 14. Additional morph details resolved in the continuation

### 14.1 The overloaded helper `d` is now mapped to the exact capsule fragments

The earlier notes identified the helper's scene modes, but the constructor-to-mode mapping has now been checked directly in `com/heytap/log/collect/auto/d.java`:

- `d(Context, Function0)` assigns mode `7`. Its `k()` branch creates the standard `C0801j` `AppearWithOffsetAnimatorFragment`, the `StatusBarAnimationFragment` `N` with an `EXPAND_OUT` payload (`200 + 400`, declared 600 ms), and a `Z` fraction-condition fragment. These are composed into one capsule scene.
- `d(Context, O)` assigns mode `8`. Its `k()` branch creates the interrupt-aware `C0802k` `AppearWithOffsetByInterruptAnimatorFragment` and attaches an animation-end listener.

This resolves which appearance fragment is selected by each call site:

- Normal `Q` / `CARD_TO_CAPSULE` uses `d(Context, Function0)` → mode 7 → `C0801j`.
- `P` / `CARD_TO_CAPSULE_BY_INTERRUPT` chooses mode 7 or mode 8 according to its computed toggle/recovery condition. The mode-8 branch uses `C0802k`, which starts from current capsule geometry rather than assuming the initial collapsed geometry.

### 14.2 The normal capsule reveal is a 4-stage sequential scene, not four independent full-scene animations

`C0801j.g(...)` explicitly constructs four `AnimatorSet`s. Each stage uses `playTogether(...)` for its geometry, content-state and moon/side elements; a parent set then uses `playSequentially(stage1, stage2, stage3, stage4)`.

The four stage durations are:

1. `50 ms`: initial capsule/cutout geometry alignment and content/side setup.
2. `200 ms`: move toward the middle-width state and expansion-height geometry.
3. `300 ms`: width expansion and content reveal/blur transition.
4. `400 ms`: settle to final capsule bounds and moon/content positions.

Total sequential fragment duration: **950 ms**. The dimensions are measurement/resource-driven, including `capsule_middle_state_width`, `capsule_appear_extra_expansion_height`, `capsule_appear_extra_expansion_width`, and the normal/dewdrop-screen extra-reduce-height resource. It is not a fixed pixel path.

### 14.3 The interrupt-aware capsule reveal is conditional

`C0802k` starts from the capsule's current measured rectangle. If its current width is below `capsule_middle_state_width`, it first adds a 200 ms stage to bring it to the middle state. It then runs a 300 ms expansion stage and a 400 ms settle stage. If the current width is already at or beyond the middle width, the initial 200 ms stage is omitted. Thus this branch is nominally **900 ms or 700 ms**, depending on the current capsule state, rather than always 950 ms.

### 14.4 Fraction-condition callback timing corrected

`Z(950, 0, 250, callback)` is not a 950 ms delayed callback. It runs a 950 ms `ValueAnimator` and invokes the callback once when `animatedFraction * 950` exceeds `250`; the threshold is therefore reached at approximately 250 ms elapsed (subject to the next animation frame). The callback and the card-scene completion flag are synchronized by the scene builder before it signals the state machine.

This distinction is important for recreating the event handshake: **950 ms is the fraction animator's full duration; 250 ms is the condition threshold.**

### 14.5 Interrupt collapse and normal collapse remain separate

The `CARD_TO_CAPSULE_BY_INTERRUPT` builder filters the card list to views whose current `scaleX > 0`. In its non-toggle path it selects `C0821k`, which reads each card's saved/current animator state and collapses from the current scale, translation, bounds and foreground/content alpha rather than resetting all cards to an assumed pristine state. The standard path uses the regular card-collapse orchestration (`m` with per-card `I` fragments). The port must keep this current-state recovery behavior; simply restarting the normal animation from scale `1` would visibly jump when interrupted.

---

## 15. Final Phase 1 source/port decision

After the continuation, the source investigation now covers both sides of the original hand-off:

1. **Plugin-side renderer and morph:** actual `SeedlingPluginService`, capsule/card view roots, scene builders, animation fragments and engine composition from the supplied plugin APK decompiler archive.
2. **SystemUI-side loader/data integration:** `SeedlingPlugin` interface and `SeedlingPluginManager`, media-data controller/client layer, and MediaStyle notification/provider layer from the supplied SystemUI DEX archives.

### What can be carried forward as original logic

- Standard Android `Animator`, `AnimatorSet`, `ValueAnimator`, `View`/`Drawable` property updates, animation ordering, path interpolation, measured-geometry calculations, current-state capture and completion synchronization.
- Original scene branching: normal, interrupt, toggle/recovery, and no-animation event routes.
- Original capsule dimensions/resources and their measurement-based formulas, after resource IDs are mapped.
- Original media model/control semantics as a behavioral reference, implemented through public Android media-session APIs in the Motorola app.

### What has to be adapted/replaced on Motorola

- `SeedlingPluginService` and the `SeedlingPlugin`/SystemUI plugin-manager binding contract.
- SystemUI-only `ContextHandler`/host stub and private dependency injection.
- OEM capsule/card singleton ownership, status-bar animation notifications, private state-machine event sources and `ChangeListenerManager` bridge.
- OEM window type/flags and the OPlus card window controller.
- OPlus-specific view classes, resources and private blur/window APIs where unavailable.
- OEM media producer/provider chain, because an ordinary Motorola app cannot call the privileged OPlus Card Server provider or load into the OPlus plugin manager.

**Phase 1 is complete as a source investigation.** The interruption-sensitive animation selection and the plugin/DEX contract are now cross-checked. No app implementation was changed in Phase 1, and no Android build, emulator run or Motorola device test is claimed.

### 13.5 Decompiler completeness check against the plugin APK method report

The plugin archive includes a JADX method report (`jadx-report.json`). Its overall counts are:

- 25,923 generated methods
- 2,255 not emitted (includes synthetic/inlined cases per report interpretation)
- 1,503 methods with no bytecode body
- 47 failed methods
- 0 inconsistent methods

I filtered the status entries for the morph scene/card/capsule animation packages and the identified core classes. No method in the identified morph implementation was marked `failed`. The four `no_bytecode_body` entries in the morph package were declarations, not missing animation bodies:

- `C0.c(...)`, `C0.f()`, and `C0.k()` are abstract methods on the `SimpleSceneBuilder` base class.
- `a0.k()` maps to the `InterfaceC0750a0` interface declaration.

This explains the apparently missing entries in that slice. It does **not** mean all 47 APK-wide failed decompilations are harmless; those global failures were not treated as morph-source failures. For any later code port, the relevant methods should still be checked against Smali/DEX when JADX output is ambiguous.
