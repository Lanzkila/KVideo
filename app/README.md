# KVideo Android Application

**Status:** G1 foundation implementation / WIP.

This is the real Android application module. It currently contains the launcher Activity, minimal Jetpack Compose + Material 3 theme, manifest resources and a unit test proving the generated BuildConfig version is sourced from Version.kt.

## Responsibilities

- Android app entry point, application identity and platform configuration.
- Compose screens, navigation, user interactions and permission flows.
- Lifecycle integration and coordination with dedicated core modules as they are introduced.
- App-level tests and Android-specific configuration.

## Current boundaries

- Playback engines and playback-session logic belong in the future player/core modules.
- Website extraction and source adapters do not belong in Activity or UI code.
- Optional download orchestration must remain separate from normal playback.
- Do not add engine binaries, cookies, source credentials or signing keys to this module.

## G1 validation

Run the following Gradle tasks:

- ./gradlew :app:assembleDebug
- ./gradlew :app:testDebugUnitTest
- ./gradlew :app:lintDebug

The current screen is only a foundation placeholder, not the finished player interface. Navigation, library screens and player surfaces are implemented in G2 and later phases.
