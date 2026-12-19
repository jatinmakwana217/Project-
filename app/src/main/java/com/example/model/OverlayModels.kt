package com.example.model

import android.graphics.Bitmap
import java.util.UUID

enum class OverlayContentType(val label: String) {
    YOUTUBE("YouTube"),
    BROWSER("Browser"),
    TEXT_NOTE("Note"),
    IMAGE("Image")
}

enum class OverlayAspectRatio(val label: String, val ratio: Float) {
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    CLASSIC_4_3("4:3", 4f / 3f),
    SQUARE_1_1("1:1", 1f)
}

enum class OverlayFrameStyle(val label: String) {
    ROUNDED("Rounded"),
    BORDERLESS("Frameless"),
    NEON_CYAN("Cyan Glow"),
    SIGNAL_RED("Live Edge"),
    CIRCLE_MASK("Circle"),
    SHADOW_CARD("Glass")
}

enum class OverlayTintFilter(val label: String) {
    NONE("Normal"),
    DARKEN("Dim"),
    CYAN_BLUEPRINT("Cyan"),
    WARM_AMBER("Amber"),
    MONO("Mono")
}

enum class OverlayGridMode(val label: String) {
    OFF("Off"),
    RULE_OF_THIRDS("3x3 Grid"),
    CROSSHAIR("Crosshair"),
    GOLDEN("Golden")
}

enum class OverlayControlTab(val label: String) {
    MOVE("Transform"),
    CONTENT("Controls"),
    STYLE("Style"),
    PLACE("Snap")
}

enum class PlacementPreset(val label: String) {
    CENTER("Center"),
    TOP_LEFT("Top L"),
    TOP_RIGHT("Top R"),
    BOTTOM_LEFT("Bot L"),
    BOTTOM_RIGHT("Bot R"),
    TOP_HALF("Top 50%"),
    BOTTOM_HALF("Bot 50%"),
    FULL_SCREEN("Fill")
}

enum class AutoArrangeLayout(val label: String) {
    SIDE_BY_SIDE("Side-by-Side"),
    STACK_VERTICAL("Top / Bottom"),
    QUAD_GRID("2×2 Grid"),
    CASCADE("Cascade"),
    CENTER_ALL("Center All")
}

enum class OverlayPlaybackStatus {
    LOADING,
    READY,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

sealed interface OverlayCommand {
    data object Play : OverlayCommand
    data object Pause : OverlayCommand
    data object Restart : OverlayCommand
    data class SetMuted(val muted: Boolean) : OverlayCommand
    data class SetLooping(val looping: Boolean) : OverlayCommand
    data class SetPlaybackRate(val rate: Float) : OverlayCommand
    data class SeekBy(val deltaSeconds: Int) : OverlayCommand
    data object Reload : OverlayCommand
    // Browser commands
    data object BrowserBack : OverlayCommand
    data object BrowserForward : OverlayCommand
    data object BrowserReload : OverlayCommand
    data class BrowserLoadUrl(val url: String) : OverlayCommand
    data class BrowserSetDesktopMode(val enabled: Boolean) : OverlayCommand
}

data class VideoOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val contentType: OverlayContentType = OverlayContentType.YOUTUBE,
    val videoId: String = "",
    val title: String,
    val sourceUrl: String,
    val startSeconds: Int = 0,
    // Browser-specific
    val desktopMode: Boolean = false,
    val browserCanGoBack: Boolean = false,
    val browserCanGoForward: Boolean = false,
    // Text note / teleprompter-specific
    val noteText: String = "",
    val noteFontSizeSp: Float = 16f,
    val noteBgAlpha: Float = 0.72f,
    val noteTextColorHex: Long = 0xFFF4F6FA,
    // Image trace-specific
    val imageUri: String = "",
    // Shared Transform
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = -0.05f,
    val widthFraction: Float = 0.78f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 0.92f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val aspectRatio: OverlayAspectRatio = OverlayAspectRatio.LANDSCAPE_16_9,
    val frameStyle: OverlayFrameStyle = OverlayFrameStyle.ROUNDED,
    val cornerRadiusDp: Float = 16f,
    val tintFilter: OverlayTintFilter = OverlayTintFilter.NONE,
    val isLocked: Boolean = false,
    val isInteractive: Boolean = false,
    val isVisible: Boolean = true,
    val isMuted: Boolean = true,
    val isPlaying: Boolean = true,
    val isLooping: Boolean = true,
    val playbackRate: Float = 1f,
    val zOrder: Int = 0,
    val playbackStatus: OverlayPlaybackStatus = OverlayPlaybackStatus.LOADING,
    val errorCode: Int? = null,
    val commandSeq: Long = 0L,
    val pendingCommand: OverlayCommand? = null
)

data class RecentFeed(
    val videoId: String,
    val title: String,
    val url: String,
    val lastUsedMillis: Long = System.currentTimeMillis()
)

data class BrowserBookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)

val DefaultBrowserBookmarks = listOf(
    BrowserBookmark("bm_yt", "YouTube", "https://m.youtube.com"),
    BrowserBookmark("bm_yt_live", "YouTube Live", "https://m.youtube.com/results?search_query=live"),
    BrowserBookmark("bm_wiki", "Wikipedia", "https://en.m.wikipedia.org"),
    BrowserBookmark("bm_google", "Google", "https://www.google.com")
)

data class StudioScene(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val items: List<VideoOverlayItem>
)

data class ViewfinderSettings(
    val gridMode: OverlayGridMode = OverlayGridMode.RULE_OF_THIRDS,
    val snapToCenter: Boolean = true,
    val showCoordinates: Boolean = true,
    val defaultOpacity: Float = 0.92f,
    val keepScreenOn: Boolean = true,
    val autoRestoreSession: Boolean = true
)

data class StarterFeed(
    val videoId: String,
    val title: String,
    val subtitle: String,
    val defaultAspect: OverlayAspectRatio = OverlayAspectRatio.LANDSCAPE_16_9
)

val CuratedStarterFeeds = listOf(
    StarterFeed(
        videoId = "LXb3EKWsInQ",
        title = "Costa Rica 4K HDR",
        subtitle = "Scenic motion reference feed",
        defaultAspect = OverlayAspectRatio.LANDSCAPE_16_9
    ),
    StarterFeed(
        videoId = "aqz-KE-bpKQ",
        title = "Big Buck Bunny 4K",
        subtitle = "High-FPS test video stream",
        defaultAspect = OverlayAspectRatio.LANDSCAPE_16_9
    ),
    StarterFeed(
        videoId = "jfKfPfyJRdk",
        title = "Lofi Beats Radio",
        subtitle = "Ambient live video overlay",
        defaultAspect = OverlayAspectRatio.LANDSCAPE_16_9
    )
)

data class FocusReticleState(
    val xPx: Float,
    val yPx: Float,
    val triggerId: Long
)

enum class ActiveSheet {
    NONE,
    ADD_FEED,
    FULL_BROWSER,
    EDIT_NOTE,
    LAYERS,
    SCENES,
    SETTINGS
}

data class StudioUiState(
    val overlays: List<VideoOverlayItem> = emptyList(),
    val selectedOverlayId: String? = null,
    val activeTab: OverlayControlTab = OverlayControlTab.MOVE,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val browserInitialUrl: String = "https://m.youtube.com",
    val editingNoteId: String? = null,
    val isCleanPreview: Boolean = false,
    val isFrontCamera: Boolean = false,
    val isTorchEnabled: Boolean = false,
    val hasTorchUnit: Boolean = false,
    val cameraZoomRatio: Float = 1f,
    val maxCameraZoomRatio: Float = 4f,
    val exposureIndex: Int = 0,
    val exposureMinIndex: Int = -6,
    val exposureMaxIndex: Int = 6,
    val showExposureSlider: Boolean = false,
    val focusReticle: FocusReticleState? = null,
    val ghostFrameBitmap: Bitmap? = null,
    val ghostFrameAlpha: Float = 0.38f,
    val ghostFrameRequestSeq: Long = 0L,
    val cameraAvailable: Boolean = true,
    val cameraErrorMessage: String? = null,
    val cameraPermissionGranted: Boolean = false,
    val studioFallbackMode: Boolean = false,
    val snapHorizontalActive: Boolean = false,
    val snapVerticalActive: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val recentFeeds: List<RecentFeed> = emptyList(),
    val bookmarks: List<BrowserBookmark> = DefaultBrowserBookmarks,
    val savedScenes: List<StudioScene> = emptyList(),
    val settings: ViewfinderSettings = ViewfinderSettings(),
    val statusBannerMessage: String? = null
) {
    val selectedOverlay: VideoOverlayItem?
        get() = overlays.firstOrNull { it.id == selectedOverlayId }
}
