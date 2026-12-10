# BurnOS — Phase 1 Audit

**Date:** 2026-12-10
**Project:** `/home/jasmin/openui-hackathon/openui-android-kotlin`
**Branch / Remote:** `main` / `https://github.com/Nirikshak01/burnos-android.git`
**HEAD:** `11312d4` (`v0.4.0`)
**Audit method:** Read-only source/config/manifests/screens/tests/CI and GitHub Actions status. No local builds, emulator, APK builds, or Gradle runs were started.

---

## 1. Executive summary

BurnOS is not a skeleton. It is a fairly mature native Android Generative-UI agent built with Kotlin + Jetpack Compose, official OpenUI Compose SDK `1.3.0`, Room, DataStore, WorkManager, OkHttp SSE streaming, and Roborazzi JVM screenshots.

The last GitHub Actions run on `main` and the `v0.4.0` tag is **successful** where it produces screenshots and a signed release APK. The app already has a strong, potentially submission-safe foundation: onboarding, live/custom OpenAI-compatible streaming, offline demos, session history, to-do/schedule/projects/notes, settings, encrypted API keys, and README/demo script.

However, it is **not yet fully production-polished** against the stated hackathon constraints. The main blockers are:
1. placeholder/“coming soon” surfaces in Cron/Settings;
2. no real SplashScreen API/theme asset and dark theme is not the default despite the brief;
3. launcher icon is minimal/white-only and lacks a proper monochrome/adaptive identity;
4. CI does not run lint or upload a debug APK/test report, and non-tag signed releases are ephemeral;
5. several production UI details need tightening: touch targets, live-stream re-render cost, more empty/loading consistency, reusable component extraction, and error/retry polish.

**Overall project health:** **7 / 10** for hackathon submission potential.
**Audit confidence:** **8.5 / 10** from source and CI inspection; device visual polish still needs generated screenshot review after implementation.

---

## 2. What exists today

### 2.1 Core app / architecture

- Clean-ish layered architecture: Compose UI → `WorkspaceViewModel` (`StateFlow` / UDF) → repositories → Room / DataStore / OkHttp / WorkManager / AlarmManager.
- Application container in `BurnOsApp` wires `SessionRepository`, `TodoRepository`, `ScheduleRepository`, `ProjectRepository`, `NoteRepository`, `SettingsRepository`, `OpenAiSseClient`, `WorkspaceAiAssistant`, `SystemPromptLoader`, `ShowcaseRepository`, `AvatarStorage`, `StorageManager`, `FocusTimerController`, and the renderer.
- OpenAI-compatible streaming client uses OkHttp, callbackFlow, timeouts, JSON fallback, and immediate cancellation from a Stop button.
- API keys are encrypted with Android Keystore AES-256-GCM. Keys are not hardcoded and not logged.
- Room migrations exist from v1 to v2; unsaved sessions are pruned.

### 2.2 Feature surface inventory

| Area | Current status | Notes |
|---|---|---|
| Onboarding | Complete | 4-step flow: welcome, provider/API, profile, done. |
| Home / Generative UI | Complete/strong | Live prompt → OpenUI Lang stream, narrative/program split, raw Unburn view, save, retry, offline showcase demos. |
| Sidebar/history | Complete | Grouped history, active session highlight, rename/delete dialog. |
| To-do | Complete | Add, toggle, edit, delete, filter, due dates, manual + AI bar. |
| Schedule | Complete | 7-day agenda, add/edit/delete, WorkManager reminders. |
| Projects | Complete | Create/delete, link/unlink chats, todos, notes, AI project creation. |
| Notes | Complete/strong | Staggered grid, search/tags/pins, block editor, undo/redo, Markdown import/copy, AI drafts. |
| Settings | Mostly complete | Profile, theme, API & Auth, storage, About; has placeholder rows. |
| Cron | Placeholder | Screen exists but says “Coming soon”. |
| README / demo script | Complete | Feature, architecture, OpenUI, build, limits, credits. |

### 2.3 CI / build current state

`github.com/Nirikshak01/burnos-android` workflow `Build BurnOS APK` currently:
- runs on `main` pushes, `v*` tags, and manual dispatch;
- uses JDK 21, Android SDK `android-37.1`, build tools `37.0.0`, Gradle 9.8.2, Node 22;
- runs `openuiExportSpec`, installs `@openuidev/lang-core`, generates cloud/full prompts, validates all showcase OpenUI files;
- runs `recordRoborazziDebug` and uploads screenshots;
- generates/uses release signing, builds minified release APK, verifies signature, enforces `< 30 MB`;
- uploads `BurnOS-release.apk`;
- attaches the APK to a pre-release on `v*` tags.

Latest visible runs: **success** for `main` and `v0.4.0`.

---

## 3. What is broken, half-done, or missing

### 3.1 High priority — violates “no placeholder / complete features”

- **Cron screen is a placeholder.** `CronComingSoonScreen` explicitly says “Scheduled Prompts … coming soon”.
- **Settings contains two “Coming soon” rows:** cross-session Memory and Export & cloud backup.
- README calls these honest, but the user’s constraints require replacing them with something real, removing the fake affordance, or converting them into a truthful “not available” state without ceremony. A hackathon submission should not have a dead/automation screen.

### 3.2 High priority — release polish / first-run identity

- **Dark theme is not the default.** `AppSettings.darkMode` defaults to `false`, while the brief asks for dark by default.
- **The Android theme resource is a light Material background.** `values/themes.xml` uses `android:Theme.Material.Light.NoActionBar` and a light `windowBackground`; there is no dark theme resource or dark splash background.
- **No Androidx SplashScreen API usage.** App launch uses the legacy platform theme, so the first frame may not match the polished Compose UI.
- **Launcher icon is not production-grade.** It is adaptive but uses a white background and a foreground vector that already draws its own white square; no monochrome layer, no adaptive icon color for light/dark, no proper visual hierarchy or brand lockup.
- **No separate light/dark icon resource variants.** `android:roundIcon` currently points to the same `@mipmap/ic_launcher`; there is no round icon mipmap directory.

### 3.3 High priority — backend/UI hardening risks

- **Streaming refresh cost is potentially high.** Each SSE delta triggers a new `WorkspaceUiState` and a new `openUiSource` string; the whole home content recomposes, then `OfficialOpenUiRenderer` re-parses the entire accumulated source. A provider that sends many small chunks can become janky on weak devices.
- **`SystemPromptLoader` silently falls back to a minimal prompt** if `openui-prompt-cloud.txt` / `openui-prompt-full.txt` is absent. CI generates them, but the runtime failure is not surfaced to the user.
- **No full multi-turn history for generative UI.** Refinement sends the previous OpenUI Lang program as an assistant message plus the refine prompt. It does not replay the full user/assistant conversation persistently. This is enough for demo but weaker than a production agent workflow.
- **`SseParser.extractOpenUiAndNarrative` uses a loose identifier regex** that can misclassify prose containing `word = text` before the actual `root =` line. The app should prefer a stricter OpenUI statement start and better fenced-code detection.
- **AI JSON assistant has broad manual parsing.** It extracts the first `{` and last `}` from the response. It works for typical output but has no strict response schema/shape guard for malformed arrays, overly long content, or unexpected types beyond the current null/blank checks.

### 3.4 Medium priority — UI consistency and accessibility

- Some interactive targets are currently under 48dp, such as the main 40dp send/stop button and several 34–44dp secondary buttons/chips. Material production polish should use 48dp minimum touch targets.
- The custom icon set is consistent and clean, but no accessibility audit exists for icon-only controls across every screen.
- Settings uses hardcoded text labels in some rows and does not use a shared Material-mediated component surface for all controls.
- No UI test asserts the required loading/empty/error states as assertions; screenshot tests capture mostly light themes plus a few dark cases.
- Landscape/large-phone layout is constrained by `widthIn(max = 640.dp)`, which is good for readability, but page layouts should be checked for bottom-bar overlap and editor ergonomics after visual verification.

### 3.5 Medium priority — CI definition of done

- CI does not run Android lint. A `lintDebug` task is absent.
- CI does not upload a debug APK artifact. The brief explicitly asks for debug (and signed release where possible).
- CI does not upload JVM test reports or explicitly gate on `testDebugUnitTest` output; screenshots run but the report artifact and result summary can be clearer.
- Non-tag builds produce an ephemeral-signed release APK when keystore secrets are missing. This is practical, but README should state it loudly and not call ephemeral builds the same as stable release installs.

### 3.6 Low / informational

- Roborazzi screenshots include light/dark home/sidebar/mini-app/settings/onboarding/todo/notes, but not Schedule/Projects/Cron dark snapshots, Settings error state, or large-screen/landscape snapshots.
- `repositoriesMode = FAIL_ON_PROJECT_REPOS` is correct, but no lock policy exists for generated OpenUI prompt assets. `.gitignore` intentionally excludes generated assets; this should be documented so contributors understand that the APK build depends on CI time prompt generation.
- `WorkspaceViewModel` is one large class (~895 lines). It is functional but will benefit from extracting prompt-session, mini-app-state, and page-AI concerns before release.

---

## 4. Definition of Done gap matrix

| Requirement | Current state | Gap |
|---|---:|---|
| Existing features complete | Mostly complete | Cron/placeholder surfaces remain |
| No dead buttons / placeholders | Mostly true | Cron, Memory, Cloud Export placeholder rows |
| Every screen has loading/empty/error | Mostly true | Home has shimmer/error/empty; some screens need explicit loading state, Cron must be replaced |
| Clean Material 3 theme, dark default | Mostly | Dark default is false; theme resource is light; tokens are good but need one restrained accent and splash |
| Proper launcher icon + splash | Partial | No SplashScreen API; launcher icon lacks monochrome/dark/round identity |
| Reusable design system | Mostly | Glass surfaces are strong; extract common rows/buttons/states and enforce accessibility |
| Network layer complete | Strong | Add clearer prompt-generation failure state, streaming/backoff/retry strategy, and stronger OpenUI split |
| Local persistence and secrets | Strong | Room + DataStore + Keystore are healthy |
| CI green | Yes | Latest CI is green |
| APK artifact | Yes | Release only; add debug APK and lint |
| Unit tests | Partial | Good pure tests/Robolectric screenshots; add ViewModel/AI parsing/repository tests |
| README/AUDIT/PLAN/DECISIONS | Partial | README good; AUDIT/PLAN/DECISIONS missing before this audit |
| All committed/pushed | Yes | Working tree currently clean |

---

## 5. Recommended next phase priorities

1. Replace or remove placeholders and implement the smallest complete replacement for Cron or remove the menu item cleanly.
2. Make dark theme default, add SparkScreen-compatible theme and dark window background, fix launcher icon.
3. Production UI cleanup: 48dp targets, shared loading/error empty components, accessible labels, refined prompt send states, reduced streaming re-render cost.
4. Harden OpenUI parser/split and generated prompt failure handling.
5. Improve CI: lint, debug APK, release APK, test reports, clearer signing docs.
6. Add meaningful unit tests for ViewModel-driven state and AI JSON parsing, then re-run CI until green.
7. Final README/DECISIONS + screenshots verification.

---

## 6. Known risks for implementation

- **CI dependency generation:** `openui-prompt-*.txt` and `openui-spec.json` are intentionally gitignored. Any UI/component change must be re-exported and CI regenerated before visual testing.
- **Signed APK stability:** without repository secrets, non-tag release APKs use an ephemeral key. Do not claim those APKs are patch-upgrade-safe.
- **Large composables:** `WorkspaceScreen.kt`, `WorkspaceViewModel.kt`, `BurnOsComponents.kt`, `WorkspacePages.kt`, and `NotesWorkspaceScreen.kt` are large. Changes should stay isolated and small to avoid regressions.
- **No local build verification allowed:** every change must be verified through careful read + GitHub Actions until CI is green.