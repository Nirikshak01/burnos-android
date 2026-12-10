# BurnOS Production Completion Plan

> **Execution mode:** native/inline, one task at a time, small commit after each task, no local heavy builds, no emulator. Verification = careful source review + GitHub Actions green run.
> **Related audit:** [AUDIT.md](AUDIT.md)

## Goal

Take BurnOS from `v0.4.0` to a production-quality, submission-ready Android Generative-UI app: complete core features, no placeholder screens, modern Material 3 dark-first UI, proper splash/icon identity, hardened OpenAI-compatible/OpenUI pipeline, improved CI, and professional README/release docs.

## Global constraints

- Do not run local Gradle release builds, APK builds, emulators, or Android Studio.
- Commit small, meaningful changes with Conventional Commit messages and push to `origin/main`.
- Never add placeholder UI, fake toggles, lorem text, or dead buttons.
- Use only dependencies already declared or verified real/current versions.
- Keep API keys encrypted and only on-device. No secrets in source, logs, assets, or diffs.
- Preserve Room user data with explicit migration steps when schema changes.
- Every change must leave `main` compilable by inspection and CI green before moving to the next task.
- If CI fails, fix root cause before continuing.

## Review focus

- Missing prompt asset: app must show a clear actionable error, not silently stream a weak fallback prompt.
- Malformed model output: narrative prose plus `word = value` lines must never be parsed as a broken OpenUI program.
- Refinement context: a live mini-app refine request must keep the original prompt and previous OpenUI Lang available to the provider.
- Automation replacement: every automation control must persist, enable/disable, and cancel reminders reliably after process death.
- UI accessibility: icon-only controls must have content descriptions and at least 48dp touch targets.

---

## Phase 1 — Build/CI health

- [x] **Task 1: Make CI explicitly test, lint, and publish debug APK.**
  **Files:** `.github/workflows/build-apk.yml`
  **Verification:**
  - CI runs: `gradle testDebugUnitTest lintDebug recordRoborazziDebug assembleDebug --no-daemon`.
  - Uploads unit-test HTML/XML reports and `app/build/outputs/apk/debug/*.apk`.
  - Keeps release APK build, signature verification, screenshots, and 30MB gate unchanged.
  - Failure in tests/lint blocks release build.

- [x] **Task 2: Clarify release signing behavior in CI.**
  **Files:** `.github/workflows/build-apk.yml`, `README.md`, `DECISIONS.md`
  **Verification:**
  - Branch builds without secrets still produce a clearly marked ephemeral debug/install artifact.
  - Tag builds still require real signing secrets.
  - README states branch APKs may use ephemeral signatures and tags are the stable release path.

## Phase 2 — Backend/data hardening

- [x] **Task 3: Harden OpenAI-compatible request construction.**
  **Files:** `app/src/main/java/com/burnos/app/data/llm/OpenAiSseClient.kt`, `app/src/test/java/com/burnos/app/SseParserTest.kt` or new `OpenAiClientMessagesTest.kt`
  **Deliverable:** extract a pure request-message builder that includes system, original prompt, previous OpenUI Lang, and refine prompt. Validate base URL shape and reject/display insecure/invalid URLs before streaming. Preserve current default Gateway behavior.
  **Verification:** unit test covers message order, blank/duplicate assistant-program handling, HTTPS-only behavior, and cancellation-safe streams.

- [x] **Task 4: Harden OpenUI narrative/program splitting.**
  **Files:** `app/src/main/java/com/burnos/app/data/llm/SseParser.kt`, tests
  **Deliverable:** only treat strong statement starts as OpenUI Lang; plain prose containing `foo = bar` before `root =` stays narrative. Handle fenced/unfenced programs, markdown fences, and blank streams deterministically.
  **Verification:** tests cover prose preamble with `score = 9`, fenced root program, missing root, and malformed output.

- [ ] **Task 5: Surface generated prompt asset availability.**
  **Files:** `SystemPromptLoader.kt`, `WorkspaceViewModel.kt`, tests
  **Deliverable:** if `openui-prompt-cloud.txt` or `openui-prompt-full.txt` is missing/blank, live prompts fail with a clear user-facing message and do not silently use the tiny fallback prompt. Preserve offline showcase behavior.
  **Verification:** unit inspection + CI Robolectric/JVM test proves asset availability is checked and error text is non-placeholder.

- [ ] **Task 6: Strengthen AI structured-output parsing.**
  **Files:** `WorkspaceAiAssistant.kt`, tests
  **Deliverable:** centralize fenced/JSON extraction, reject invalid array shapes, and keep existing item filtering. Preserve current methods used by To-do/Schedule/Projects/Notes.
  **Verification:** tests cover fenced JSON, extra prose, wrong JSON root, empty item arrays, and provider failure propagation.

## Phase 3 — Core feature completion

- [ ] **Task 7: Add local Automation domain and Room v3 schema.**
  **Files:** `WorkspaceEntities.kt`, `WorkspaceDaos.kt`, `WorkspaceRepositories.kt`, `BurnOsDatabase.kt`, tests
  **Deliverable:** create `automations` table with id, title, type, enabled, hour/minute, createdAt/updatedAt; DAO observe/upsert/toggle/delete; migration `2 -> 3` preserving all existing data.
  **Verification:** migration SQL is explicit and non-destructive; unit test verifies digest/query behavior without deleting user tables.

- [ ] **Task 8: Implement local daily digest automation worker.**
  **Files:** new `data/automations/*`, `ScheduleReminderWorker.kt` pattern reference, `BurnOsApp.kt`, `AndroidManifest.xml` if needed, tests
  **Deliverable:** create a real daily digest that summarizes to-dos, upcoming events, and pinned notes, posts a notification, and opens the correct page on tap. Support enable/disable/cancel through Room state. No provider key or network required.
  **Verification:** worker/scheduler unit test covers time calculation, past-time scheduling, cancel, notification channel, and enabled=false no-op.

- [ ] **Task 9: Replace Cron placeholder with functional Automations screen.**
  **Files:** `WorkspacePages.kt`, `WorkspaceViewModel.kt`, `WorkspaceScreen.kt`, tests
  **Deliverable:** remove `CronComingSoonScreen`; add list/add/edit/enable/delete UI with empty, loading, and error/disabled states. Rename navigation from `Cron` label to `Automations` while preserving back behavior. Every button has a real action.
  **Verification:** code review confirms no "Coming soon" automation text; Robolectric screenshot or UI test proves empty/list/add states render.

- [ ] **Task 10: Wire Automations into workspace state and persistence.**
  **Files:** `WorkspaceViewModel.kt`, `AppContainer.kt`, `BurnOsApp.kt`, tests if practical
  **Deliverable:** observe automations in `WorkspaceUiState`; add `saveAutomation`, `setAutomationEnabled`, `deleteAutomation`; schedule/cancel work exactly once. Handle process death via Room + WorkManager.
  **Verification:** source review confirms unique work names and idempotent scheduling; tests cover enable/disable state transitions.

- [ ] **Task 11: Add Automation/AI/parser regression tests in CI.**
  **Files:** new or existing tests
  **Deliverable:** cover digest formatter, scheduler failures, parser edge cases, message builder, and prompt-availability error.
  **Verification:** `testDebugUnitTest` includes the new tests and fails without the related implementation.

## Phase 4 — UI polish

- [ ] **Task 12: Dark-first theme + SplashScreen API.**
  **Files:** `BurnOsTheme.kt`, `SettingsRepository.kt`, `MainActivity.kt`, `values/themes.xml`, new `values-night/themes.xml`, version catalog/build file if dependency needed
  **Deliverable:** default `darkMode = true`, use the real Androidx SplashScreen API, provide matching dark/light window backgrounds, and prevent theme flash on cold start. Do not change app color palette drastically.
  **Verification:** Robolectric/UI test or screenshot covers dark theme default; source review confirms SplashScreen API usage and default setting.

- [ ] **Task 13: Production adaptive launcher icon.**
  **Files:** `res/mipmap-anydpi-v26/*`, `res/drawable/ic_launcher_foreground.xml`, `res/values/ic_launcher*.xml`, `AndroidManifest.xml`
  **Deliverable:** create a monochrome layer, adaptive background/foreground, round icon reference, and clean dark/light adaptation while preserving BurnOS identity.
  **Verification:** adaptive icon XML validates against `AdaptiveIconDrawable`; manifest icon/roundIcon references resolve; screenshot or asset review confirms no white square on dark.

- [ ] **Task 14: Create shared state and small reusable components.**
  **Files:** new `ui/components/StateComponents.kt` or similar, existing pages/workspace/settings
  **Deliverable:** add reusable loading, empty, and error state cards with consistent spacing/typography; use them across Home, To-do, Schedule, Projects, Notes, Automations, and Settings.
  **Verification:** code review finds no duplicated empty/error card styling in modified screens; screenshots show consistent cards.

- [ ] **Task 15: Touch targets and accessibility pass.**
  **Files:** `WorkspaceScreen.kt`, `WorkspacePages.kt`, `BurnOsComponents.kt`, `SettingsScreen.kt`, `ApiSetupSheet.kt`, tests
  **Deliverable:** enforce minimum 48dp interactive targets for primary controls; add `contentDescription` for icon-only actions; fix obvious contrast/accessibility gaps; preserve font scaling by using sp text styles.
  **Verification:** source review and UI test assert main send/stop, menu, save, modal buttons, and drawer rows have accessible descriptions and target sizes.

- [ ] **Task 16: Home and streaming UI refinement.**
  **Files:** `WorkspaceScreen.kt`, `OfficialOpenUiRenderer.kt`, `BurnOsComponents.kt`, tests
  **Deliverable:** reduce per-delta recomposition cost, improve prompt/send/stop feedback, keep shimmer/raw/UI toggle stable, and ensure the renderer never shows a blank success state when no OpenUI program and no narrative arrive.
  **Verification:** code review confirms streamed UI still receives full program text; tests/UI checks cover blank output state and stop state.

- [ ] **Task 17: Settings truth pass without fake disabled features.**
  **Files:** `SettingsScreen.kt`, strings if needed
  **Deliverable:** remove "Coming soon" rows; replace with clear, honest on-device privacy/data sections. Keep working controls: profile, API/auth, theme, storage clear. Do not add Memory/Cloud toggles that do not work.
  **Verification:** no "Coming soon" text remains in Settings; every control is wired to a real action.

- [ ] **Task 18: Screen-state consistency audit.**
  **Files:** all page/screen composables as needed
  **Deliverable:** ensure each feature screen has a real empty state, a loading/busy state where data or AI is requested, and an actionable error state. Keep scope small; no unrelated redesigns.
  **Verification:** walkthrough checklist added to PLAN tasks; screenshots represent empty/error/loading where feasible.

## Phase 5 — Docs/release readiness

- [ ] **Task 19: Write DECISIONS.md.**
  **Files:** `DECISIONS.md`
  **Deliverable:** document the Cron→Automations replacement, dark-default decision, SplashScreen/icon decision, CI ephemeral release decision, no-cloud-export decision, and any dependency/version decisions.
  **Verification:** every major implementation decision is present with alternatives and reason.

- [ ] **Task 20: Update README, demo script, and final submission metadata.**
  **Files:** `README.md`, `DEMO_SCRIPT.md`, `LICENSE` if required
  **Deliverable:** update feature list, build/download instructions, OpenUI explanation, architecture, known limitations, demo script including Automations, and CI badge links. Include real screenshots section placeholder only after CI screenshot artifact exists; otherwise use the artifact link rather than fake images.
  **Verification:** README commands match the actual workflow and APK artifact names.

- [ ] **Task 21: Final CI, release verification, and report.**
  **Files:** none or small fixes only
  **Deliverable:** push final `main`, wait for green CI, confirm debug APK artifact plus minified signed release APK artifact, confirm lint/test success, and produce final report.
  **Verification:**
  - CI status is `success`.
  - `BurnOS-release` APK exists.
  - Debug APK artifact exists.
  - Unit-test reports exist.
  - `git status` is clean and pushed.

---

## Stop conditions / rules while executing

- Stop fixing unrelated code unless it blocks the current task.
- Do not delete a working feature unless replaced by a better working feature in the same phase.
- Re-read every file after editing; verify imports, types, and call sites.
- Keep each commit to one logical task; commit/push after each completed task.
- Do not mark a task complete without its verification block passing or its CI evidence being addressed.