# KVideo GitHub Workflow and Quality Gates

## Testing APK overwrite lane

The separate `.github/workflows/testing-apk.yml` workflow is for repeated development/device testing. It does not replace, modify, or share a tag with the future stable APK release pipeline.

- Runs on relevant pushes to `main` and can also be started manually.
- Builds the debug APK, runs JVM unit tests and Android lint, then verifies the package ID and version against `Version.kt`.
- Publishes one GitHub prerelease using the fixed tag `testing`.
- Every successful build replaces only the `testing` prerelease and its assets: `KVideo-testing.apk`, SHA-256 file, and build metadata.
- The old testing release is preserved whenever build, tests, lint, or APK validation fails because replacement happens only after all gates pass.
- The debug APK is an unsigned development build, not a stable/public release.
- The workflow uses a serialized concurrency group so two runs cannot replace the testing release simultaneously.

Stable publication remains a separate release process. Do not reuse the `testing` tag for stable releases, and do not move stable tags or modify stable release assets from this workflow.

## Current Android foundation CI

The Android Gradle application module now exists. The single KVideo Foundation Checks workflow runs the Python and Ruby tooling checks, validates the active Version.kt, then uses JDK 17 and Android SDK 37 to run:

- ./gradlew --no-daemon --stacktrace :app:assembleDebug
- ./gradlew --no-daemon --stacktrace :app:testDebugUnitTest
- ./gradlew --no-daemon --stacktrace :app:lintDebug

The workflow is required evidence for G1, but it does not replace an install/smoke test on a physical Android device. The wrapper launcher decodes the checked-in base64 bootstrap JAR, verifies its SHA-256, then starts the pinned Gradle distribution. On Linux/macOS, the checkout runner sets the executable bit before invoking it.

## Recorded device smoke test — 2026-12-08

- Testing APK workflow run #11: build, unit tests, lint, APK package/version verification and fixed `testing` prerelease replacement all passed.
- User confirmed the APK installed cleanly on their Android phone.
- User confirmed a locally stored offline video played successfully.
- Evidence is limited to installation and basic local offline playback. Codec matrix, seeking accuracy, repeated file switching, background/foreground recovery, headset behavior and other device variants remain unverified.

## Release metadata contract

The future APK release workflow must use exactly two project-maintained release inputs:

1. Version source: buildSrc/src/main/kotlin/Version.kt
2. Release notes: release-notes/v<version-from-Version.kt>.md

Rules:
- Version.kt is the sole source of truth for both versionName and versionCode.
- The workflow must parse the currentVersion declaration and derive the release tag, APK version name, and version code from that one object.
- Do not independently increment a version in YAML, Python, Ruby, Gradle properties, or workflow inputs.
- Resolve the matching release-note file from the parsed version. Never use _TEMPLATE.md as release content.
- Stop before build/sign/publish if the matching release note is missing, empty, invalid UTF-8, or has a first H1 heading other than # KVideo v<version>.
- Fastlane lane android validate_release_metadata performs the same preflight validation. The APK workflow must call this lane before Gradle build.
- Keep manually written release notes authoritative; automated CHANGELOG.md does not replace them.

Current metadata scaffolding:
- Ruby version: .ruby-version
- Ruby dependencies: Gemfile (Fastlane pinned)
- Fastlane lane: fastlane android validate_release_metadata
- Release notes structure: release-notes/_TEMPLATE.md
- Ruby unit tests: tests/ruby/test_release_metadata.rb

APK release publishing remains disabled: signing configuration, release permissions and the final signed-output verification path have not yet been implemented. Add exactly one APK release workflow once those requirements are ready; do not create one workflow per version.

## Release workflow reference

Follow the KirinDL Android release shape, adapted to a video player:
- One maintained APK release workflow, not one workflow per version.
- Manual workflow dispatch with explicit release intent and build variant/ABI selection where relevant.
- Read version metadata and validate matching release notes before preparing signing or building.
- Set up Java/Android SDK, Python if required by extractor tests, and Ruby from .ruby-version; install Ruby dependencies through Bundler.
- Run Fastlane metadata preflight, then compile/test/lint/static analysis/dependency/license checks and instrumentation/smoke checks.
- Sign only after all validation gates pass.
- Verify APK signature, package ID, version metadata, ABI contents, and SHA-256.
- Publish GitHub Release as a **prerelease** first. User manually promotes it to stable only after installing and testing.
- Never create duplicate workflows for each version.
- Keep secrets minimal; signing inputs must be documented and never printed to logs.

## Continuous integration

Run on pull requests and pushes to development branches:
1. Checkout full enough history for changelog/version calculations.
2. Validate the Gradle wrapper and pinned toolchain.
3. Compile the Android debug variant.
4. Run Kotlin formatting/static checks and Android lint.
5. Run JVM unit tests.
6. Run architecture/dependency boundary checks as the modules arrive.
7. Run dependency vulnerability and license report as dependencies and native assets arrive.
8. Run Ruby syntax checks and release-metadata unit tests.
9. Run native binary provenance, ABI, checksum and license checks for FFmpeg/FFprobe/LibVLC/runtime assets when introduced.
10. Run targeted instrumentation tests when runner/device support is available.
11. Upload test reports on failure; do not publish APK from CI-only workflows.

A failed required job blocks merge and release. No silent continue-on-error for required checks.

## Auto changelog (ADL4D2-style tracking)

Create a single workflow that updates:
- CHANGELOG.md: commit history grouped by date and category, with links to commits.
- README.md dashboard: current version, CI status, latest release, recent project updates, engine versions, and changelog link.
- Optional docs/BUILD_STATUS.md: latest CI run metadata and validation summary.

Implementation rules:
- Trigger on relevant source/docs/workflow changes and manual dispatch.
- Ignore bot-generated changelog/dashboard commits to avoid loops.
- Ignore changes that only touch generated changelog/dashboard files.
- Use full git history; group commits by calendar date in Asia/Kuala_Lumpur.
- Exclude merge commits and classify conventional commit prefixes (feat, fix, perf, refactor, test, docs, build, ci, chore).
- Preserve manually authored sections using explicit start/end markers.
- Escape Markdown content and safely encode file paths in generated links.
- Update files only when generated content differs; use a bot identity and concurrency guard.
- The changelog must not claim that a feature is released if it is only present on a development branch.

## Versioning and release notes

- Use semantic version names: MAJOR.MINOR.PATCH, with alpha, beta, and rc suffixes for development candidates.
- Version.kt calculates a numeric Android versionCode from its version components and channel.
- Release notes are stored under release-notes/vX.Y.Z.md or the matching prerelease version name.
- Validate that Version.kt, release tag, APK metadata, and release-note filename/heading agree.
- Keep release notes human-written and reviewable. No release note may claim an unbuilt or unreleased feature.

## Fastlane / Ruby policy

- Pin the Ruby runtime using .ruby-version and Fastlane using Gemfile.
- Keep Ruby helpers under fastlane/lib and Fastfile lanes small and deterministic.
- Metadata validation must be usable both locally and from GitHub Actions.
- Do not store signing keys, Play credentials, service-account JSON, or tokens in the repository.
- Add publishing/upload lanes only after package identity, signing, store access and release permissions are approved.

## Testing policy: test before marking complete

- Write tests alongside each logic change, not after the whole feature.
- For bug fixes, add a regression test reproducing the original failure.
- Run the narrow test first, then the full relevant suite.
- Re-run CI after any fix; a green run from before the last commit is not evidence.
- Keep a test matrix for local playback, direct URLs, supported sites, HLS, DASH, background playback, audio focus, PiP, subtitles, download queue, FFmpeg merge, FFprobe validation, cancellation and lifecycle.
- Keep fixtures deterministic; do not rely on live third-party websites for every CI run.
- Live external-site smoke checks are supplemental and must not make core CI flaky.
- Report exact commands, results, and known limitations. Never claim 100% verified if a platform/device test was not run.

## Pre-release cleanup checklist

- Remove dead code, unused imports/dependencies, temporary files, debug logs, and unreferenced assets.
- Check permissions, exported components, network security config, manifest declarations, min/target SDK, dependency versions and native ABI coverage.
- Check GitHub Actions permissions, concurrency, secret exposure, artifact retention, and release permissions.
- Audit FFmpeg/FFprobe/LibVLC/yt-dlp/EJS/runtime/Fastlane provenance, license notices and update integrity.
- Build clean from a fresh checkout.
- Install APK and smoke-test local, online, and live playback paths supported by that release.
- Verify signature and checksum.
- Confirm no failing, unexpectedly skipped, or stale required workflow checks.
