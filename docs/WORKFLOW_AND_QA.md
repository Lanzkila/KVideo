# KVideo GitHub Workflow and Quality Gates

## Release workflow reference
Follow the KirinDL Android release shape, adapted to a video player:
- Manual workflow dispatch with explicit release intent and build variant/ABI selection where relevant.
- Validate version source and matching release notes before building.
- Build APK variants, run unit tests, lint, static analysis, dependency/license checks, and instrumentation/smoke checks.
- Sign only after all validation gates pass.
- Verify APK signature, package ID, version metadata, ABI contents, and SHA-256.
- Publish GitHub Release as a **prerelease** first. User manually promotes it to stable only after installing and testing.
- Never create duplicate workflows for each version. One maintained release workflow owns APK publishing.
- Keep secrets minimal; signing inputs must be documented and never printed to logs.

## Continuous integration
Run on pull requests and pushes to development branches:
1. Checkout full enough history for changelog/version calculations.
2. Validate Gradle wrapper and toolchain.
3. Compile debug variants.
4. Run Kotlin formatting/lint and Android lint.
5. Run unit tests.
6. Run architecture/dependency boundary checks.
7. Run dependency vulnerability and license report.
8. Run native binary provenance, ABI, checksum and license checks for FFmpeg/FFprobe/LibVLC/runtime assets when introduced.
9. Run targeted instrumentation tests when runner/device support is available.
10. Upload test reports on failure; do not publish APK from CI-only workflows.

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
- Keep a single source of truth in buildSrc version metadata (final path chosen during project setup).
- Use semantic versioning: MAJOR.MINOR.PATCH; prerelease suffix for development candidates.
- Release notes live under release-notes/vX.Y.Z.md.
- Validate that version metadata, tag, package version, and release-note filename agree.
- Changelog generation does not replace human-written release notes.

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
- Audit FFmpeg/FFprobe/LibVLC/yt-dlp/EJS/runtime provenance, license notices and update integrity.
- Build clean from a fresh checkout.
- Install APK and smoke-test local, online, and live playback paths supported by that release.
- Verify signature and checksum.
- Confirm no failing, unexpectedly skipped, or stale required workflow checks.
