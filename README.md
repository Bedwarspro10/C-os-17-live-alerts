# Live Alerts (ColorOS 17 capsule for Motorola / Hello UI)

Open this folder in Android Studio (Ladybug+ / JDK 17) → Sync → Run.
Android Studio generates the Gradle wrapper jar; `gradle/wrapper/gradle-wrapper.properties` pins Gradle 8.13.

## First run
1. Grant: Display over other apps → Notification access → Unrestricted battery → (optional) Accessibility for lock screen.
2. Tap **Test alerts → Full stack** (recording + stopwatch + music + hotspot, all open at once), or fire single alerts. Fire two to see the capsule's split badge.
3. Calibrate with the sliders (X / Y / extra width). Cutout is auto-detected from `DisplayCutout`.

## Where to tune
- `ui/CapsuleSpec.kt` — every dp value and spring constant from `specs_reference.txt`; ASSUMED ones are labelled.
- `parser/Heuristics.kt` — ETA regex and order/ride stage keywords.
- `parser/NotificationRouter.kt` — per-app parsing.

## Assets used
- `drawable/scenario_capsule_light_wheel.webp` → contour glow ring (`ContourGlowBox`).
- `drawable/capsule_aggregate_icon.xml` → fallback icon; `capsule_stat_highlight_call.xml` → call badge.
- `raw/` → audio_bars_playing, ic_volume_alarm_light, qs_hotspot…, play_button_to_pause_button, battery_charging (unused), coui_lottie_loading_small (unused).
  Other Lottie files in your zip have mixed-case names (illegal as Android raw resources) or are unrelated (biometric, gesture guides).


## ColorOS 17 upgrade (this revision)
See `IMPLEMENTATION_REPORT.md` for the full change list, what is real vs. demo-only, and open limitations.
- `ui/GlassSurface.kt` – the single black-glass material used by every card.
- `ui/AlertCards.kt`, `ui/CardIcons.kt` – recording, stopwatch/timer, music, hotspot, call, charging, generic cards.
- `ui/LiveAlertStack.kt` – stacked cards, per-card swipe dismissal, spring item animations.
- `service/ChargingMonitor.kt` – charging alert (registered/unregistered by the overlay service).
