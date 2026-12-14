# Third-party Components and License Review

KVideo currently has an early local video playback prototype. AndroidX Media3 ExoPlayer and its standard UI are the first adopted runtime media dependencies. No extractor runtime or native media binary has been bundled.

## Pinned foundation and playback dependencies

| Component | Pinned version / role | Review notes |
|---|---|---|
| Gradle Wrapper | 9.6.1; Gradle build tool | Apache License 2.0. Wrapper JAR is sourced from the official Gradle tag and SHA-256 verified on every launcher run. |
| Android Gradle Plugin | 9.4.1; Android build integration | Review Android Gradle Plugin license and Google's SDK component terms in the build environment. Not shipped in the app. |
| Kotlin | 2.5.0; Kotlin and Compose compiler plugin | Review Kotlin compiler/plugin license and the version-matched Compose compiler plugin. Not shipped as an app runtime. |
| Jetpack Compose BOM / Material 3 | 2026.12.00; UI dependency alignment and initial Material 3 shell | Review the exact resolved AndroidX artifacts and transitive dependency notices before release. The pinned Material 3 ripple artifact requires Android API 24. |
| Android SDK Platform / Build Tools | API 37.1 / Build Tools 37.0.0; CI compile toolchain | Build-time only. Review Google SDK license acceptance and package provenance in CI. |
| JDK | Temurin 17; CI runtime | Build-time only. Confirm distribution/license and runner provenance; do not package the JDK with the app. |
| AndroidX Activity Compose | 1.13.0; Compose Activity integration | Review AndroidX license and transitive dependencies in the resolved dependency report. |
| AndroidX Media3 ExoPlayer / UI | 1.11.1; local playback engine and PlayerView controls | AndroidX library. Review the exact resolved artifacts and transitive dependency notices before release; pinned as a stable release, not the 1.12.0 release candidate. |
| AndroidX DocumentFile | 1.1.0; SAF directory-tree browsing | AndroidX library, Apache License 2.0. Used only for user-selected folder trees and child documents; no broad storage permission is requested. |
| JUnit / AndroidX Test / Espresso | Pinned test dependencies; build/test only | Not shipped in the release APK; review resolved test dependency licenses. |
| Ruby | Version pinned by .ruby-version; release tooling runtime | Not shipped inside the Android app. |
| Fastlane | 2.242.0; metadata validation and future automation | Pinned in Gemfile; review Fastlane license and transitive Ruby gems. |

## Planned candidates

| Component | Planned role | Review notes |
|---|---|---|
| AndroidX Media3 / ExoPlayer | Primary playback | Pin version at implementation; review AndroidX notices and module selection |
| LibVLC | Optional compatibility backend | Review exact Android library artifacts and LGPL obligations; do not confuse LibVLC with the complete VLC app's licensing |
| yt-dlp | Source resolver and optional download worker | Review Python runtime integration, upstream license, dependencies and redistribution |
| yt-dlp-ejs | JavaScript challenge solver for supported extraction | Review Unlicense and bundled third-party MIT/ISC notices |
| JavaScript runtime | EJS execution | Select only after Android ABI, sandbox, packaging and update review |
| FFmpeg / FFprobe | Merge, remux, metadata inspection | Exact build configuration matters; LGPL/GPL obligations must be reviewed |
| OkHttp | HTTP networking | Review exact version and transitive dependencies |
| AndroidX MediaSession / Room / DataStore | Planned platform playback and data services | Review exact modules and versions when adopted |

## Required record for each adopted component

- Project name and exact version/commit.
- Upstream URL and license identifier.
- Whether it is bundled, built from source, dynamically downloaded, or accessed as an external service.
- Required attribution, source-offer, notice, and redistribution obligations.
- Native ABI and APK size impact.
- Binary provenance, checksum/signature and reproducibility/audit method.
- Security/update owner, version pin, integrity check and rollback plan.
- All transitive dependencies and their licenses.

## Mandatory FFmpeg review

FFmpeg's default codebase is primarily LGPL, but enabling optional GPL components changes the licensing obligations. The exact Android build flags and linked components must be audited before redistribution. Do not assume that all prebuilt FFmpeg packages have the same license profile.

## Mandatory LibVLC review

The LibVLC Android engine has its own licensing context; the complete VLC for Android application is not the same licensing unit. Review the exact artifact and its notices rather than copying the VLC application's license statement onto the library.

## No-bundle rule

Do not copy code, scripts, runtime packages, or native binaries into the repository until their version, source, integrity, license and redistribution path have been approved. Unknown-origin binaries are prohibited.
