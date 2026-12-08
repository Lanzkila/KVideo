# KVideo Android Foundation (G1)

## Scope

G1 creates a reproducible Android project and build pipeline only. It does not implement the player, media engines, source extractors, download manager, or final UI navigation. Those belong to later roadmap phases.

## Locked build baseline

| Component | Version / value | Purpose |
|---|---:|---|
| Gradle Wrapper | 9.6.1 | Reproducible Gradle runtime |
| Android Gradle Plugin | 9.4.1 | Android project/build integration |
| Kotlin | 2.5.0 | Kotlin and Compose compiler plugin |
| JDK | 17 | CI and Gradle runtime baseline |
| Compose BOM | 2026.12.00 | Aligned Compose libraries |
| Android compile SDK | 37.1 (API 37 minor level 1) | Access Android 17 compile APIs |
| Android target SDK | 36 | Keep Android 17 behavior opt-in while it is preview |
| Android minimum SDK | 24 | Android 7.0 and newer; required by the pinned Material 3 ripple dependency |
| Application ID | com.lanzkila.kvideo | Initial package identity |

The minimum SDK is intentionally aligned to the resolved androidx.compose.material3:material3-ripple-android:1.5.0 manifest requirement. Do not use tools:overrideLibrary to force installation on older Android versions, because that can convert a build-time compatibility error into a runtime failure.

The selected AGP/Kotlin pair is within the published Kotlin Gradle Plugin compatibility range. AGP 9 uses built-in Kotlin support, so the legacy `org.jetbrains.kotlin.android` plugin is intentionally not applied. The Compose compiler plugin remains explicitly pinned to the Kotlin release.

## Version contract

`buildSrc/src/main/kotlin/Version.kt` remains the only application version source. The Gradle app module reads `currentVersion.name` and `currentVersion.code` directly. Release-note validation continues to read the same declaration; no parallel version constant is introduced.

Current planned metadata:

- Version name: `0.1.0-alpha.1`
- Android version code: `1,000,110`

This is an initial development build, not a published release.

## Wrapper integrity

The Gradle 9.6.1 wrapper JAR is sourced from the official Gradle repository tag `v9.6.1`. Its SHA-256 is pinned in the launcher and checked before the binary is unpacked from the repository's base64 bootstrap file. The Gradle distribution URL and SHA-256 are also pinned in `gradle-wrapper.properties`.

On Linux/macOS, the first checkout may need:

```sh
chmod +x gradlew
./gradlew --version
```

On Windows:

```bat
gradlew.bat --version
```

## Build and validation

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

The foundation CI runs the same tasks, in addition to the existing Python and Ruby release-metadata checks.

## G1 acceptance evidence

- GitHub Actions Foundation Checks run #45 completed successfully, including Python/Ruby tooling, Gradle wrapper, Android debug assembly, unit tests and lint.
- Dedicated testing APK run #11 completed successfully and verified package ID and version metadata.
- User device smoke test on 2026-12-08: APK installed cleanly and played a local offline video.
- G1 is accepted. UI navigation and additional local-player coverage continue under G2/G3 in `docs/ROADMAP.txt`.

## Phase boundary

Do not add Media3, LibVLC, yt-dlp, JavaScript runtimes, FFmpeg, FFprobe, network permissions, download workers, or source adapters as part of G1. Introduce and validate each at its owning phase. The application starts with a minimal Compose shell so the Android module can be built and tested without prematurely implementing G2 UI.
