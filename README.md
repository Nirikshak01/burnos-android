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
1. Open the [Releases page](https://github.com/Nirikshak01/burnos-android/releases) on your Android device and download `BurnOS-release.apk` from the latest release (`v0.2.0`).
2. When prompted, allow **Install unknown apps** for your browser or file manager.
3. Tap the downloaded APK and confirm **Install**.
4. Grant Notification permission when starting a Focus Timer so completion alerts appear while backgrounded.

---

## Features

### Working Now (`v0.2.0` — P0 Complete)
- **Distraction-Free Workspace & Navigation Drawer:** Clean editorial home screen (`#FAF6EE` Light default / `#0E0E10` Dark Matte switch) with a single bottom prompt bar, Stop & Retry controls, error/offline/bad-key/rate-limit banners, and a left `ModalNavigationDrawer` for Saved Mini-Apps, Recent History, Offline Showcase, and Settings.
- **Official OpenUI Compose Renderer (`com.openui:openui-compose:1.3.0`):** `UiRenderer` interface backed by `OfficialOpenUiRenderer` (`OpenUIView`, `rememberOpenUIState`, `openUIActions`, and `openuiExportSpec`) with 19 registered `@OpenUIComponent`s (`Stack`, `Row`, `Card`, `Header`, `Text`, `Chip`, `Button`, `Checklist`, `NoteCard`, `Timer`, `PosterCarousel`, `DetailSheet`, `BudgetBar`, `WeatherChip`, `HotelCard`, `TabItem`, `Tabs`, `Steps`, `Quiz`) and allow-listed actions (`@Save`, `@StartTimer`, `@Toggle`, `@ToAssistant`, HTTPS-only `@OpenUrl` with host confirmation).
- **Build-Time System Prompt Generation & Validation:** CI exports `openui-spec.json` directly from `AppLibrary.kt`, runs `@openuidev/lang-core` via `scripts/generate-prompt.mjs` to generate `openui-prompt-cloud.txt` (Gateway `cloud: true`) and `openui-prompt-full.txt` (generic OpenAI-compatible), and validates all 4 showcase programs with both `createParser` and `createStreamingParser`.
- **Offline Showcase (4 Mini-Apps, Zero API Key Required):** Travel Planner (*Weekend in Goa*), Anime Discovery (*HorizontalPager* carousel), OS Exam Study + Focus Timer, and Research Paper Explainer (*Attention Is All You Need* with tabs + interactive quiz) streamed through the live OpenUI renderer.
- **Unburn / Raw Toggle:** Animated pill toggle switching between rendered native UI and live monospace OpenUI Lang source with 1-tap copy.
- **OpenUI Gateway + Generic OpenAI-Compatible SSE Streaming:** Default `https://api.thesys.dev/v1` (editable model ID + `/models` refresh) and custom OpenAI-compatible `/v1` endpoints, supporting follow-up refinement prompts and Gateway error handling.
- **Encrypted Key Storage & Backup Exclusion:** API keys are encrypted on-device with Android Keystore AES-256-GCM (`KeyCrypto`) and stored in DataStore (`allowBackup="false"`, excluded from cloud backup & device transfer).
- **Persistent Notes & Checklists (Room DB):** Editable checklists (tick, edit, add, delete) and inline-editable `NoteCard`s persist across app kills, alongside Room auto-pruning (retaining all saved apps + latest 50 unsaved sessions + `PRAGMA wal_checkpoint(TRUNCATE)`).
- **Real Focus Timer (`AlarmManager` + Notifications):** Persists `endTimestampMs` in DataStore, schedules `AlarmManager` notifications (`TimerAlarmReceiver`) with graceful fallback if `SCHEDULE_EXACT_ALARM` or `POST_NOTIFICATIONS` is denied.
- **Storage Meter & 1-Tap Cache Clear:** Displays HTTP cache, Room DB, and DataStore usage in Settings and clears cache/unsaved history without deleting saved mini-apps or API keys.

### In Progress (P1 & P2)
- **P1 — Live External Tool Integrations & Polish:**
  - Live Jikan v4 API integration + Coil 3 (15 MB disk cache cap) inside Anime Discovery
  - Live Open-Meteo weather & OpenStreetMap Nominatim lookup for Travel Planner
  - Live Jina Reader + Jsoup article/arXiv scraper for Research Explainer
  - System voice input (speech-recognizer intent)
- **P2 — Extras:**
  - One-tap provider presets (Google AI Studio, NVIDIA NIM, Groq, OpenRouter, OpenAI)
  - Extra motion polish & JVM screenshot tests

---

## Screenshots

> _Placeholder: device screenshots will be added after on-device manual verification of `v0.2.0`._

| Workspace & Showcase | Unburn / Raw OpenUI Lang | Focus Timer & Notes |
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
    UI[WorkspaceScreen<br/>Prompt Bar, Drawer, Unburn Toggle, Settings] --> VM[WorkspaceViewModel]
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

- **Language & UI:** Kotlin `2.4.21`, Jetpack Compose (BOM `2026.11.01`), Material 3
- **Generative UI Runtime:** `com.openui:openui-compose:1.3.0`, `com.openui:openui-lang:1.3.0`, `com.openui:openui-ksp:1.3.0`
- **Persistence & Networking:** Room `2.7.2`, DataStore `1.1.1`, OkHttp `4.12.0`, `kotlinx-serialization-json:1.7.3`
- **Build Toolchain:** Gradle `9.8.2`, AGP `9.5.3`, `compileSdk 37.1`, `minSdk 26`, `targetSdk 36`, Java 17 bytecode
- **CI/CD (`.github/workflows/build-apk.yml`):**
  - Runs `gradle openuiExportSpec`, generates prompts + validates all 4 showcase programs via `@openuidev/lang-core`
  - Runs JVM unit tests (`SseParserTest`, `SessionPrunerTest`, `UserStateCodecTest`, `BudgetMathTest`, `SmokeTest`)
  - Builds minified `assembleRelease`, verifies signature with `apksigner`, enforces `< 30 MB` APK cap, and publishes `BurnOS-release.apk`

### Size Budget
- **Target:** `< 20 MB` release APK (hard CI failure above `30 MB`)
- **Current P0 release APK (`v0.2.0`):** `1.88 MB` (`1,968,616 bytes`)
- **Constraints:** `isMinifyEnabled = true`, `isShrinkResources = true`, `arm64-v8a` only, zero `material-icons-extended`, zero WebView, zero bundled ML models or font packs, OkHttp cache capped at `5 MB`.

---

## Privacy & API Keys

- **Zero Embedded Keys:** No API keys are compiled into the APK or repository.
- **On-Device Encryption:** User-entered keys are encrypted with an Android Keystore AES-256-GCM key (`KeyCrypto`) before writing to DataStore.
- **No Release HTTP Logging:** OkHttp runs without body or header logging interceptors.
- **Backup Exclusion:** `AndroidManifest.xml` sets `android:allowBackup="false"` and excludes `sharedpref`, `datastore`, and `database` in `backup_rules.xml` / `data_extraction_rules.xml`.

---

## Credits

- **OpenUI & OpenUI Compose SDK:** [thesysdev/openui](https://github.com/thesysdev/openui) (MIT)
- **AI Coding Assistants:** Built with assistance from AI coding agents during architecture, Gradle/CI troubleshooting, and Kotlin implementation.

---

## License

This project is licensed under the [MIT License](LICENSE).
