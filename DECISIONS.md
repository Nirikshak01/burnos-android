# BurnOS Decision Log

This log records significant project decisions, alternatives considered, and reasons. New entries are appended during implementation; earlier decisions remain for history.

## ADR-001: Verify only through GitHub Actions

- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** The owner’s PC is not capable of local Android Gradle builds, emulators, or Android Studio reliably.
- **Decision:** All compilation, lint, unit tests, screenshots, APK packaging, and release verification happen only in `.github/workflows/build-apk.yml`. Source changes are reviewed carefully locally, then pushed and verified through CI.
- **Alternatives considered:**
  - Local Gradle/emulator builds: rejected because the owner explicitly cannot run heavy local builds.
  - Skipping verification until later: rejected because it would leave untested changes in the project.
- **Consequences:** CI is the only source of truth for green status. CI failures must be fixed before work continues.

## ADR-002: Keep native Android/OpenUI Gateway architecture

- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** BurnOS is a native Jetpack Compose app and already renders OpenUI Lang with the official OpenUI Compose SDK.
- **Decision:** Keep the Android app as the renderer/client and use OpenUI Gateway or a user-supplied OpenAI-compatible endpoint from the device. Do not move model inference to a separate backend for this submission.
- **Alternatives considered:**
  - Build a separate server proxy: rejected because it adds infra and does not satisfy the native app submission goal.
  - Replace direct provider calls with a mock backend: rejected because it would remove real streaming functionality.
- **Consequences:** The app keeps encrypted keys on-device, supports user-owned providers, and continues rendering generated UI in Jetpack Compose.

## ADR-003: CI publishes debug APK, test reports, and lint reports

- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** The previous workflow only produced release APK and Roborazzi screenshots. The submission requirements call for tests, lint, and a downloadable debug APK.
- **Decision:** CI now runs `testDebugUnitTest`, `lintDebug`, `recordRoborazziDebug`, and `assembleDebug`, then uploads the debug APK, JVM unit-test reports, lint reports, screenshots, and release APK artifacts.
- **Alternatives considered:**
  - Keep release-only CI: rejected because it hides test quality and blocks fast on-device validation.
  - Run local lint/test manually: rejected due to owner’s weak PC constraint.
- **Consequences:** CI runs slightly longer, but each push now provides stronger evidence of health.

## ADR-004: Clearly separate stable signed releases from ephemeral branch builds

- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** The workflow previously generated an ephemeral release keystore on non-tag branch builds when signing secrets were absent, but still named the result like a stable release.
- **Decision:** If repository signing secrets exist, CI produces `BurnOS-release.apk`. If they are missing on a non-tag branch build, CI produces a clearly named `BurnOS-branch-ephemeral` artifact for pipeline validation only. Tag builds without signing secrets fail explicitly.
- **Alternatives considered:**
  - Fail all branch builds without secrets: rejected because the repository may not have release signing secrets and release pipeline coverage is still valuable.
  - Continue naming ephemeral builds as `BurnOS-release`: rejected because it misleads users about signing stability.
- **Consequences:** Branch artifacts can be installed for testing, but their signatures change between runs. Stable installable releases are GitHub Releases built from `v*` tags.

## ADR-005: Generate OpenUI prompt/spec assets in CI

- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** The OpenUI spec and prompt files are generated from the Compose component library and are not committed. CI exports and validates them before packaging.
- **Decision:** Continue generating `openui-spec.json`, `openui-prompt-full.txt`, and `openui-prompt-cloud.txt` in CI and keep them out of Git. The runtime should detect missing/blank prompt assets instead of silently degrading to the weak fallback prompt.
- **Alternatives considered:**
  - Commit generated prompt assets: rejected because generated artifacts can drift from the actual component library and bloat the repo.
  - Keep silent fallback: rejected because users would receive broken/low-quality UI without an explanation.
- **Consequences:** Every UI/component/library change must be covered by CI’s OpenUI export and showcase validation.

## Pending implementation decisions

The following are planned in [PLAN.md](PLAN.md) and will be added here as they are completed:

- Replace Cron placeholder with local automation feature.
- Dark theme as default with SplashScreen API.
- Production adaptive launcher icon.
- Accessibility and touch-target standard.
- Exact dependency version pins added with the UI polish tasks.
</content>