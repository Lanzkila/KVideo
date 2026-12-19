package com.lanzkila.kvideo.ui.player

import android.content.Context

/**
 * Ported from VidKirin's PlayerStylePicker.kt.
 * Original VidKirin work: GPL-3.0; see repository COPYING.
 * The KVideo implementation is adapted for Compose and its single Media3 session.
 */
internal enum class PlayerStyle(
    val key: String,
    val title: String,
    val description: String,
) {
    STORYBOARD(
        key = "storyboard",
        title = "VidKirin Storyboard",
        description = "Kawalan tengah, timeline dan jalur bingkai video.",
    ),
    CINEMA(
        key = "cinema",
        title = "VidKirin Cinema",
        description = "Tray kawalan sinematik dengan timeline dan pratonton.",
    ),
    YOUTUBE(
        key = "youtube",
        title = "KirinBrowser Original",
        description = "Kawalan ringkas gaya YouTube dengan menu terapung.",
    ),
    FOCUS(
        key = "browser_focus",
        title = "Kirin Focus",
        description = "Kawalan playback berpusat dan paparan minimum.",
    ),
    BROWSER_CINEMA(
        key = "browser_cinema",
        title = "KirinBrowser Cinema",
        description = "Tray lebar dengan kawalan utama yang jelas.",
    ),
    MINIMAL(
        key = "browser_minimal",
        title = "Kirin Minimal",
        description = "Butang utama besar dan timeline ringkas.",
    ),
    GLASS(
        key = "browser_glass",
        title = "Kirin Glass",
        description = "Panel lut sinar dan kawalan terapung.",
    ),
    STUDIO(
        key = "browser_studio",
        title = "Kirin Studio",
        description = "Panel studio biru dengan kawalan penuh.",
    );

    companion object {
        fun fromKey(key: String?): PlayerStyle =
            entries.firstOrNull { it.key == key } ?: STORYBOARD
    }
}

internal object PlayerStyleStore {
    private const val PREFERENCES = "kvideo_player"
    private const val PLAYER_STYLE = "player_style"

    fun load(context: Context): PlayerStyle {
        val key = context.applicationContext
            .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(PLAYER_STYLE, PlayerStyle.STORYBOARD.key)
        return PlayerStyle.fromKey(key)
    }

    fun save(context: Context, style: PlayerStyle) {
        context.applicationContext
            .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(PLAYER_STYLE, style.key)
            .apply()
    }
}

internal fun playerProgress(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.coerceAtLeast(0L).toDouble() / durationMs.toDouble())
        .toFloat()
        .coerceIn(0f, 1f)
}

internal fun formatPlayerTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
