# SOURCE_MAP – ColorOS 17 music Live Alert

**Build status: NOT compiled, NOT run.** No Android SDK/Gradle/network in the work environment, so nothing was built or tested on a device. Expect to fix a few compile errors on first sync.

**Important input correction.** The `classes*.dex` files supplied are raw DEX bytecode, *not* decompiled Java/smali (the brief says "Java source … smali present"; they were not). I wrote a small DEX parser (`dexlib.py`-style: string/type/method tables + a bytecode walker that lists string constants, invoked methods, field accesses and numeric constants per method). Everything marked VERIFIED below comes from that output; no method *logic* (branch conditions) was decompiled, so conditions are INFERRED where noted. The previous "live-alerts-with-coloros-media-card.zip" was not supplied; I modified the project already in this conversation (LiveAlerts_Updated), which already had one `MusicCard` in `AlertCards.kt` + `LiveAlertStack`/`AlertRepository` – I replaced that card, no second flow was created.

Labels: DIRECTLY REUSED · ADAPTED · PORTED · REIMPLEMENTED · NOT FOUND · BLOCKED. Evidence: VERIFIED / INFERRED.

## 1. Flow traced
Playing session → `OplusMediaSeedlingController` (classes4; `mediaDataUpdateListener`, `screenStateBroadcastReceiver` SCREEN_ON/OFF, `foldObserver` "oplus_system_folding_mode", `panoramicAodObserver`, `wakefulnessObserver`) → `OplusSeedlingMediaDataCombineLatest.onMediaDataLoaded/onMediaDataRemoved` (orders `SeedlingMediaData`, logs isCurrentPlaying/isOldPlaying; comparators `compareByDescending/thenByDescending`) → `MediaSeedling.onMediaDataLoaded/updateSeedlings/handleEvent` (flags: allowCreateCard, isShowKeyguard, isOccluded, isFold, isScreenOn, isPanoramicAod, isUmsSeedlingShowOnLockScreen, isMediaSeedlingShowOnStatusBar, notificationSortedAllowed, isMilestone, isUpdateMedia, disableSeedlingFlags) → `MediaLiveAlertController.sendLiveAlertData` builds a `Notification` (MediaStyle, extras `oplus.mediaData`→`playerArr[]`, each with bundles `oplus.livealert.capsule` and `oplus.livealert.card`) and `sendDataToPlugin` calls `ContentResolver.call("com.oplus.card.server.systemui.provider", …"content"=sbn…)` → Seedling plugin renders **capsule and card from the same payload**. Capsule→card change is signalled back as provider method `onLiveAlertSizeChanged` (→ `MediaLiveAlertController.onSizeChange`, "oldSize/newSize"); `onLiveAlertDestroy`→`destroy`; `buttonClick`→`MediaLiveAlertProvider.handleButtonClick` → `serverEventMap[EventType]` ("MediaEvent") → `MediaSeedling.handleEvent` (keys MediaPlayId, MediaActionType, MediaActionName, MediaActionSeek, MediaRecommendation, CardEntranceEvent) → `OplusMediaSeedlingController.executeMediaAction/executeSeekToAction/executeRecommendationAction` → `MediaAction.getAction().runOn(...)` (classes9 `executeMediaAction$1$1`).
VERIFIED. The tap→expand animation itself is inside the plugin host (not in any supplied file): NOT FOUND.

## 2. Component table
| Component | Status | Source / reason |
|---|---|---|
| Seedling media plugin page (element roles A,A1,B1,C1,D1,D2,D3,D4,E1–E5,D19–D24, data keys smallPic/appIcon/songName/artist/picture/value/duration/button*) | **FOUND, ADAPTED** | `extracted/assets/MediaControl.upk` → `pages/index.json`, `config.json` (id 268452006, entries statusbar/notification/lockscreen, card support `notification_sm|md|lg`, design-width 328). A declarative template for the Seedling renderer, not Android XML → cannot be inflated; its roles/colours/assets were mapped into `ui/SeedlingMusicCard.kt` |
| Plugin colours (song #ffffff, artist #8affffff, slider track #26ffffff / played #ffffff / text #8affffff, default bgColor #1acc5151) | ADAPTED | `pages/index.json`; applied in `SeedlingMusicCard` (bg tint alpha raised to 0.18 to keep the glow visible – deviation) |
| Button glyphs previous/play/pause/next (+ `*Disable`), spotifyDevices/Add/Remove, static voiceprint play/pause | **DIRECTLY REUSED** (SVG→VectorDrawable, path data unchanged) | `MediaControl.upk/assets/images/*.svg` → `res/drawable/seedling_*.xml`. Disabled variants used when session lacks skip action (same as controller's `previous_dark_disable`/`next_dark_disable`) |
| Lotties: playTransitionDark, pauseTransitionDark, previous_anim, next_anim, voiceprintDark, spotifyTransitionToPlay/Pause | **DIRECTLY REUSED** (renamed lowercase for Android raw rules; JSON unchanged) | `MediaControl.upk/assets/images/*.json` → `res/raw/seedling_*.json`. Spotify pair is imported but not yet wired (no Spotify-specific mode) |
| Play/pause transition direction | INFERRED | controller pairs pause glyph with `playTransitionDark`, play glyph with `pauseTransitionDark`; direction of morph not rendered/verified |
| Exclude list of apps (video/short-video etc.) | **DIRECTLY REUSED** | `assets/app_systemui_oplus_media_controller_config.xml` copied to `res/raw/oplus_media_controller_config.xml`, parsed by `data/MediaPolicy.kt` |
| Per-app `oplusActionConfig` (`oplusLike`/`ratingUri`), `lyricEntrance` policy | NOT IMPLEMENTED (BLOCKED: Oplus-private rating/lyric APIs) |
| Capsule 5 s timer | **PORTED** (constant VERIFIED: `kl 5000` before `Handler.postDelayed(statusBarTimeoutRunnable)` in `sendLiveAlertData`; trigger condition INFERRED: playing state and player id changed). Exposed as an **optional** setting (default off) because a hidden capsule cannot be tapped |
| Paused timeout | **PORTED**: `MediaTimeoutListenerKt.PAUSED_MEDIA_TIMEOUT` = 300000 ms, RESUME = 172800000 ms (classes2 `<clinit>`, VERIFIED). Paused card kept 5 min; sessions never seen playing are not auto-shown |
| Activation = playing, "connecting" counts | **PORTED** (`SeedlingMediaData.isPlayState/isConnectingState` seen; exact state sets INFERRED → PLAYING, BUFFERING, CONNECTING) |
| Screen-on / not-folded / AOD conditions | NOT PORTED: an overlay can only exist while the screen is on; fold/AOD flags are Oplus settings (BLOCKED) |
| Session selection/ordering | **REIMPLEMENTED**: playing first, newest start first (`postedAt`) – comparator fields not decompiled (INFERRED intent) |
| Public-API session source | **REIMPLEMENTED/ADAPTED**: `LiveNotificationListener` + `MediaSessionManager.getActiveSessions` + `MediaController.Callback` (existing project component, rewritten media section) |
| Payload model (title, artist, artwork, currentTime/duration, seekAvailable/seekEnable, btnList order prev/play/next/custom1/progress/custom0) | **ADAPTED** into `MediaInfo`/`LiveAlert`: seekEnabled from `ACTION_SEEK_TO`, canPrev/canNext from skip actions, custom actions (max 2) from `PlaybackState.customActions`, rating from `ACTION_SET_RATING` + `RATING_HEART` |
| Media actions | **REIMPLEMENTED** with `MediaController.TransportControls` (play/pause, skip, seekTo, setRating, sendCustomAction). OEM path (`LiveAlertPendingIntentService`, `MediaLiveAlertProvider`, `executeMediaAction`) is system-only: BLOCKED |
| Card glass/geometry/progress glow | **REIMPLEMENTED** (`GlassSurface`, `GlowProgressBar`): the plugin page has no coordinates ("level" strings are resolved by the native host); `barglow.agsl`/ConicLight appear only in `OplusMediaViewPagerAdapter` (QS panel), **not** in the Live Alert path (VERIFIED), so they were NOT used |
| Artwork bg colour (`getArtworkBgColor`) | REIMPLEMENTED: dominant colour of artwork bitmap |
| Capsule small picture + voiceprint | ADAPTED: art/app icon lead, `seedling_voiceprint_dark` Lottie while playing, static pause voiceprint when paused (D2 placement in the sm card INFERRED) |
| Capsule expansion animation | REIMPLEMENTED (two-window spring hand-off, see earlier report); original in plugin host: NOT FOUND |
| Heart / like (E4) | Shown only if the session supports `RATING_HEART` (REIMPLEMENTED heart glyph – plugin has only `spotifyAdd/Remove`), else first custom action, else empty |
| Output (E5) | Shown only if a system activity for `com.android.settings.panel.action.MEDIA_OUTPUT` or `Settings.Panel.ACTION_VOLUME` resolves; glyph REIMPLEMENTED (no generic output glyph found; OEM uses custom0 = `spotifyDevices` for Spotify). Not an in-app switcher |
| Recommendations strip (D19–D24), lyric, iconBeforeArtist (D4) | NOT IMPLEMENTED (need Spotify/Oplus-private data) |
| `MediaSeedlingControlExImpl` (classes3), `MediaSeedlingControlEx` (classes2) | Read: feature gating only (`isFluidDevice`, `isFullLiveAlertDevice`, `isLiteLiveAlertDevice`, `QSFeatureOption.disableMediaSeedlingFeature`); nothing to port |
| `SeedlingCardProvider`, `SeedlingPluginManager`, plugin loader (`oplus.seedling.provider` manifest meta-data lists `…MediaControl.upk`) | BLOCKED (SystemUI-internal; the plugin runtime that executes `.upk` is not in the dump) |

## 3. Not claimed
- No exact OEM geometry, timing curves or glass parity; no device test (Motorola Edge 70 Pro) was possible.
- Lottie transition direction, `onLiveAlertSizeChanged` semantics and the 5 s trigger condition are INFERRED.
- Artwork supplied only via URI is not loaded (bitmap metadata only).

## 4. Files
New: `data/MediaPolicy.kt`, `ui/SeedlingMusicCard.kt`, `res/raw/seedling_*.json`, `res/raw/oplus_media_controller_config.xml`, `res/drawable/seedling_*.xml`.
Changed: `model/LiveAlert.kt`, `data/AlertRepository.kt`, `data/SettingsStore.kt`, `service/LiveNotificationListener.kt`, `service/CapsuleWindowHost.kt`, `ui/AlertCards.kt` (old MusicCard removed), `ui/LiveAlertCapsule.kt`, `ui/GlassSurface.kt`, `util/TestAlerts.kt`, `MainActivity.kt`.
Build: `./gradlew :app:assembleDebug` (not run).
