package kvideo.build

/**
 * Single source of truth for the Android app version.
 *
 * The release workflow and Fastlane metadata validation read this declaration.
 * Keep versionName and versionCode derived from the same object.
 */
sealed class Version(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val build: Int = 0,
) {
    init {
        require(major in 0..20) { "Version major must be between 0 and 20" }
        require(minor in 0..99) { "Version minor must be between 0 and 99" }
        require(patch in 0..99) { "Version patch must be between 0 and 99" }
        require(build in 0..9) { "Version build must be between 0 and 9" }
    }

    abstract val name: String
    protected abstract val variantCode: Long

    /**
     * Android versionCode derived from semantic version parts and release channel.
     * The limits above keep each component in a non-overlapping numeric range.
     */
    val code: Int
        get() {
            val calculated = major.toLong() * MAJOR +
                minor.toLong() * MINOR +
                patch.toLong() * PATCH +
                build.toLong() * BUILD +
                variantCode

            require(calculated in 1..MAX_ANDROID_VERSION_CODE) {
                "Calculated Android versionCode is outside the supported range: $calculated"
            }
            return calculated.toInt()
        }

    class Alpha(
        versionMajor: Int,
        versionMinor: Int,
        versionPatch: Int,
        versionBuild: Int,
    ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
        override val name: String
            get() = "${major}.${minor}.${patch}-alpha.$build"

        override val variantCode: Long
            get() = ALPHA
    }

    class Beta(
        versionMajor: Int,
        versionMinor: Int,
        versionPatch: Int,
        versionBuild: Int,
    ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
        override val name: String
            get() = "${major}.${minor}.${patch}-beta.$build"

        override val variantCode: Long
            get() = BETA
    }

    class Stable(
        versionMajor: Int,
        versionMinor: Int,
        versionPatch: Int,
        versionBuild: Int = 0,
    ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
        override val name: String
            get() = if (build > 0) "${major}.${minor}.${patch}.$build"
            else "${major}.${minor}.${patch}"

        override val variantCode: Long
            get() = STABLE
    }

    class ReleaseCandidate(
        versionMajor: Int,
        versionMinor: Int,
        versionPatch: Int,
        versionBuild: Int,
    ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
        override val name: String
            get() = "${major}.${minor}.${patch}-rc.$build"

        override val variantCode: Long
            get() = RELEASE_CANDIDATE
    }
}

private const val BUILD = 10L
private const val VARIANT = 100L
private const val PATCH = 10_000L
private const val MINOR = 1_000_000L
private const val MAJOR = 100_000_000L

private const val STABLE = VARIANT * 4
private const val ALPHA = VARIANT * 1
private const val BETA = VARIANT * 2
private const val RELEASE_CANDIDATE = VARIANT * 3
private const val MAX_ANDROID_VERSION_CODE = 2_100_000_000L

/**
 * Planned first development version. This is not a published release.
 * Create release-notes/v0.1.0-alpha.1.md before invoking the release workflow.
 */
val currentVersion: Version =
    Version.Alpha(
        versionMajor = 0,
        versionMinor = 1,
        versionPatch = 0,
        versionBuild = 1,
    )
