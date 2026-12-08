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
1. Open the [Releases page](https://github.com/Nirikshak01/burnos-android/releases) on your Android device and download `BurnOS-release.apk` from the latest release.
2. When prompted, allow **Install unknown apps** for your browser or file manager.
3. Tap the downloaded APK and confirm **Install**.
4. *(Note: Builds prior to persistent keystore configuration or local debug builds may use a different signature; uninstall any previous signature-mismatched build before installing.)*

---

## Features

### Working Now
- **Minimal Native Compose + OpenUI Shell:** `MainActivity` renders a static OpenUI Lang program (`Stack`, `Header`, `Text`) through a swappable `UiRenderer` interface backed by `OfficialOpenUiRenderer` (`OpenUIView` + `rememberOpenUIState`).
- **Component Library & Spec Export:** Defines `@OpenUIComponent` composables (`Stack`, `Header`, `AppText` via `@OpenUIName("Text")`) in `AppLibrary` and exports `app/src/main/assets/openui-spec.json` via Gradle task `openuiExportSpec`.
- **Hardened Release Pipeline:** GitHub Actions runs `openuiExportSpec`, unit tests (`SmokeTest`), R8 minification, resource shrinking, `arm64-v8a` ABI filtering, `apksigner` v2 verification, and a hard **30 MB** APK size gate (current skeleton release APK: **0.80 MB**).
- **Backup Exclusion:** Android cloud backup and device transfer rules exclude `sharedpref`, `datastore`, and `database` directories (`allowBackup="false"`).

### In Progress
- **P0 — Core Workspace & Mini-Apps:**
  - Distraction-free workspace with bottom prompt bar, left drawer, and Raw / "Unburn" code toggle
  - Build-time system prompt generation from `openui-spec.json` via `@openuidev/lang-core`
  - Offline Showcase (4 simulated-streaming OpenUI Lang mini-apps)
  - Live SSE streaming for OpenUI Gateway (`https://api.thesys.dev/v1`) and generic OpenAI-compatible providers with Android Keystore AES-GCM key encryption in DataStore
  - Notes & To-Do mini-app (Room DB persistence) and Focus Timer mini-app (`AlarmManager` + end-timestamp + notifications)
- **P1 — Live Tool Mini-Apps & Polish:**
  - Anime Discovery (`HorizontalPager` carousel via Jikan v4)
  - Travel & Itinerary Planner (Open-Meteo weather + Nominatim + budget bars)
  - Research Explainer (Jina Reader + Jsoup fallback + tabs & quiz)
  - Saved mini-apps & history auto-pruning (50 unsaved cap + WAL checkpoint), Light/Dark theme switch, system voice input
- **P2 — Extras:**
  - Provider presets (Google AI Studio, NVIDIA NIM, Groq, OpenRouter, OpenAI)
  - Real-time storage usage meter and 1-tap cache clear

---

## Screenshots

> _Placeholder: screenshots from real device testing will be added once the P0 workspace and Offline Showcase UI land._

| Workspace (Light Editorial) | Unburn / Raw OpenUI Lang | Offline Showcase |
| --- | --- | --- |
| _Coming in P0_ | _Coming in P0_ | _Coming in P0_ |

---

## How OpenUI Is Used

BurnOS integrates the official OpenUI Kotlin/Compose toolchain (`com.openui` `1.3.0`):
1. **Gradle Plugin & KSP (`com.openui` `1.3.0`):** Automatically wires `com.openui:openui-compose:1.3.0`, `com.openui:openui-lang:1.3.0`, and `com.openui:openui-ksp:1.3.0` (KSP `2.3.14`).
2. **Component Library (`AppLibrary.kt` & `BurnOsComponents.kt`):** `@OpenUIComponent` composables generate typed component handles (`StackComponent`, `HeaderComponent`, `AppTextComponent`) registered in a top-level `AppLibrary = OpenUILibrary(...)`.
3. **Spec Export (`openuiExportSpec`):** Extracts `app/src/main/assets/openui-spec.json` directly from `AppLibrary` on the JVM so the UI contract stays synchronized.
4. **Streaming Renderer (`OfficialOpenUiRenderer.kt`):** Implements the app's `UiRenderer` interface using `OpenUIView` and `rememberOpenUIState`, forwarding `OpenUIActionEvent`s as `UiAction`s.

---

## Architecture (Current Code)

```mermaid
flowchart LR
    A[MainActivity<br/>BurnOsPipelineShell] --> B[UiRenderer<br/>Interface]
    B --> C[OfficialOpenUiRenderer]
    C --> D[OpenUIView<br/>com.openui:openui-compose]
    D --> E[AppLibrary<br/>Stack, Header, Text]
    E -->|KSP compile-time| F[Generated *Component Handles]
    E -->|gradle openuiExportSpec| G[app/src/main/assets/<br/>openui-spec.json]
```

---

## Tech Stack & CI Build

- **Language & UI:** Kotlin `2.4.21`, Jetpack Compose (BOM `2026.11.01`), Material 3
- **Generative UI Runtime:** `com.openui:openui-compose:1.3.0`, `com.openui:openui-lang:1.3.0`, `com.openui:openui-ksp:1.3.0`
- **Build Toolchain:** Gradle `9.8.2`, AGP `9.5.3`, `compileSdk 37.1`, `minSdk 26`, `targetSdk 36`, Java 17 bytecode
- **CI/CD (`.github/workflows/build-apk.yml`):**
  - Runs on `ubuntu-latest` with JDK 17 and Gradle `9.8.2`
  - Executes `gradle openuiExportSpec testDebugUnitTest --no-daemon`
  - Builds `gradle assembleRelease --no-daemon`
  - Verifies signature with `apksigner verify --verbose`
  - Enforces a hard **30 MB** APK size cap and uploads `BurnOS-release.apk`

### Size Budget
- **Target:** `< 20 MB` release APK (hard CI failure above `30 MB`)
- **Current skeleton APK (`v0.1.0`):** `0.80 MB` (`843,868 bytes`)
- **Constraints:** `isMinifyEnabled = true`, `isShrinkResources = true`, `abiFilters += listOf("arm64-v8a")`, no `material-icons-extended`, no WebView, no bundled ML models or large font packs.

---

## Privacy & API Keys

- **No Keys Baked Into the APK:** BurnOS ships with zero embedded API keys. Users will enter their own BYOK provider keys on-device (encrypted via Android Keystore AES-GCM in DataStore once P0 provider settings are added).
- **Backup Exclusion:** `AndroidManifest.xml` disables cloud backup (`android:allowBackup="false"`) and excludes `sharedpref`, `datastore`, and `database` directories in `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`.
- **Signing Secrets:** Release signing uses GitHub Actions secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`). Tag builds (`v*`) fail if signing secrets are missing.

---

## Roadmap

- **v0.1.0 (Current):** Official OpenUI Compose SDK pipeline, `openuiExportSpec`, R8/resource shrinking, signed APK CI & release workflow.
- **v0.2.0 (P0):** Full `AppLibrary` component set, `@openuidev/lang-core` build-time system prompt, workspace UI + Raw toggle, Offline Showcase (4 mini-apps), OpenUI Gateway + generic OpenAI-compatible SSE streaming, Notes/To-Do (Room), Focus Timer (`AlarmManager` + notifications).
- **v0.3.0 (P1):** Anime Discovery (`Jikan v4`), Travel Planner (`Open-Meteo` + `Nominatim`), Research Explainer (`Jina Reader` + `Jsoup`), saved mini-apps & history pruning, Light/Dark theme switch, voice input.
- **v0.4.0 (P2):** Provider presets (Google AI Studio, NVIDIA NIM, Groq, OpenRouter, OpenAI), storage usage meter & cache clearer.

---

## Credits

- **OpenUI & OpenUI Compose SDK:** [thesysdev/openui](https://github.com/thesysdev/openui) (MIT)
- **AI Coding Assistants:** Built with assistance from AI coding agents during architecture, Gradle/CI debugging, and implementation.

---

## License

This project is licensed under the [MIT License](LICENSE).
