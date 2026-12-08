# Third-party Components and License Review

KVideo is currently in the planning/foundation phase. No playback engine or native media binary has been adopted or bundled. Release-tooling dependencies are pinned separately from app runtime dependencies.

## Planned candidates

| Component | Planned role | Review notes |
|---|---|---|
| AndroidX Media3 / ExoPlayer | Primary playback | Pin version at implementation; review AndroidX notices and module selection |
| LibVLC | Optional compatibility backend | LGPL obligations for LibVLC Android; do not confuse with the full VLC app's GPL licensing |
| yt-dlp | Source resolver and optional download worker | Review Python runtime integration, upstream license, dependencies and redistribution |
| yt-dlp-ejs | JavaScript challenge solver for supported extraction | Review Unlicense and bundled third-party MIT/ISC notices |
| JavaScript runtime | EJS execution | Select only after Android ABI, sandbox, packaging and update review |
| FFmpeg / FFprobe | Merge, remux, metadata inspection | Exact build configuration matters; LGPL/GPL obligations must be reviewed |
| OkHttp | HTTP networking | Review exact version and transitive dependencies |
| AndroidX MediaSession / Room / DataStore | Platform playback and data services | Review exact modules and versions at implementation |
| Ruby | Release automation runtime | Version pinned by .ruby-version; not shipped inside the Android app |
| Fastlane 2.242.0 | Release metadata validation and future automation | Pinned in Gemfile; review Fastlane license and transitive Ruby gems |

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

The LibVLC Android engine has its own LGPL licensing context; the complete VLC for Android application is not the same licensing unit. Review the exact artifact and its notices rather than copying the VLC application's license statement onto the library.

## No-bundle rule

Do not copy code, scripts, runtime packages, or native binaries into the repository until their version, source, integrity, license and redistribution path have been approved. Unknown-origin binaries are prohibited.
