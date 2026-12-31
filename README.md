# Game Booster — V1 Android App

A universal game booster / gaming companion for BGMI-type competitive games
(BGMI, Free Fire, COD Mobile and similar shooters). It prepares your phone for
a match with honest, real features — no fake FPS claims, no RAM-cleaner myths,
no game config-file modification, no server routing in V1.

## Features

- **First-run flow:** Splash (Lottie) → Language (8 languages) → 3 feature
  onboarding pages → Choose Games → Phone & Style → Permissions explainer.
- **Home:** live Ready Score (battery, temperature, RAM in use, storage, ping),
  one-tap BOOST, live ping/temp/battery chips, your games, daily tip.
- **Boost flow:** real checklist (Focus Mode DND, brightness lock, ping test,
  temperature/RAM checks) → Ready Report with score before → after, share card,
  launch game, session tracking, settings restored after the session.
- **Game Library & Detail:** detects installed competitive games (no
  `QUERY_ALL_PACKAGES`), search, add from installed apps, per-game profiles
  (Competitive / Balanced / Battery Saver), best-settings guide generated from
  your device specs, play time today (usage access).
- **Focus Mode:** Do Not Disturb, brightness lock, keep-screen-awake settings
  with real apply/restore and graceful permission handling.
- **HUD Overlay:** foreground-service overlay with battery, temperature,
  RAM in use, refresh rate, ping and session timer. Toggles, position, size,
  opacity, live preview, stop from notification.
- **Crosshair Overlay:** 5 styles, colour/size/opacity/thickness editor with
  preview, quick toggle.
- **Sensitivity Generator:** device + finger style + gyro + play style based
  camera/ADS/gyro values, copy, up to 3 saved profiles, share codes with
  import (checksum-protected). Starting point only — fine-tune in training.
- **Ping Test:** real TCP measurements, ping/jitter/packet loss, verdict,
  network type, history.
- **Stylish Name Maker:** unicode font styles, clan tags, symbols, copy,
  favourites.
- **Aim Trainer:** reaction test and 30-second tap-target drill with best scores.
- **Session Stats:** boost sessions, weekly play-time chart, battery used,
  peak temperature, break reminder setting.
- **Phone Gaming Score:** RAM / display / storage / ping / temperature
  breakdown with share.
- **Pro paywall UI:** Free vs Pro comparison. **Billing is not wired yet**
  (no Play product IDs) — purchase shows a "coming soon" state and never
  fakes success. `BillingRepository` is ready for Play Billing integration.
- **Settings:** language, permission status with deep links, notifications,
  reset onboarding, about.

All UI text is simple English. Language choice is persisted; localisation
strings will be added later.

## Architecture (clean, single module)

```
com.shivam.gamebooster
├── core/          theme (Rajdhani + dark gaming), custom vector icons,
│                  shared components, permission/focus utilities, AppContainer (manual DI)
├── domain/        model, repository interfaces, use cases
│                  (ReadyScore, GamingScore, Sensitivity, PingStats, StylishName — pure Kotlin)
├── data/          DataStore preferences, device info, installed games,
│                  TCP ping, session store, billing stub
└── presentation/  navigation graph + feature screens with ViewModels/StateFlow
                   (onboarding, home, games, boost, focus, overlay, tools,
                    stats, paywall, settings)
```

- Kotlin + Jetpack Compose (Material 3), minSdk 26, target/compile SDK 37.
- No Hilt/Room — manual DI via `AppContainer`, persistence via DataStore.
- Lottie animations in `res/raw/` (splash rocket, boosting pulse, boost
  success, target pop, empty state).
- Rajdhani via Google Fonts downloadable fonts.

## Permissions (all optional, explained in-app)

| Permission | Why |
|---|---|
| SYSTEM_ALERT_WINDOW | HUD + crosshair overlays |
| FOREGROUND_SERVICE (+ SPECIAL_USE) | Keep overlays alive during a match |
| POST_NOTIFICATIONS | Overlay stop control, reminders |
| ACCESS_NOTIFICATION_POLICY | Focus Mode Do Not Disturb |
| WRITE_SETTINGS | Brightness lock during boost |
| PACKAGE_USAGE_STATS | Play-time stats |
| REQUEST_IGNORE_BATTERY_OPTIMIZATIONS | Overlay reliability (user may decline) |
| INTERNET / ACCESS_NETWORK_STATE | Ping test |

Every feature degrades gracefully when a permission is denied or revoked,
with an explanation and a deep link to the right Settings page.

## Build

```bash
./gradlew assembleDebug        # debug APK
./gradlew lintDebug            # lint
./gradlew testDebugUnitTest    # unit tests (domain logic)
```

Requires JDK 17 and Android SDK 37. CI (`.github/workflows/android-ci.yml`)
runs build + lint + unit tests on push/PR and uploads the debug APK.

## V2 backlog

- Screen recorder / instant replay with 9:16 clip export
- Tournament points calculator
- Wallpaper / DP frame / thumbnail maker
- Play Billing wiring for Pro
- Full localisation for the 8 languages
