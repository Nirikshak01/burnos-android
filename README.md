# BurnOS

**Every prompt builds a live native mini-app.**

[![Build BurnOS APK](https://github.com/Nirikshak01/burnos-android/actions/workflows/build-apk.yml/badge.svg)](https://github.com/Nirikshak01/burnos-android/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/Nirikshak01/burnos-android?include_prereleases&label=release)](https://github.com/Nirikshak01/burnos-android/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-black.svg)](LICENSE)

BurnOS is a native Android Generative-UI mobile agent built with Kotlin and Jetpack Compose on top of the official OpenUI Compose SDK (`com.openui:openui-compose:1.3.0`) for the **Burn The Chat (OpenUI Buildathon) — Application Track**.

---

## Download APK

Signed release APKs (`arm64-v8a`) are built remotely via GitHub Actions and published on the [GitHub Releases](https://github.com/Nirikshak01/burnos-android/releases) page (and attached as workflow artifacts on every `main` build).

### Install Steps (Android 8.0+ / API 26+, `arm64-v8a`)
1. Open the [Releases page](https://github.com/Nirikshak01/burnos-android/releases) on your Android device and download `BurnOS-release.apk` from the latest release (`v0.2.1`).
2. When prompted, allow **Install unknown apps** for your browser or file manager.
3. Tap the downloaded APK and confirm **Install**.
4. Grant Notification permission when starting a Focus Timer so completion alerts appear while backgrounded.

---

## Features

### Working Now (`v0.2.1` — Minimal Redesign Part A)
- **Minimal Neutral Design System & Typography:** Light mode (`#FCFCFC` background, `#FFFFFF` cards, `#111111` primary ink & action color, `#6B6B6B` secondary text, `1.dp` `#E8E8E8` borders, soft shadows) and matching neutral Dark mode (`#0E0E10` background, `#17171A` cards, `#2A2A30` borders), bundled with Inter (`Regular` & `Medium`) and thin outline vector icons.
- **Minimal Home Workspace:** Top bar with sidebar toggle, model selector pill dropdown, and new chat button; centered `"Good to see you"` / `"What's on your mind today?"` greeting; horizontal scrolling suggestion chips; and elevated pill prompt bar with system voice mic (`RecognizerIntent`) and round send/stop button. Prompts for an API key only when submitting a live prompt without one.
- **Redesigned Sidebar & Full-Screen Settings:** Top navigation rows (`New chat`, `Projects`, `Cron`, `Notes`, `To-do`, `Schedule` — with Part B preview screens for the 5 workspace views), middle history grouped by `Today` / `Yesterday` / `Earlier` with long-press Rename & Delete, fixed bottom local profile footer, and full-screen Settings with predictive back support.
- **Official OpenUI Compose Renderer (`com.openui:openui-compose:1.3.0`):** `UiRenderer` interface backed by `OfficialOpenUiRenderer` (`OpenUIView`, `rememberOpenUIState`, `openUIActions`, and `openuiExportSpec`) with 19 registered `@OpenUIComponent`s (`Stack`, `Row`, `Card`, `Header`, `Text`, `Chip`, `Button`, `Checklist`, `NoteCard`, `Timer`, `PosterCarousel`, `DetailSheet`, `BudgetBar`, `WeatherChip`, `HotelCard`, `TabItem`, `Tabs`, `Steps`, `Quiz`) and allow-listed actions (`@Save`, `@StartTimer`, `@Toggle`, `@ToAssistant`, HTTPS-only `@OpenUrl` with host confirmation).
- **Build-Time System Prompt Generation & Validation:** CI exports `openui-spec.json` directly from `AppLibrary.kt`, runs `@openuidev/lang-core` via `scripts/generate-prompt.mjs` to generate `openui-prompt-cloud.txt` (Gateway `cloud: true`) and `openui-prompt-full.txt` (generic OpenAI-compatible), and validates all 4 showcase programs with `createParser` and `createStreamingParser`.
- **Offline Showcase (4 Mini-Apps, Zero API Key Required):** Travel Planner (*Weekend in Goa* with stacked dot-free `BudgetBar`s and `"Offline demo"` header), Anime Discovery (*HorizontalPager* carousel), OS Exam Study + Focus Timer, and Research Paper Explainer (*Attention Is All You Need* with tabs + interactive quiz) streamed through the live OpenUI renderer without creating duplicate history entries.
- **Unburn / Raw Toggle:** Animated toggle switching between rendered native UI and live monospace OpenUI Lang source with 1-tap copy.
- **OpenUI Gateway + Generic OpenAI-Compatible SSE Streaming:** Default `https://api.thesys.dev/v1` (editable model ID + `/models` refresh) and custom OpenAI-compatible `/v1` endpoints, supporting follow-up refinement prompts and Gateway error handling.
- **Encrypted Key Storage & Backup Exclusion:** API keys are encrypted on-device with Android Keystore AES-256-GCM (`KeyCrypto`) and stored in DataStore (`allowBackup="false"`, excluded from cloud backup & device transfer).
- **Persistent Notes & Checklists (Room DB):** Editable checklists (tick, edit, add, delete) and inline-editable `NoteCard`s persist across app kills, alongside Room auto-pruning (retaining all saved apps + latest 50 unsaved sessions + `PRAGMA wal_checkpoint(TRUNCATE)`).
- **Real Focus Timer (`AlarmManager` + Notifications):** Persists `endTimestampMs` in DataStore, schedules `AlarmManager` notifications (`TimerAlarmReceiver`) with graceful fallback if `SCHEDULE_EXACT_ALARM` or `POST_NOTIFICATIONS` is denied.
- **JVM Screenshot & Unit Tests:** Robolectric `4.18.1` + Roborazzi `1.79.0` renders Home (Light/Dark), Sidebar, Travel Mini-App, and full-screen Settings on JVM in CI alongside parser, budget, history-grouping, and pruning tests.

### In Progress (Part B & P1/P2)
- **Part B — Local Room Workspace Pages:** Functional Room-backed `Projects` (grouped saved mini-apps), `Notes`, `To-do`, `Schedule` (date timeline), and `Cron` (recurring WorkManager reminders/prompts).
- **P1 — Live External Tool Integrations:** Live Jikan v4 + Coil 3 inside Anime Discovery, Open-Meteo + Nominatim for Travel Planner, Jina Reader + Jsoup for Research Explainer.
- **P2 — Provider Presets:** One-tap presets for Google AI Studio, NVIDIA NIM, Groq, OpenRouter, and OpenAI.

---

## Screenshots

> _Placeholder: real device screenshots will be added after on-device verification of `v0.2.1`. CI also renders and uploads JVM Roborazzi screenshots (`home_light.png`, `home_dark.png`, `sidebar_light.png`, `travel_miniapp_light.png`, `settings_light.png`) on every build._

| Home (Light) | Sidebar & Grouped History | Travel Mini-App |
| --- | --- | --- |
| _Pending device capture_ | _Pending device capture_ | _Pending device capture_ |

---

## How OpenUI Is Used

1. **Gradle Plugin & KSP (`com.openui` `1.3.0`):** Wires `openui-compose:1.3.0`, `openui-lang:1.3.0`, and `openui-ksp:2.3.14` (`openui-ksp:1.3.0`).
2. **Single-Contract Component Library (`AppLibrary.kt` & `BurnOsComponents.kt`):** `@OpenUIComponent`, `@OpenUIModel`, and `@OpenUIAction` declarations generate typed handles registered in `AppLibrary`.
3. **Build-Time Spec & Prompt Generation:** `gradle openuiExportSpec` exports `app/src/main/assets/openui-spec.json`; `scripts/generate-prompt.mjs` compiles `openui-prompt-cloud.txt` and `openui-prompt-full.txt` via `@openuidev/lang-core` and validates all showcase `.openui` assets against the exported schema.
4. **Streaming Renderer (`OfficialOpenUiRenderer.kt`):** Implements `UiRenderer` using `OpenUIView`, `rememberOpenUIState`, `openUIActions`, and `CompositionLocal` bridges for Room notes/checklists and `FocusTimerController`.

---

## Architecture (Current Code)

```mermaid
flowchart TB
    UI[WorkspaceScreen<br/>Minimal Home, Sidebar, Full-Screen Settings] --> VM[WorkspaceViewModel]
    VM -->|Live SSE| SSE[OpenAiSseClient + SseParser<br/>5 MB OkHttp Cache]
    VM -->|Prompts| PL[SystemPromptLoader<br/>openui-prompt-cloud/full.txt]
    VM -->|Simulated Stream| SC[ShowcaseRepository<br/>4 .openui Assets]
    VM -->|Render| R[UiRenderer / OfficialOpenUiRenderer<br/>OpenUIView + AppLibrary]
    R <-->|Ticks & Edits| DB[(Room DB<br/>50-Unsaved Cap + WAL Checkpoint)]
    R <-->|Countdown| TM[FocusTimerController<br/>DataStore endTimestampMs + AlarmManager]
    VM -->|Keys & Prefs| SEC[SettingsRepository<br/>Keystore AES-GCM + DataStore]
```

---

## Tech Stack & CI Build

- **Language & UI:** Kotlin `2.4.21`, Jetpack Compose (BOM `2026.11.01`), Material 3, Inter (`Regular` & `Medium` subset)
- **Generative UI Runtime:** `com.openui:openui-compose:1.3.0`, `com.openui:openui-lang:1.3.0`, `com.openui:openui-ksp:1.3.0`
- **Persistence & Networking:** Room `2.7.2`, DataStore `1.1.1`, OkHttp `4.12.0`, `kotlinx-serialization-json:1.7.3`
- **Build & Test Toolchain:** Gradle `9.8.2`, AGP `9.5.3`, `compileSdk 37.1`, `minSdk 26`, `targetSdk 36`, JDK 21 (Java 17 bytecode), Robolectric `4.18.1` + Roborazzi `1.79.0`
- **CI/CD (`.github/workflows/build-apk.yml`):**
  - Runs `gradle openuiExportSpec`, generates prompts + validates all 4 showcase programs via `@openuidev/lang-core`
  - Runs `gradle recordRoborazziDebug` (JVM unit tests + screenshot renders uploaded as `burnos-screenshots`)
  - Builds minified `assembleRelease`, verifies signature with `apksigner`, enforces `< 30 MB` APK cap, and publishes `BurnOS-release.apk`

### Size Budget
- **Target:** `< 20 MB` release APK (hard CI failure above `30 MB`)
- **Current Part A release APK (`v0.2.1`):** `2.23 MB` (`2,335,569 bytes`)
- **Constraints:** `isMinifyEnabled = true`, `isShrinkResources = true`, `arm64-v8a` only, zero `material-icons-extended`, zero WebView, zero bundled ML models, OkHttp cache capped at `5 MB`.

---

## Privacy & API Keys

- **Zero Embedded Keys:** No API keys are compiled into the APK or repository.
- **On-Device Encryption:** User-entered keys are encrypted with an Android Keystore AES-256-GCM key (`KeyCrypto`) before writing to DataStore.
- **No Release HTTP Logging:** OkHttp runs without body or header logging interceptors.
- **Backup Exclusion:** `AndroidManifest.xml` sets `android:allowBackup="false"` and excludes `sharedpref`, `datastore`, and `database` in `backup_rules.xml` / `data_extraction_rules.xml`.

---

## Credits

- **OpenUI & OpenUI Compose SDK:** [thesysdev/openui](https://github.com/thesysdev/openui) (MIT)
- **Typography:** Inter by Rasmus Andersson (SIL Open Font License)
- **AI Coding Assistants:** Built with assistance from AI coding agents during architecture, UI redesign, Gradle/CI troubleshooting, and Kotlin implementation.

---

## License

This project is licensed under the [MIT License](LICENSE).
