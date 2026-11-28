# RecreateTM Live Alerts – ColorOS 17 upgrade report

## Build status (read this first)
**NOT built or run.** The environment I worked in has no Android SDK, no Gradle and no network, so I could not
run `./gradlew assembleDebug`, and I could not test on a Motorola Edge 70 Pro. What I did instead:
- read every Kotlin file, the manifest, Gradle files and resources before editing;
- re-read all new code for API/signature correctness and checked brace/paren balance on every file;
- kept Gradle dependencies and manifest unchanged (nothing new is required – see "Manifest" below).

Expect that the first Android Studio sync may surface a few compile errors I could not catch by reading.
The most likely spots, if any: `Modifier.animateItem(...)` named parameters (LiveAlertStack.kt),
`Icons.AutoMirrored.Rounded.VolumeUp` (AlertCards.kt), `Brush.linearGradient(vararg stops…)` (GlassSurface.kt),
`ContextCompat.registerReceiver` (ChargingMonitor.kt). Paste any errors back and I'll fix them.

## What changed
| File | Change |
|---|---|
| `model/LiveAlert.kt` | New kinds/fields: `CHARGING`, `ActionRole` (answer/decline/stop/pause/lap/…), `paused`, `incoming`, `deviceCount`, `batteryPercent`. New priority order (call → recording → timer → stopwatch → … → media → hotspot → charging) |
| `data/AlertRepository.kt` | Per-alert dismissal (`dismiss`) that never touches other alerts or the source notification; incoming calls auto-open the stack and fold to the capsule when answered; stable ordering for dismissed media |
| `ui/GlassSurface.kt` (new) | The glass material (layers below) |
| `ui/AlertCards.kt`, `ui/CardIcons.kt` (new) | Exact-layout cards for recording, stopwatch/timer, music, hotspot, call, charging + generic |
| `ui/LiveAlertStack.kt` (new) | Vertical stack, spring add/remove/reflow, swipe-to-dismiss per card, swipe-up folds, press feedback |
| `ui/LiveAlertCapsule.kt` | Now compact-only; animated hand-off to the stack; recording dot, charging icon, secondary-activity badge kept |
| `ui/CapsuleParts.kt` | Progress bar rewritten as a smoothed "comet" bar (matches the reference); play/pause Lottie tintable |
| `service/CapsuleWindowHost.kt` | One host, two windows: capsule (pinned to the real `DisplayCutout`) + stack window (blur-behind). Blur-enabled listener, outside-touch collapse, full cleanup in `detach()` |
| `service/ChargingMonitor.kt` (new) | Charging alert from `ACTION_BATTERY_CHANGED`, registered in the existing overlay service and unregistered in `onDestroy` |
| `parser/*` | Caller photo + operator name for calls, paused detection, hotspot actions, 5 actions kept |
| `util/TestAlerts.kt`, `MainActivity.kt` | Demo buttons for every card incl. "Full stack" |

## Glass rendering (all cards use `GlassSurface`)
1. Background blur – window-level `FLAG_BLUR_BEHIND` on the stack window (only when cross-window blur is enabled; listener keeps this live, e.g. battery saver).
2. Deep black translucent base (α 0.80 with blur, 0.94 without – always dark).
3. Dynamic colour washes (kind colour; album-art dominant colour for music).
4. Diagonal sheen + soft reflection band.
5. Moving light sweep (incoming call card).
6. Ambient inner glow along the bottom edge.
7. Content.
8. 1 dp gradient rim + brighter top lip, plus a soft drop shadow.
The compact capsule stays pure black on purpose so it merges with the camera hole; it keeps its existing contour-glow ring.

## Real vs. demo-only
Real (driven by Android APIs): stacked cards from live notifications and MediaSessions; media controls/seek; caller name, photo (CallStyle person icon), operator name (`TelephonyManager.networkOperatorName`); charging alert; per-card dismissal; cutout-aware capsule; the controls below *when the source notification exposes a matching action*.
- **Recording**: stop / pause-resume / speaker / mic buttons appear only if the recorder's notification has an action with a recognisable label (English labels only). Unknown actions fall back to plain pills.
- **Stopwatch**: pause/resume + lap likewise, from the Clock notification's actions.
- **Call**: Answer / Decline / Hang up fire the notification's real `PendingIntent`s; if the dialer provides none, no buttons are drawn.
- **Hotspot "Turn off"**: shown only if the hotspot notification itself has such an action. Otherwise tapping the card opens its settings intent (fallback: wireless settings).
- Test alerts use local demo lambdas (clearly separate; `isTest = true`).

## Limitations / needs privileged access
- **Shaped background blur** (blur clipped to the rounded card, as ColorOS SystemUI does) is not available to normal apps. Public API only gives a rectangular window blur, so the blur region covers the stack's bounding box including the small gaps between cards. A toggle turns it off; the fallback is a darker synthetic glass.
- **Toggling the hotspot, or controlling the screen recorder's speaker/mic, directly** requires system permissions. Not faked.
- **Heart/like button** from the music reference is omitted – there is no public API for it.
- **Audio output** opens the Settings media-output panel (`com.android.settings.panel.action.MEDIA_OUTPUT`), falling back to the volume panel; behaviour is OEM-dependent.
- **Incoming call** UI is only as capable as the dialer's notification; Android does not let a third-party app answer/decline calls itself without being the default dialer.
- At most 4 cards are shown at once (the 5th+ stay reachable through the capsule badge/swipe).
- Reordering animation relies on `LazyColumn` item animations; capsule→card transition is a scale/fade hand-off between two windows, not one shared-element morph.
- Performance on Motorola Edge 70 Pro is untested. Tickers run only while a visible card needs them; infinite animations run only for the live capsule ring, the recording dot and the ringing-call card.

## Manifest / Gradle
`AndroidManifest.xml` and Gradle files are unchanged: the battery receiver is registered at runtime, the operator name needs no permission, and Lottie/Compose/material-icons-extended are already dependencies. Existing permissions and services were reused – no new service, alert manager or duplicate overlay was added (the second window is owned by the same `CapsuleWindowHost`).

## First things to test on device
1. Setup screen → Test alerts → **Full stack**; check card order, glass look with blur on/off.
2. Swipe one card sideways (others must stay), swipe up (folds to capsule), tap outside.
3. **Incoming call** test (auto-opens), then Answer (folds into capsule with timer).
4. Real: start a screen recording, a stopwatch, play music, enable hotspot; see which actions your ROM exposes.
5. Plug in a charger: card shows for ~6 s, then tucks into the capsule badge.
