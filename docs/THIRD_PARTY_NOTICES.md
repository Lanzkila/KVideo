# Third-party Components and License Review

No third-party runtime dependency has been adopted by this planning-only commit.

Before adding a component, record:
- Project name and exact version/commit.
- Upstream URL and license identifier.
- Whether it is bundled, dynamically downloaded, or accessed as an external service.
- Required attribution, source-offer, notice, and redistribution obligations.
- Native ABI and APK size impact.
- Security/update owner and rollback plan.

Candidates requiring review:
- AndroidX Media3 / ExoPlayer.
- libVLC (optional evaluation only).
- yt-dlp (optional resolver integration only).
- FFmpeg (not in initial dependency set; separate license/build review required).

Do not copy code or binaries without preserving license notices and checking compatibility with KVideo's distribution license.
