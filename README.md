# ColorOS 17 Seedling Music Live Alert — app port

This project is the modified `C-os-17-live-alerts-main` application. It presents one music Live Alert flow: a compact Seedling-style capsule and its expanded horizontal media card.

## What changed

- The runtime alert pipeline is limited to active media sessions.
- The prior general notification routing, synthetic test-alert source and charging-alert source were removed.
- The actual plugin's `media_card_section.xml`, `MediaControl.upk`, Lottie/SVG/PNG assets and AGSL shader source were inspected and retained as original references/assets. The original Seedling capsule background/foreground shape XMLs are also used directly by the runtime capsule.
- The runtime media-card layout and view hosts adapt OEM-only widgets to app-owned Android views while retaining source dimensions, visual hierarchy, shader source and source-derived values.
- The card and capsule share the same public Android media-session model.

## Build

Open the project root in Android Studio with JDK 17 and Android SDK platform 36 installed. The supplied project includes Gradle 8.13 distribution settings but does not include the `gradlew` launcher scripts or wrapper JAR; use an installed Gradle 8.13 (or generate a wrapper) before syncing and running the `app` debug build. This execution environment had no Gradle executable or Android SDK, so no APK build is claimed.

## Audit

Read [`OEM_PORT_AUDIT.md`](OEM_PORT_AUDIT.md) for the exact direct-reuse/adaptation/replacement decisions, source paths, shader hashes, remaining limitations and verification status.
