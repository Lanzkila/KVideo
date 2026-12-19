package com.lanzkila.kvideo.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalVideo

data class LocalLibraryPreferences(
    val tabName: String = "LOCAL_FILES",
    val searchQuery: String = "",
    val filterName: String = "ALL",
    val sortName: String = "NAME",
    val layoutName: String = "LIST",
    val activeFolderId: String? = null,
)

class LocalLibraryStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun loadPreferences(): LocalLibraryPreferences {
        val encoded = preferences.getString(KEY_LIBRARY_PREFERENCES, null)
            ?: return LocalLibraryPreferences()
        return runCatching {
            val item = JSONObject(encoded)
            LocalLibraryPreferences(
                tabName = item.optString(FIELD_TAB, "LOCAL_FILES"),
                searchQuery = item.optString(FIELD_SEARCH_QUERY, ""),
                filterName = item.optString(FIELD_FILTER, "ALL"),
                sortName = item.optString(FIELD_SORT, "NAME"),
                layoutName = item.optString(FIELD_LAYOUT, "LIST"),
                activeFolderId = item.optNullableString(FIELD_ACTIVE_FOLDER_ID),
            )
        }.getOrDefault(LocalLibraryPreferences())
    }

    fun savePreferences(value: LocalLibraryPreferences) {
        val item = JSONObject()
            .put(FIELD_TAB, value.tabName)
            .put(FIELD_SEARCH_QUERY, value.searchQuery)
            .put(FIELD_FILTER, value.filterName)
            .put(FIELD_SORT, value.sortName)
            .put(FIELD_LAYOUT, value.layoutName)
            .put(FIELD_ACTIVE_FOLDER_ID, value.activeFolderId)
        preferences.edit()
            .putString(KEY_LIBRARY_PREFERENCES, item.toString())
            .apply()
    }

    fun load(): List<LocalVideo> = loadVideos(KEY_LOCAL_VIDEOS)

    fun save(videos: List<LocalVideo>) {
        saveVideos(KEY_LOCAL_VIDEOS, videos)
    }

    fun loadQueue(): List<LocalVideo> = loadVideos(KEY_QUEUE_VIDEOS)

    fun saveQueue(videos: List<LocalVideo>) {
        saveVideos(KEY_QUEUE_VIDEOS, videos)
    }

    fun loadHiddenMediaStoreUris(): Set<String> {
        val encodedUris = preferences.getString(KEY_HIDDEN_MEDIA_URIS, null)
            ?: return emptySet()

        return runCatching {
            val array = JSONArray(encodedUris)
            buildSet {
                for (index in 0 until array.length()) {
                    array.optString(index)
                        .takeIf(String::isNotBlank)
                        ?.let(::add)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun removeHiddenMediaStoreUrisNotIn(knownUris: Set<String>) {
        saveHiddenMediaStoreUris(loadHiddenMediaStoreUris().intersect(knownUris))
    }

    fun saveHiddenMediaStoreUris(uris: Set<String>) {
        val array = JSONArray()
        uris.forEach { uri -> array.put(uri) }
        preferences.edit()
            .putString(KEY_HIDDEN_MEDIA_URIS, array.toString())
            .apply()
    }

    fun hasShownLocalMediaAccessIntro(): Boolean {
        return preferences.getBoolean(KEY_MEDIA_ACCESS_INTRO_SHOWN, false)
    }

    fun markLocalMediaAccessIntroShown() {
        preferences.edit()
            .putBoolean(KEY_MEDIA_ACCESS_INTRO_SHOWN, true)
            .apply()
    }

    fun loadFolders(): List<LocalFolder> {
        val array = readArrayWithBackup(KEY_LOCAL_FOLDERS, KEY_LOCAL_FOLDERS_BACKUP)
            ?: return emptyList()

        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val treeUri = item.optString(FIELD_TREE_URI)
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: continue
                val displayName = item.optString(FIELD_DISPLAY_NAME)
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: "Folder"

                add(
                    LocalFolder(
                        treeUri = treeUri,
                        displayName = displayName,
                        addedAtMs = item.optLong(FIELD_ADDED_AT_MS, 0L).coerceAtLeast(0L),
                    ),
                )
            }
        }.distinctBy(LocalFolder::treeUri)
    }

    fun saveFolders(folders: List<LocalFolder>) {
        val array = JSONArray()
        folders.distinctBy(LocalFolder::treeUri).forEach { folder ->
            array.put(
                JSONObject()
                    .put(FIELD_TREE_URI, folder.treeUri)
                    .put(FIELD_DISPLAY_NAME, folder.displayName)
                    .put(FIELD_ADDED_AT_MS, folder.addedAtMs),
            )
        }

        saveJsonWithBackup(KEY_LOCAL_FOLDERS, KEY_LOCAL_FOLDERS_BACKUP, array.toString())
    }

    fun saveFolders(folders: List<LocalFolder>) {
        val array = JSONArray()
        folders.distinctBy(LocalFolder::treeUri).forEach { folder ->
            array.put(
                JSONObject()
                    .put(FIELD_TREE_URI, folder.treeUri)
                    .put(FIELD_DISPLAY_NAME, folder.displayName)
                    .put(FIELD_ADDED_AT_MS, folder.addedAtMs),
            )
        }

        preferences.edit()
            .putString(KEY_LOCAL_FOLDERS, array.toString())
            .apply()
    }

    private fun loadVideos(key: String): List<LocalVideo> {
        val backupKey = if (key == KEY_LOCAL_VIDEOS) {
            KEY_LOCAL_VIDEOS_BACKUP
        } else {
            KEY_QUEUE_VIDEOS_BACKUP
        }
        val array = readArrayWithBackup(key, backupKey) ?: return emptyList()

        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val uri = item.optString(FIELD_URI)
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: continue
                val displayName = item.optString(FIELD_DISPLAY_NAME)
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: "Video tempatan"

                add(
                    LocalVideo(
                        uri = uri,
                        displayName = displayName,
                        mimeType = item.optNullableString(FIELD_MIME_TYPE),
                        sizeBytes = item.optLong(FIELD_SIZE_BYTES, 0L).coerceAtLeast(0L),
                        durationMs = item.optLong(FIELD_DURATION_MS, 0L).coerceAtLeast(0L),
                        widthPx = item.optInt(FIELD_WIDTH_PX, 0).coerceAtLeast(0),
                        heightPx = item.optInt(FIELD_HEIGHT_PX, 0).coerceAtLeast(0),
                        addedAtMs = item.optLong(FIELD_ADDED_AT_MS, 0L).coerceAtLeast(0L),
                        lastPlayedAtMs = item.optLong(FIELD_LAST_PLAYED_AT_MS, 0L)
                            .coerceAtLeast(0L),
                        resumePositionMs = item.optLong(FIELD_RESUME_POSITION_MS, 0L)
                            .coerceAtLeast(0L),
                        folderPath = item.optNullableString(FIELD_FOLDER_PATH).orEmpty(),
                        folderTreeUri = item.optNullableString(FIELD_FOLDER_TREE_URI).orEmpty(),
                        isFavorite = item.optBoolean(FIELD_IS_FAVORITE, false),
                    ),
                )
            }
        }.distinctBy(LocalVideo::uri)
    }

    private fun saveVideos(key: String, videos: List<LocalVideo>) {
        val array = JSONArray()
        videos.distinctBy(LocalVideo::uri).forEach { video ->
            array.put(
                JSONObject()
                    .put(FIELD_URI, video.uri)
                    .put(FIELD_DISPLAY_NAME, video.displayName)
                    .put(FIELD_MIME_TYPE, video.mimeType)
                    .put(FIELD_SIZE_BYTES, video.sizeBytes)
                    .put(FIELD_DURATION_MS, video.durationMs)
                    .put(FIELD_WIDTH_PX, video.widthPx)
                    .put(FIELD_HEIGHT_PX, video.heightPx)
                    .put(FIELD_ADDED_AT_MS, video.addedAtMs)
                    .put(FIELD_LAST_PLAYED_AT_MS, video.lastPlayedAtMs)
                    .put(FIELD_RESUME_POSITION_MS, video.resumePositionMs)
                    .put(FIELD_FOLDER_PATH, video.folderPath)
                    .put(FIELD_FOLDER_TREE_URI, video.folderTreeUri)
                    .put(FIELD_IS_FAVORITE, video.isFavorite),
            )
        }
        val backupKey = if (key == KEY_LOCAL_VIDEOS) {
            KEY_LOCAL_VIDEOS_BACKUP
        } else {
            KEY_QUEUE_VIDEOS_BACKUP
        }
        saveJsonWithBackup(key, backupKey, array.toString())
    }

    private fun readArrayWithBackup(
        key: String,
        backupKey: String,
    ): JSONArray? {
        val current = preferences.getString(key, null) ?: return null
        val primary = runCatching { JSONArray(current) }.getOrNull()
        if (primary != null) return primary

        val backup = preferences.getString(backupKey, null) ?: return null
        val recovered = runCatching { JSONArray(backup) }.getOrNull() ?: return null
        preferences.edit().putString(key, backup).apply()
        return recovered
    }

    private fun saveJsonWithBackup(
        key: String,
        backupKey: String,
        value: String,
    ) {
        val editor = preferences.edit()
        val current = preferences.getString(key, null)
        if (current != null && runCatching { JSONArray(current) }.isSuccess) {
            editor.putString(backupKey, current)
        }
        editor.putString(key, value).apply()
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return optString(key).takeIf { it.isNotBlank() && it != "null" }
    }

    private companion object {
        const val PREFERENCES_NAME = "kvideo_local_library_v1"
        const val KEY_LOCAL_VIDEOS = "local_videos"
        const val KEY_QUEUE_VIDEOS = "queue_videos"
        const val KEY_LOCAL_FOLDERS = "local_folders"
        const val KEY_LOCAL_VIDEOS_BACKUP = "local_videos_backup"
        const val KEY_QUEUE_VIDEOS_BACKUP = "queue_videos_backup"
        const val KEY_LOCAL_FOLDERS_BACKUP = "local_folders_backup"
        const val KEY_HIDDEN_MEDIA_URIS = "hidden_media_store_uris"
        const val KEY_MEDIA_ACCESS_INTRO_SHOWN = "media_access_intro_shown"
        const val KEY_LIBRARY_PREFERENCES = "library_preferences"
        const val FIELD_URI = "uri"
        const val FIELD_TREE_URI = "tree_uri"
        const val FIELD_DISPLAY_NAME = "display_name"
        const val FIELD_MIME_TYPE = "mime_type"
        const val FIELD_SIZE_BYTES = "size_bytes"
        const val FIELD_DURATION_MS = "duration_ms"
        const val FIELD_WIDTH_PX = "width_px"
        const val FIELD_HEIGHT_PX = "height_px"
        const val FIELD_ADDED_AT_MS = "added_at_ms"
        const val FIELD_LAST_PLAYED_AT_MS = "last_played_at_ms"
        const val FIELD_RESUME_POSITION_MS = "resume_position_ms"
        const val FIELD_FOLDER_PATH = "folder_path"
        const val FIELD_FOLDER_TREE_URI = "folder_tree_uri"
        const val FIELD_IS_FAVORITE = "is_favorite"
        const val FIELD_TAB = "tab"
        const val FIELD_SEARCH_QUERY = "search_query"
        const val FIELD_FILTER = "filter"
        const val FIELD_SORT = "sort"
        const val FIELD_LAYOUT = "layout"
        const val FIELD_ACTIVE_FOLDER_ID = "active_folder_id"
    }
}
