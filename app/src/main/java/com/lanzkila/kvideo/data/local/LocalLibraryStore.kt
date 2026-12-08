package com.lanzkila.kvideo.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.lanzkila.kvideo.model.LocalVideo

class LocalLibraryStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): List<LocalVideo> {
        val encodedVideos = preferences.getString(KEY_LOCAL_VIDEOS, null)
            ?: return emptyList()

        return runCatching {
            val array = JSONArray(encodedVideos)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val uri = item.optString(FIELD_URI)
                        .takeIf { it.isNotBlank() && it != "null" }
                        ?: continue
                    val displayName = item.optString(FIELD_DISPLAY_NAME)
                        .takeIf { it.isNotBlank() && it != "null" }
                        ?: "Video tempatan"

                    add(LocalVideo(uri = uri, displayName = displayName))
                }
            }.distinctBy(LocalVideo::uri)
        }.getOrDefault(emptyList())
    }

    fun save(videos: List<LocalVideo>) {
        val array = JSONArray()
        videos.distinctBy(LocalVideo::uri).forEach { video ->
            array.put(
                JSONObject()
                    .put(FIELD_URI, video.uri)
                    .put(FIELD_DISPLAY_NAME, video.displayName),
            )
        }

        preferences.edit()
            .putString(KEY_LOCAL_VIDEOS, array.toString())
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "kvideo_local_library_v1"
        const val KEY_LOCAL_VIDEOS = "local_videos"
        const val FIELD_URI = "uri"
        const val FIELD_DISPLAY_NAME = "display_name"
    }
}
