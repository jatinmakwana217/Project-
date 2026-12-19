package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrowserBookmark
import com.example.model.DefaultBrowserBookmarks
import com.example.model.OverlayAspectRatio
import com.example.model.OverlayContentType
import com.example.model.OverlayFrameStyle
import com.example.model.OverlayGridMode
import com.example.model.OverlayTintFilter
import com.example.model.RecentFeed
import com.example.model.StudioScene
import com.example.model.VideoOverlayItem
import com.example.model.ViewfinderSettings
import com.example.util.BrowserUrlHelper
import com.example.util.YouTubeUrlParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "camlayer_studio_prefs"
)

data class PersistedStudioData(
    val recentFeeds: List<RecentFeed> = emptyList(),
    val bookmarks: List<BrowserBookmark> = DefaultBrowserBookmarks,
    val savedScenes: List<StudioScene> = emptyList(),
    val lastSessionOverlays: List<VideoOverlayItem> = emptyList(),
    val settings: ViewfinderSettings = ViewfinderSettings()
)

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val RECENT_FEEDS_JSON = stringPreferencesKey("recent_feeds_json")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val SAVED_SCENES_JSON = stringPreferencesKey("saved_scenes_json")
        val LAST_SESSION_JSON = stringPreferencesKey("last_session_json")
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val SNAP_TO_CENTER = booleanPreferencesKey("snap_to_center")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val DEFAULT_OPACITY = floatPreferencesKey("default_opacity")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_RESTORE_SESSION = booleanPreferencesKey("auto_restore_session")
    }

    val studioDataFlow: Flow<PersistedStudioData> = context.studioDataStore.data.map { prefs ->
        val gridMode = prefs[Keys.GRID_MODE]?.let { raw ->
            OverlayGridMode.entries.firstOrNull { it.name == raw }
        } ?: OverlayGridMode.RULE_OF_THIRDS

        PersistedStudioData(
            recentFeeds = decodeRecentFeeds(prefs[Keys.RECENT_FEEDS_JSON]),
            bookmarks = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]),
            savedScenes = decodeScenes(prefs[Keys.SAVED_SCENES_JSON]),
            lastSessionOverlays = decodeOverlayList(prefs[Keys.LAST_SESSION_JSON]),
            settings = ViewfinderSettings(
                gridMode = gridMode,
                snapToCenter = prefs[Keys.SNAP_TO_CENTER] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                defaultOpacity = (prefs[Keys.DEFAULT_OPACITY] ?: 0.92f).coerceIn(0.1f, 1f),
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                autoRestoreSession = prefs[Keys.AUTO_RESTORE_SESSION] ?: true
            )
        )
    }

    suspend fun saveRecentFeeds(feeds: List<RecentFeed>) {
        val array = JSONArray()
        feeds.take(15).forEach { feed ->
            array.put(
                JSONObject()
                    .put("videoId", feed.videoId)
                    .put("title", feed.title)
                    .put("url", feed.url)
                    .put("lastUsedMillis", feed.lastUsedMillis)
            )
        }
        context.studioDataStore.edit { it[Keys.RECENT_FEEDS_JSON] = array.toString() }
    }

    suspend fun saveBookmarks(bookmarks: List<BrowserBookmark>) {
        val array = JSONArray()
        bookmarks.take(30).forEach { bm ->
            array.put(
                JSONObject()
                    .put("id", bm.id)
                    .put("title", bm.title)
                    .put("url", bm.url)
            )
        }
        context.studioDataStore.edit { it[Keys.BOOKMARKS_JSON] = array.toString() }
    }

    suspend fun saveLastSession(items: List<VideoOverlayItem>) {
        context.studioDataStore.edit {
            it[Keys.LAST_SESSION_JSON] = encodeOverlayList(items).toString()
        }
    }

    suspend fun saveScenes(scenes: List<StudioScene>) {
        val array = JSONArray()
        scenes.take(25).forEach { scene ->
            array.put(
                JSONObject()
                    .put("id", scene.id)
                    .put("name", scene.name)
                    .put("createdAtMillis", scene.createdAtMillis)
                    .put("items", encodeOverlayList(scene.items))
            )
        }
        context.studioDataStore.edit { it[Keys.SAVED_SCENES_JSON] = array.toString() }
    }

    suspend fun saveSettings(settings: ViewfinderSettings) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.GRID_MODE] = settings.gridMode.name
            prefs[Keys.SNAP_TO_CENTER] = settings.snapToCenter
            prefs[Keys.SHOW_COORDINATES] = settings.showCoordinates
            prefs[Keys.DEFAULT_OPACITY] = settings.defaultOpacity.coerceIn(0.1f, 1f)
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.AUTO_RESTORE_SESSION] = settings.autoRestoreSession
        }
    }

    private fun encodeOverlayList(items: List<VideoOverlayItem>): JSONArray {
        val itemsArray = JSONArray()
        items.forEach { item ->
            itemsArray.put(
                JSONObject()
                    .put("contentType", item.contentType.name)
                    .put("videoId", item.videoId)
                    .put("title", item.title)
                    .put("sourceUrl", item.sourceUrl)
                    .put("startSeconds", item.startSeconds)
                    .put("desktopMode", item.desktopMode)
                    .put("noteText", item.noteText)
                    .put("noteFontSizeSp", item.noteFontSizeSp.toDouble())
                    .put("noteBgAlpha", item.noteBgAlpha.toDouble())
                    .put("noteTextColorHex", item.noteTextColorHex)
                    .put("imageUri", item.imageUri)
                    .put("offsetXFraction", item.offsetXFraction.toDouble())
                    .put("offsetYFraction", item.offsetYFraction.toDouble())
                    .put("widthFraction", item.widthFraction.toDouble())
                    .put("rotationDegrees", item.rotationDegrees.toDouble())
                    .put("opacity", item.opacity.toDouble())
                    .put("flipHorizontal", item.flipHorizontal)
                    .put("flipVertical", item.flipVertical)
                    .put("aspectRatio", item.aspectRatio.name)
                    .put("frameStyle", item.frameStyle.name)
                    .put("cornerRadiusDp", item.cornerRadiusDp.toDouble())
                    .put("tintFilter", item.tintFilter.name)
                    .put("isLocked", item.isLocked)
                    .put("isMuted", item.isMuted)
                    .put("isLooping", item.isLooping)
                    .put("playbackRate", item.playbackRate.toDouble())
                    .put("zOrder", item.zOrder)
            )
        }
        return itemsArray
    }

    private fun decodeOverlayList(raw: String?): List<VideoOverlayItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { decodeOverlayArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun decodeOverlayArray(itemsArray: JSONArray): List<VideoOverlayItem> {
        return buildList {
            for (j in 0 until itemsArray.length()) {
                val itemObj = itemsArray.getJSONObject(j)
                val type = OverlayContentType.entries.firstOrNull {
                    it.name == itemObj.optString("contentType")
                } ?: OverlayContentType.YOUTUBE
                val videoId = itemObj.optString("videoId")
                val sourceUrl = itemObj.optString("sourceUrl")
                if (type == OverlayContentType.YOUTUBE && !YouTubeUrlParser.isValidVideoId(videoId)) continue
                if (type == OverlayContentType.BROWSER && !BrowserUrlHelper.isSafeWebUrl(sourceUrl)) continue

                val aspect = OverlayAspectRatio.entries.firstOrNull {
                    it.name == itemObj.optString("aspectRatio")
                } ?: OverlayAspectRatio.LANDSCAPE_16_9
                val style = OverlayFrameStyle.entries.firstOrNull {
                    it.name == itemObj.optString("frameStyle")
                } ?: OverlayFrameStyle.ROUNDED
                val tint = OverlayTintFilter.entries.firstOrNull {
                    it.name == itemObj.optString("tintFilter")
                } ?: OverlayTintFilter.NONE

                add(
                    VideoOverlayItem(
                        contentType = type,
                        videoId = videoId,
                        title = itemObj.optString("title", type.label),
                        sourceUrl = sourceUrl,
                        startSeconds = itemObj.optInt("startSeconds", 0).coerceAtLeast(0),
                        desktopMode = itemObj.optBoolean("desktopMode", false),
                        noteText = itemObj.optString("noteText", ""),
                        noteFontSizeSp = itemObj.optDouble("noteFontSizeSp", 16.0).toFloat().coerceIn(10f, 36f),
                        noteBgAlpha = itemObj.optDouble("noteBgAlpha", 0.72).toFloat().coerceIn(0f, 1f),
                        noteTextColorHex = itemObj.optLong("noteTextColorHex", 0xFFF4F6FA),
                        imageUri = itemObj.optString("imageUri", ""),
                        offsetXFraction = itemObj.optDouble("offsetXFraction", 0.0).toFloat().coerceIn(-0.62f, 0.62f),
                        offsetYFraction = itemObj.optDouble("offsetYFraction", 0.0).toFloat().coerceIn(-0.62f, 0.62f),
                        widthFraction = itemObj.optDouble("widthFraction", 0.72).toFloat().coerceIn(0.22f, 1.45f),
                        rotationDegrees = itemObj.optDouble("rotationDegrees", 0.0).toFloat().coerceIn(-180f, 180f),
                        opacity = itemObj.optDouble("opacity", 0.92).toFloat().coerceIn(0.1f, 1f),
                        flipHorizontal = itemObj.optBoolean("flipHorizontal", false),
                        flipVertical = itemObj.optBoolean("flipVertical", false),
                        aspectRatio = aspect,
                        frameStyle = style,
                        cornerRadiusDp = itemObj.optDouble("cornerRadiusDp", 16.0).toFloat().coerceIn(0f, 40f),
                        tintFilter = tint,
                        isLocked = itemObj.optBoolean("isLocked", false),
                        isMuted = itemObj.optBoolean("isMuted", true),
                        isLooping = itemObj.optBoolean("isLooping", true),
                        playbackRate = itemObj.optDouble("playbackRate", 1.0).toFloat().coerceIn(0.5f, 2f),
                        zOrder = itemObj.optInt("zOrder", j)
                    )
                )
            }
        }
    }

    private fun decodeRecentFeeds(raw: String?): List<RecentFeed> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val videoId = obj.optString("videoId")
                    if (YouTubeUrlParser.isValidVideoId(videoId)) {
                        add(
                            RecentFeed(
                                videoId = videoId,
                                title = obj.optString("title", "YouTube Feed"),
                                url = obj.optString("url", YouTubeUrlParser.watchUrl(videoId)),
                                lastUsedMillis = obj.optLong("lastUsedMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeBookmarks(raw: String?): List<BrowserBookmark> {
        if (raw.isNullOrBlank()) return DefaultBrowserBookmarks
        return runCatching {
            val array = JSONArray(raw)
            val list = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url")
                    if (BrowserUrlHelper.isSafeWebUrl(url)) {
                        add(
                            BrowserBookmark(
                                id = obj.optString("id"),
                                title = obj.optString("title", BrowserUrlHelper.shortHost(url)),
                                url = url
                            )
                        )
                    }
                }
            }
            if (list.isEmpty()) DefaultBrowserBookmarks else list
        }.getOrDefault(DefaultBrowserBookmarks)
    }

    private fun decodeScenes(raw: String?): List<StudioScene> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val sceneObj = array.getJSONObject(i)
                    val itemsArray = sceneObj.optJSONArray("items") ?: JSONArray()
                    add(
                        StudioScene(
                            id = sceneObj.optString("id"),
                            name = sceneObj.optString("name", "Saved Scene"),
                            createdAtMillis = sceneObj.optLong("createdAtMillis", 0L),
                            items = decodeOverlayArray(itemsArray)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
