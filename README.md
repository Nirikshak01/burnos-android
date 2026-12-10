# BurnOS

**Everything in one place, generated as native UI.**

[![Build BurnOS APK](https://github.com/Nirikshak01/burnos-android/actions/workflows/build-apk.yml/badge.svg)](https://github.com/Nirikshak01/burnos-android/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/Nirikshak01/burnos-android?include_prereleases&label=release)](https://github.com/Nirikshak01/burnos-android/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-black.svg)](LICENSE)

BurnOS is a native Android Generative-UI mobile agent built with Kotlin and Jetpack Compose on top of the official OpenUI Compose SDK (`com.openui:openui-compose:1.3.0`) for the **Burn The Chat (OpenUI Buildathon) — Application Track**. Every prompt renders a live, interactive native mini-app—not chat bubbles.

---

## Download & Install (Android 8.0+ / API 26+, `arm64-v8a`)

Stable `v*` releases are signed release APKs built on GitHub Actions, verified with `apksigner`, R8-minified, and gated under `30 MB`.

- Download `BurnOS-release.apk` from [GitHub Releases](https://github.com/Nirikshak01/burnos-android/releases) for a stable signed install.
- Every `main` workflow run also uploads a `BurnOS-debug` APK plus unit-test and lint reports.
- If branch builds run without release signing secrets, they produce `BurnOS-branch-ephemeral` for CI pipeline validation only. Its signature changes each run, so uninstall any previous branch APK before installing another one.

1. Download the APK you want from [GitHub Actions artifacts](https://github.com/Nirikshak01/burnos-android/actions/workflows/build-apk.yml) or [GitHub Releases](https://github.com/Nirikshak01/burnos-android/releases).
2. Allow **Install unknown apps** when prompted and install the APK.
3. On first run, follow the 4-step onboarding (Welcome, `/models` API discovery or **Skip for now**, local Photo Picker profile, Done).
4. Grant Notification permission when starting a Focus Timer or Schedule reminder.

---

## What Works (`v0.4.0`)

- **End-to-End Streaming Generative UI:** Streams `POST {baseUrl}/chat/completions` (OpenUI Gateway `https://api.thesys.dev/v1` default, or any Custom OpenAI-compatible `/v1` endpoint) with immediate OkHttp cancellation (Stop button), non-streaming JSON fallback, encrypted API keys (`Android Keystore AES-256-GCM`), and clear error banners (401/403, 429 rate limit, offline/timeout).
- **Readable Glass Layout System:** Single readable column (`max 640.dp`), compact quiet prompt header pill (no chat bubbles), plain flowing narrative prose cleanly separated from full-width translucent glass cards (`RenderEffect` backdrop blur on Android 12+ with translucent fallback on API 26–30), spring press feedback, and shimmer skeleton loading cards.
- **Official OpenUI Compose Renderer (`com.openui:openui-compose:1.3.0`):** 19 `@OpenUIComponent`s (`Stack`, `Row`, `Card`, `Header`, `Text`, `Chip`, `Button`, `Checklist`, `NoteCard`, `Timer`, `PosterCarousel`, `DetailSheet`, `BudgetBar`, `WeatherChip`, `HotelCard`, `TabItem`, `Tabs`, `Steps`, `Quiz`), custom allow-listed actions (`@Save`, `@StartTimer`, `@Toggle`, `@ToAssistant`, HTTPS-only `@OpenUrl`), **Unburn** raw OpenUI Lang viewer, and build-time prompt generation (`@openuidev/lang-core`).
- **4-Step First-Run Onboarding:** Interactive pseudo-3D Compose Canvas background (layered orbs + touch drag + gravity/accelerometer sensor parallax), `GET {baseUrl}/models` detection with searchable model list, local Photo Picker profile avatar (`<= 512px` WebP in `filesDir`), and `"Set API key"` Home pill when skipped.
- **Restructured Sidebar & Settings:** Sidebar footer with avatar/initial + name tapping straight into Settings; centered editable profile circle, Dark/Light glass theme toggle, reusable API & Auth model detector, local storage stats + cache clearing, and honest `"Coming soon"` labels for unfinished items (Memory, Cloud export, Cron).
- **Local Room + WorkManager Workspace Pages:**
  - **To-do:** Add, toggle, edit, delete, filter, optional due dates, plus bottom AI prompt bar sharing the same Room `todos` table.
  - **Schedule:** 7-day agenda view, add/edit/delete events, WorkManager reminder notifications (`ScheduleReminderWorker`), plus bottom AI prompt bar.
  - **Projects:** Create/delete projects and link mini-app chats, to-dos, and notes together, plus bottom AI prompt bar.
  - **Notes (Ported from [Nirikshak01/Ekagra](https://github.com/Nirikshak01/Ekagra)):** Staggered 2-column grid with search, tag color pills, pin toggle, block editor (`PARAGRAPH`, `H1`–`H3`, `BULLET`, `NUMBERED`, `TODO`, `QUOTE`, `CODE`, `DIVIDER`), 100-step diff Undo/Redo (`NoteHistoryManager`), CommonMark/GFM import & Markdown copy (`NoteMarkdownCodec`), manual `+ Add`, and AI note drafting.
  - **Cron:** Honest `"Coming soon"` screen.

---

## Architecture

```mermaid
flowchart TB
    ONB[OnboardingScreen<br/>Pseudo-3D Canvas + /models + Avatar] --> HOME[WorkspaceScreen<br/>Glass Home, Sidebar, Pages]
    HOME --> VM[WorkspaceViewModel]
    VM -->|Live SSE + /models| SSE[OpenAiSseClient + SseParser]
    VM -->|Page AI JSON| AI[WorkspaceAiAssistant]
    VM -->|Prompts| PL[SystemPromptLoader<br/>openui-prompt-cloud/full.txt]
    VM -->|Render| R[OfficialOpenUiRenderer<br/>OpenUIView + AppLibrary]
    VM <-->|v2 Migrations| DB[(Room DB<br/>Sessions, Todos, Schedule, Projects, Notes)]
    VM -->|Reminders| WM[WorkManager<br/>ScheduleReminderWorker]
    VM -->|Countdown| TM[FocusTimerController<br/>DataStore + AlarmManager]
    VM -->|Keys & Avatar| SEC[SettingsRepository + KeyCrypto + AvatarStorage]
```

## How OpenUI Is Used

1. **Gradle Plugin & KSP (`com.openui` `1.3.0`):** Generates typed component/action handles (`StackComponent`, `SaveMiniAppAction`, etc.) registered in `AppLibrary.kt`.
2. **Build-Time Spec & Prompt Compilation:** CI runs `gradle openuiExportSpec` -> `app/src/main/assets/openui-spec.json`, then `scripts/generate-prompt.mjs` compiles `openui-prompt-cloud.txt` and `openui-prompt-full.txt` using `@openuidev/lang-core` and validates every showcase `.openui` file with `createParser` and `createStreamingParser`.
3. **Runtime Rendering:** `OfficialOpenUiRenderer` separates any optional model narrative preamble from OpenUI Lang via `SseParser.extractOpenUiAndNarrative`, streams chunks into `OpenUIView`, and persists user interactions (checklist ticks, note edits, OpenUI state) in Room.

---

## Build & Verification

- All builds, unit tests, Android lint, `@openuidev/lang-core` showcase validations, Roborazzi JVM screenshots, R8 minification, `apksigner` checks, and `< 30 MB` APK size gating run in `.github/workflows/build-apk.yml`.
- The workflow uploads the debug APK, unit-test reports, lint reports, JVM screenshots, and the release/branch-ephemeral APK artifacts.
- See [DECISIONS.md](DECISIONS.md) for major engineering decisions.
- See [DEMO_SCRIPT.md](DEMO_SCRIPT.md) for the 60–90s submission demo walkthrough.

## Honest Limits & Incomplete Scope

- **No Live Web Search / Real-Time APIs Yet:** Prompts asking for current-year rankings (e.g., *"top popular anime this year"*), live weather, or live hotel pricing rely on model knowledge or offline samples; BurnOS explicitly instructs models and showcase cards to label non-live data and estimates honestly.
- **Ekagra Notes Port Subset:** Ported the core grid, block editor, tag colors, Undo/Redo diff history, and Markdown codec to BurnOS Room without Ekagra's encrypted cover-image storage, rich inline spans, or tables (omitted to keep the port focused and lightweight).
- **Coming Soon Features:** **Cron** scheduled prompt automations, **Cross-session Memory**, and **Cloud Export/Backup** are honestly labelled `"Coming soon"` rather than stubbed with fake toggles.
- **Live Device Verification:** CI validates unit tests, `@openuidev/lang-core` parsing, Roborazzi JVM renders, and signed APK packaging; live end-to-end inference against a provider key depends on supplying your own key in-app.

---

## Credits & Licenses

- **OpenUI & OpenUI Compose SDK:** [thesysdev/openui](https://github.com/thesysdev/openui) (MIT)
- **Notes Block Domain & History Manager:** Ported & adapted from [Nirikshak01/Ekagra](https://github.com/Nirikshak01/Ekagra) (author's own project)
- **Typography:** Inter by Rasmus Andersson (SIL Open Font License 1.1)
- Licensed under the [MIT License](LICENSE).
