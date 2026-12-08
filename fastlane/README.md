# Fastlane / Ruby

KVideo uses Ruby and Fastlane for release metadata validation and future Android release automation.

## Setup

1. Install the Ruby version listed in the repository root .ruby-version file.
2. Install Bundler if it is not available.
3. Run bundle install from the repository root.
4. Validate release metadata with:

   bundle exec fastlane android validate_release_metadata

The lane reads buildSrc/src/main/kotlin/Version.kt and requires the matching file release-notes/v<version>.md with the first H1 heading set to # KVideo v<version>.

## Current scope

Only metadata validation is prepared. Build, signing, upload, and GitHub Release lanes are intentionally deferred until the Android Gradle application, package ID, ABI variants, and signing strategy exist.
