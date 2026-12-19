package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioPreferencesRepository
import com.example.model.ActiveSheet
import com.example.model.AutoArrangeLayout
import com.example.model.BrowserBookmark
import com.example.model.FocusReticleState
import com.example.model.OverlayAspectRatio
import com.example.model.OverlayCommand
import com.example.model.OverlayContentType
import com.example.model.OverlayControlTab
import com.example.model.OverlayFrameStyle
import com.example.model.OverlayGridMode
import com.example.model.OverlayPlaybackStatus
import com.example.model.OverlayTintFilter
import com.example.model.PlacementPreset
import com.example.model.RecentFeed
import com.example.model.StudioScene
import com.example.model.StudioUiState
import com.example.model.VideoOverlayItem
import com.example.model.ViewfinderSettings
import com.example.util.BrowserUrlHelper
import com.example.util.YouTubeUrlParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

class CameraOverlayViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<List<VideoOverlayItem>>()
    private val redoStack = ArrayDeque<List<VideoOverlayItem>>()
    private var nextCommandSeq = 1L
    private var nextFocusId = 1L
    private var sessionRestored = false

    init {
        viewModelScope.launch {
            val initial = repository.studioDataFlow.first()
            _uiState.update { current ->
                val restored = if (initial.settings.autoRestoreSession && !sessionRestored && initial.lastSessionOverlays.isNotEmpty()) {
                    sessionRestored = true
                    initial.lastSessionOverlays.mapIndexed { idx, item ->
                        item.copy(
                            id = UUID.randomUUID().toString(),
                            zOrder = idx,
                            playbackStatus = OverlayPlaybackStatus.LOADING,
                            pendingCommand = null
                        )
                    }
                } else {
                    current.overlays
                }
                current.copy(
                    recentFeeds = initial.recentFeeds,
                    bookmarks = initial.bookmarks,
                    savedScenes = initial.savedScenes,
                    settings = initial.settings,
                    overlays = restored,
                    selectedOverlayId = restored.maxByOrNull { it.zOrder }?.id
                )
            }
        }
    }

    // --- Camera, EV, Focus, Zoom & Ghost Freeze Frame ---

    fun setCameraPermissionGranted(granted: Boolean) {
        _uiState.update {
            it.copy(
                cameraPermissionGranted = granted,
                studioFallbackMode = if (granted) false else it.studioFallbackMode
            )
        }
    }

    fun enableStudioFallbackMode() {
        _uiState.update { it.copy(studioFallbackMode = true) }
    }

    fun toggleCameraLens() {
        _uiState.update { state ->
            val nextFront = !state.isFrontCamera
            state.copy(
                isFrontCamera = nextFront,
                isTorchEnabled = if (nextFront) false else state.isTorchEnabled,
                cameraZoomRatio = 1f,
                exposureIndex = 0
            )
        }
    }

    fun toggleTorch() {
        _uiState.update { state ->
            if (!state.hasTorchUnit || state.isFrontCamera) state
            else state.copy(isTorchEnabled = !state.isTorchEnabled)
        }
    }

    fun updateCameraCapabilities(
        available: Boolean,
        hasTorch: Boolean,
        maxZoom: Float,
        minExposure: Int,
        maxExposure: Int,
        errorMessage: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                cameraAvailable = available,
                hasTorchUnit = hasTorch,
                maxCameraZoomRatio = maxZoom.coerceAtLeast(1f),
                exposureMinIndex = minExposure,
                exposureMaxIndex = maxExposure,
                exposureIndex = state.exposureIndex.coerceIn(minExposure, maxExposure),
                isTorchEnabled = if (!hasTorch || state.isFrontCamera) false else state.isTorchEnabled,
                cameraErrorMessage = errorMessage
            )
        }
    }

    fun setCameraZoomRatio(ratio: Float) {
        _uiState.update { state ->
            state.copy(cameraZoomRatio = ratio.coerceIn(1f, state.maxCameraZoomRatio))
        }
    }

    fun setExposureIndex(index: Int) {
        _uiState.update { state ->
            state.copy(exposureIndex = index.coerceIn(state.exposureMinIndex, state.exposureMaxIndex))
        }
    }

    fun toggleExposureSlider() {
        _uiState.update { it.copy(showExposureSlider = !it.showExposureSlider) }
    }

    fun triggerFocusReticle(xPx: Float, yPx: Float) {
        val id = nextFocusId++
        _uiState.update { it.copy(focusReticle = FocusReticleState(xPx, yPx, id)) }
        viewModelScope.launch {
            delay(1100)
            _uiState.update { current ->
                if (current.focusReticle?.triggerId == id) current.copy(focusReticle = null)
                else current
            }
        }
    }

    fun requestGhostFrameCapture() {
        if (_uiState.value.ghostFrameBitmap != null) {
            // Toggle off if already active
            clearGhostFrame()
            showBanner("Ghost frame cleared")
        } else {
            _uiState.update { it.copy(ghostFrameRequestSeq = it.ghostFrameRequestSeq + 1L) }
        }
    }

    fun onGhostFrameCaptured(bitmap: Bitmap?) {
        if (bitmap == null) {
            showBanner("Camera frame unavailable")
            return
        }
        _uiState.update { it.copy(ghostFrameBitmap = bitmap) }
        showBanner("Ghost reference active")
    }

    fun setGhostFrameAlpha(alpha: Float) {
        _uiState.update { it.copy(ghostFrameAlpha = alpha.coerceIn(0.05f, 0.85f)) }
    }

    fun clearGhostFrame() {
        _uiState.update { it.copy(ghostFrameBitmap = null) }
    }

    // --- HUD & Sheets ---

    fun setActiveSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun openFullBrowser(url: String = "https://m.youtube.com") {
        val safeUrl = BrowserUrlHelper.normalizeOrSearch(url) ?: "https://m.youtube.com"
        _uiState.update {
            it.copy(
                browserInitialUrl = safeUrl,
                activeSheet = ActiveSheet.FULL_BROWSER
            )
        }
    }

    fun openNoteEditor(existingNoteId: String? = null) {
        _uiState.update {
            it.copy(
                editingNoteId = existingNoteId,
                activeSheet = ActiveSheet.EDIT_NOTE
            )
        }
    }

    fun setActiveTab(tab: OverlayControlTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleCleanPreview() {
        _uiState.update {
            it.copy(
                isCleanPreview = !it.isCleanPreview,
                showExposureSlider = false,
                activeSheet = ActiveSheet.NONE
            )
        }
    }

    fun cycleGridMode() {
        val entries = OverlayGridMode.entries
        val current = _uiState.value.settings.gridMode
        val next = entries[(current.ordinal + 1) % entries.size]
        updateSettings(_uiState.value.settings.copy(gridMode = next))
        showBanner("Grid: ${next.label}")
    }

    fun updateSettings(newSettings: ViewfinderSettings) {
        _uiState.update { it.copy(settings = newSettings) }
        viewModelScope.launch { repository.saveSettings(newSettings) }
    }

    // --- Bookmarks ---

    fun toggleBookmark(title: String, url: String) {
        val safeUrl = BrowserUrlHelper.normalizeOrSearch(url) ?: return
        val current = _uiState.value.bookmarks
        val existing = current.firstOrNull { it.url.equals(safeUrl, ignoreCase = true) }
        val updated = if (existing != null) {
            showBanner("Removed bookmark")
            current.filterNot { it.id == existing.id }
        } else {
            val cleanTitle = title.trim().ifBlank { BrowserUrlHelper.shortHost(safeUrl) }.take(32)
            showBanner("Bookmarked $cleanTitle")
            (listOf(BrowserBookmark(title = cleanTitle, url = safeUrl)) + current).take(30)
        }
        _uiState.update { it.copy(bookmarks = updated) }
        viewModelScope.launch { repository.saveBookmarks(updated) }
    }

    fun removeBookmark(id: String) {
        val updated = _uiState.value.bookmarks.filterNot { it.id == id }
        _uiState.update { it.copy(bookmarks = updated) }
        viewModelScope.launch { repository.saveBookmarks(updated) }
    }

    // --- Overlay CRUD ---

    fun addYouTubeOverlay(
        rawUrl: String,
        customTitle: String? = null,
        aspectRatio: OverlayAspectRatio = OverlayAspectRatio.LANDSCAPE_16_9
    ): Boolean {
        val parsed = YouTubeUrlParser.parse(rawUrl) ?: return false
        pushUndoSnapshot()

        val state = _uiState.value
        val existingCount = state.overlays.size
        val cascadeOffset = ((existingCount % 4) - 1.5f) * 0.045f
        val maxZ = nextTopZOrder(state.overlays)
        val title = customTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Feed ${existingCount + 1} (${parsed.videoId.take(5)})"

        val newItem = VideoOverlayItem(
            id = UUID.randomUUID().toString(),
            contentType = OverlayContentType.YOUTUBE,
            videoId = parsed.videoId,
            title = title,
            sourceUrl = parsed.canonicalUrl,
            startSeconds = parsed.startSeconds,
            offsetXFraction = if (existingCount == 0) 0f else cascadeOffset,
            offsetYFraction = if (existingCount == 0) -0.05f else cascadeOffset,
            widthFraction = when (aspectRatio) {
                OverlayAspectRatio.PORTRAIT_9_16 -> 0.46f
                OverlayAspectRatio.SQUARE_1_1 -> 0.56f
                else -> 0.80f
            },
            opacity = state.settings.defaultOpacity,
            aspectRatio = aspectRatio,
            frameStyle = OverlayFrameStyle.ROUNDED,
            zOrder = maxZ
        )

        val updatedRecent = (listOf(RecentFeed(parsed.videoId, title, parsed.canonicalUrl)) +
            state.recentFeeds.filterNot { it.videoId == parsed.videoId }).take(15)

        _uiState.update {
            it.copy(
                overlays = it.overlays + newItem,
                selectedOverlayId = newItem.id,
                activeSheet = ActiveSheet.NONE,
                activeTab = OverlayControlTab.MOVE,
                isCleanPreview = false,
                recentFeeds = updatedRecent
            )
        }
        persistSession()
        viewModelScope.launch { repository.saveRecentFeeds(updatedRecent) }
        showBanner("Pinned $title")
        return true
    }

    fun addBrowserOverlay(
        rawInput: String,
        customTitle: String? = null,
        aspectRatio: OverlayAspectRatio = OverlayAspectRatio.PORTRAIT_9_16,
        desktopMode: Boolean = false
    ): Boolean {
        val safeUrl = BrowserUrlHelper.normalizeOrSearch(rawInput) ?: return false
        pushUndoSnapshot()

        val state = _uiState.value
        val existingCount = state.overlays.size
        val cascadeOffset = ((existingCount % 4) - 1.5f) * 0.04f
        val title = customTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: BrowserUrlHelper.shortHost(safeUrl)

        val newItem = VideoOverlayItem(
            id = UUID.randomUUID().toString(),
            contentType = OverlayContentType.BROWSER,
            videoId = "",
            title = title,
            sourceUrl = safeUrl,
            desktopMode = desktopMode,
            offsetXFraction = if (existingCount == 0) 0f else cascadeOffset,
            offsetYFraction = if (existingCount == 0) -0.04f else cascadeOffset,
            widthFraction = when (aspectRatio) {
                OverlayAspectRatio.PORTRAIT_9_16 -> 0.68f
                OverlayAspectRatio.SQUARE_1_1 -> 0.72f
                else -> 0.86f
            },
            opacity = state.settings.defaultOpacity,
            aspectRatio = aspectRatio,
            frameStyle = OverlayFrameStyle.ROUNDED,
            zOrder = nextTopZOrder(state.overlays),
            isInteractive = false,
            playbackStatus = OverlayPlaybackStatus.READY
        )

        _uiState.update {
            it.copy(
                overlays = it.overlays + newItem,
                selectedOverlayId = newItem.id,
                activeSheet = ActiveSheet.NONE,
                activeTab = OverlayControlTab.CONTENT,
                isCleanPreview = false
            )
        }
        persistSession()
        showBanner("Browser overlay added")
        return true
    }

    fun saveTextNoteOverlay(
        existingId: String?,
        title: String,
        noteText: String,
        fontSizeSp: Float,
        bgAlpha: Float,
        textColorHex: Long
    ) {
        val cleanText = noteText.trim()
        if (cleanText.isEmpty()) return
        val cleanTitle = title.trim().ifBlank { "Script Note" }

        if (existingId != null && _uiState.value.overlays.any { it.id == existingId }) {
            pushUndoSnapshot()
            updateOverlay(existingId) {
                it.copy(
                    title = cleanTitle,
                    noteText = cleanText,
                    noteFontSizeSp = fontSizeSp.coerceIn(10f, 36f),
                    noteBgAlpha = bgAlpha.coerceIn(0f, 1f),
                    noteTextColorHex = textColorHex
                )
            }
            _uiState.update { it.copy(activeSheet = ActiveSheet.NONE, editingNoteId = null) }
            persistSession()
            showBanner("Updated note")
        } else {
            pushUndoSnapshot()
            val state = _uiState.value
            val newItem = VideoOverlayItem(
                id = UUID.randomUUID().toString(),
                contentType = OverlayContentType.TEXT_NOTE,
                title = cleanTitle,
                sourceUrl = "",
                noteText = cleanText,
                noteFontSizeSp = fontSizeSp.coerceIn(10f, 36f),
                noteBgAlpha = bgAlpha.coerceIn(0f, 1f),
                noteTextColorHex = textColorHex,
                offsetXFraction = 0f,
                offsetYFraction = -0.06f,
                widthFraction = 0.78f,
                opacity = 1f,
                aspectRatio = OverlayAspectRatio.CLASSIC_4_3,
                frameStyle = OverlayFrameStyle.SHADOW_CARD,
                zOrder = nextTopZOrder(state.overlays),
                playbackStatus = OverlayPlaybackStatus.READY
            )
            _uiState.update {
                it.copy(
                    overlays = it.overlays + newItem,
                    selectedOverlayId = newItem.id,
                    activeSheet = ActiveSheet.NONE,
                    editingNoteId = null,
                    activeTab = OverlayControlTab.CONTENT,
                    isCleanPreview = false
                )
            }
            persistSession()
            showBanner("Added note overlay")
        }
    }

    fun addImageOverlay(uri: Uri) {
        pushUndoSnapshot()
        val state = _uiState.value
        val count = state.overlays.count { it.contentType == OverlayContentType.IMAGE } + 1
        val newItem = VideoOverlayItem(
            id = UUID.randomUUID().toString(),
            contentType = OverlayContentType.IMAGE,
            title = "Image $count",
            sourceUrl = "",
            imageUri = uri.toString(),
            offsetXFraction = 0f,
            offsetYFraction = -0.05f,
            widthFraction = 0.72f,
            opacity = 0.65f,
            aspectRatio = OverlayAspectRatio.SQUARE_1_1,
            frameStyle = OverlayFrameStyle.BORDERLESS,
            zOrder = nextTopZOrder(state.overlays),
            playbackStatus = OverlayPlaybackStatus.READY
        )
        _uiState.update {
            it.copy(
                overlays = it.overlays + newItem,
                selectedOverlayId = newItem.id,
                activeSheet = ActiveSheet.NONE,
                activeTab = OverlayControlTab.MOVE,
                isCleanPreview = false
            )
        }
        persistSession()
        showBanner("Added trace image")
    }

    fun selectOverlay(id: String?) {
        _uiState.update { it.copy(selectedOverlayId = id) }
    }

    fun duplicateOverlay(id: String) {
        val original = _uiState.value.overlays.firstOrNull { it.id == id } ?: return
        pushUndoSnapshot()
        val copy = original.copy(
            id = UUID.randomUUID().toString(),
            title = "${original.title} Copy",
            offsetXFraction = (original.offsetXFraction + 0.05f).coerceIn(-0.55f, 0.55f),
            offsetYFraction = (original.offsetYFraction + 0.05f).coerceIn(-0.55f, 0.55f),
            zOrder = nextTopZOrder(_uiState.value.overlays),
            isLocked = false,
            isInteractive = false,
            playbackStatus = if (original.contentType == OverlayContentType.YOUTUBE) OverlayPlaybackStatus.LOADING else OverlayPlaybackStatus.READY,
            pendingCommand = null
        )
        _uiState.update {
            it.copy(
                overlays = it.overlays + copy,
                selectedOverlayId = copy.id
            )
        }
        persistSession()
        showBanner("Duplicated layer")
    }

    fun removeOverlay(id: String) {
        if (_uiState.value.overlays.none { it.id == id }) return
        pushUndoSnapshot()
        _uiState.update { state ->
            val remaining = state.overlays.filterNot { it.id == id }
            val nextSelection = if (state.selectedOverlayId == id) {
                remaining.maxByOrNull { it.zOrder }?.id
            } else {
                state.selectedOverlayId
            }
            state.copy(
                overlays = remaining,
                selectedOverlayId = nextSelection
            )
        }
        persistSession()
    }

    fun clearAllOverlays() {
        if (_uiState.value.overlays.isEmpty()) return
        pushUndoSnapshot()
        _uiState.update {
            it.copy(
                overlays = emptyList(),
                selectedOverlayId = null,
                activeSheet = ActiveSheet.NONE
            )
        }
        persistSession()
        showBanner("Cleared all overlays")
    }

    // Fixed clean Z-order normalization and swap
    fun bringToFront(id: String) {
        val list = _uiState.value.overlays.sortedBy { it.zOrder }
        val target = list.firstOrNull { it.id == id } ?: return
        if (list.lastOrNull()?.id == id) return
        pushUndoSnapshot()
        val reordered = list.filterNot { it.id == id } + target
        _uiState.update { state ->
            state.copy(overlays = reordered.mapIndexed { idx, item -> item.copy(zOrder = idx) })
        }
        persistSession()
    }

    fun sendToBack(id: String) {
        val list = _uiState.value.overlays.sortedBy { it.zOrder }
        val target = list.firstOrNull { it.id == id } ?: return
        if (list.firstOrNull()?.id == id) return
        pushUndoSnapshot()
        val reordered = listOf(target) + list.filterNot { it.id == id }
        _uiState.update { state ->
            state.copy(overlays = reordered.mapIndexed { idx, item -> item.copy(zOrder = idx) })
        }
        persistSession()
    }

    fun moveLayerStep(id: String, moveUp: Boolean) {
        val list = _uiState.value.overlays.sortedBy { it.zOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val targetIdx = if (moveUp) idx + 1 else idx - 1
        if (targetIdx !in list.indices) return
        pushUndoSnapshot()
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        _uiState.update { state ->
            state.copy(overlays = list.mapIndexed { i, it -> it.copy(zOrder = i) })
        }
        persistSession()
    }

    fun toggleVisibility(id: String) {
        updateOverlay(id) { it.copy(isVisible = !it.isVisible) }
    }

    fun toggleLock(id: String) {
        updateOverlay(id) { it.copy(isLocked = !it.isLocked) }
    }

    fun toggleInteractiveMode(id: String) {
        updateOverlay(id) { item ->
            val nextInteractive = !item.isInteractive
            showBanner(if (nextInteractive) "Direct touch active" else "Drag & transform active")
            item.copy(isInteractive = nextInteractive)
        }
    }

    // --- Real-time Transform Operations ---

    fun recordTransformGestureStart() {
        pushUndoSnapshot()
    }

    fun transformOverlay(
        id: String,
        deltaXFraction: Float,
        deltaYFraction: Float,
        scaleFactor: Float,
        deltaRotationDegrees: Float
    ) {
        val snapEnabled = _uiState.value.settings.snapToCenter
        var snapH = false
        var snapV = false

        _uiState.update { state ->
            val updated = state.overlays.map { item ->
                if (item.id != id || item.isLocked) item
                else {
                    var nextX = (item.offsetXFraction + deltaXFraction).coerceIn(-0.62f, 0.62f)
                    var nextY = (item.offsetYFraction + deltaYFraction).coerceIn(-0.62f, 0.62f)
                    if (snapEnabled) {
                        if (abs(nextX) < 0.018f) {
                            nextX = 0f
                            snapV = true
                        }
                        if (abs(nextY) < 0.018f) {
                            nextY = 0f
                            snapH = true
                        }
                    }
                    val nextWidth = (item.widthFraction * scaleFactor).coerceIn(0.22f, 1.45f)
                    val nextRot = normalizeAngle(item.rotationDegrees + deltaRotationDegrees)
                    item.copy(
                        offsetXFraction = nextX,
                        offsetYFraction = nextY,
                        widthFraction = nextWidth,
                        rotationDegrees = nextRot
                    )
                }
            }
            state.copy(
                overlays = updated,
                snapHorizontalActive = snapH,
                snapVerticalActive = snapV
            )
        }
    }

    fun clearSnapGuides() {
        _uiState.update { it.copy(snapHorizontalActive = false, snapVerticalActive = false) }
        persistSession()
    }

    fun setOverlayWidthFraction(id: String, widthFraction: Float) {
        updateOverlay(id) { it.copy(widthFraction = widthFraction.coerceIn(0.22f, 1.45f)) }
    }

    fun setOverlayRotation(id: String, rotationDegrees: Float) {
        updateOverlay(id) { it.copy(rotationDegrees = normalizeAngle(rotationDegrees)) }
    }

    fun rotateOverlayBy(id: String, deltaDegrees: Float) {
        pushUndoSnapshot()
        updateOverlay(id) {
            var target = normalizeAngle(it.rotationDegrees + deltaDegrees)
            if (abs(target) < 3f) target = 0f
            it.copy(rotationDegrees = target)
        }
        persistSession()
    }

    fun setOverlayOpacity(id: String, opacity: Float) {
        updateOverlay(id) { it.copy(opacity = opacity.coerceIn(0.1f, 1f)) }
    }

    fun setCornerRadius(id: String, radiusDp: Float) {
        updateOverlay(id) { it.copy(cornerRadiusDp = radiusDp.coerceIn(0f, 40f)) }
    }

    fun setTintFilter(id: String, filter: OverlayTintFilter) {
        updateOverlay(id) { it.copy(tintFilter = filter) }
        persistSession()
    }

    fun setNoteFontSize(id: String, fontSizeSp: Float) {
        updateOverlay(id) { it.copy(noteFontSizeSp = fontSizeSp.coerceIn(10f, 36f)) }
    }

    fun setNoteBgAlpha(id: String, bgAlpha: Float) {
        updateOverlay(id) { it.copy(noteBgAlpha = bgAlpha.coerceIn(0f, 1f)) }
    }

    fun toggleFlipHorizontal(id: String) {
        pushUndoSnapshot()
        updateOverlay(id) { it.copy(flipHorizontal = !it.flipHorizontal) }
        persistSession()
    }

    fun toggleFlipVertical(id: String) {
        pushUndoSnapshot()
        updateOverlay(id) { it.copy(flipVertical = !it.flipVertical) }
        persistSession()
    }

    fun setAspectRatio(id: String, ratio: OverlayAspectRatio) {
        pushUndoSnapshot()
        updateOverlay(id) { it.copy(aspectRatio = ratio) }
        persistSession()
    }

    fun setFrameStyle(id: String, style: OverlayFrameStyle) {
        pushUndoSnapshot()
        updateOverlay(id) { it.copy(frameStyle = style) }
        persistSession()
    }

    fun resetTransform(id: String) {
        pushUndoSnapshot()
        updateOverlay(id) {
            it.copy(
                offsetXFraction = 0f,
                offsetYFraction = 0f,
                widthFraction = 0.78f,
                rotationDegrees = 0f,
                flipHorizontal = false,
                flipVertical = false,
                opacity = 0.92f,
                cornerRadiusDp = 16f,
                tintFilter = OverlayTintFilter.NONE
            )
        }
        persistSession()
        showBanner("Reset transform")
    }

    fun applyPlacementPreset(id: String, preset: PlacementPreset) {
        pushUndoSnapshot()
        updateOverlay(id) { item ->
            when (preset) {
                PlacementPreset.CENTER -> item.copy(offsetXFraction = 0f, offsetYFraction = 0f, widthFraction = 0.80f, rotationDegrees = 0f)
                PlacementPreset.TOP_LEFT -> item.copy(offsetXFraction = -0.25f, offsetYFraction = -0.25f, widthFraction = 0.44f, rotationDegrees = 0f)
                PlacementPreset.TOP_RIGHT -> item.copy(offsetXFraction = 0.25f, offsetYFraction = -0.25f, widthFraction = 0.44f, rotationDegrees = 0f)
                PlacementPreset.BOTTOM_LEFT -> item.copy(offsetXFraction = -0.25f, offsetYFraction = 0.16f, widthFraction = 0.44f, rotationDegrees = 0f)
                PlacementPreset.BOTTOM_RIGHT -> item.copy(offsetXFraction = 0.25f, offsetYFraction = 0.16f, widthFraction = 0.44f, rotationDegrees = 0f)
                PlacementPreset.TOP_HALF -> item.copy(offsetXFraction = 0f, offsetYFraction = -0.21f, widthFraction = 0.96f, rotationDegrees = 0f)
                PlacementPreset.BOTTOM_HALF -> item.copy(offsetXFraction = 0f, offsetYFraction = 0.13f, widthFraction = 0.96f, rotationDegrees = 0f)
                PlacementPreset.FULL_SCREEN -> item.copy(offsetXFraction = 0f, offsetYFraction = 0f, widthFraction = 1.0f, rotationDegrees = 0f)
            }
        }
        persistSession()
    }

    fun applyAutoArrange(layout: AutoArrangeLayout) {
        val visibleItems = _uiState.value.overlays.filter { it.isVisible }
        if (visibleItems.isEmpty()) return
        pushUndoSnapshot()

        val arrangedMap = mutableMapOf<String, VideoOverlayItem>()
        visibleItems.forEachIndexed { idx, item ->
            arrangedMap[item.id] = when (layout) {
                AutoArrangeLayout.SIDE_BY_SIDE -> {
                    val col = idx % 2
                    val row = idx / 2
                    item.copy(
                        offsetXFraction = if (col == 0) -0.24f else 0.24f,
                        offsetYFraction = (-0.18f + row * 0.26f).coerceIn(-0.4f, 0.35f),
                        widthFraction = 0.46f,
                        rotationDegrees = 0f
                    )
                }
                AutoArrangeLayout.STACK_VERTICAL -> {
                    val count = visibleItems.size.coerceAtMost(3)
                    val spacing = if (count <= 1) 0f else 0.29f / (count - 1).coerceAtLeast(1)
                    val startY = -0.22f
                    item.copy(
                        offsetXFraction = 0f,
                        offsetYFraction = (startY + idx * (0.28f + spacing * 0.1f)).coerceIn(-0.34f, 0.28f),
                        widthFraction = 0.84f,
                        rotationDegrees = 0f
                    )
                }
                AutoArrangeLayout.QUAD_GRID -> {
                    val slot = idx % 4
                    val x = if (slot % 2 == 0) -0.24f else 0.24f
                    val y = if (slot < 2) -0.21f else 0.12f
                    item.copy(
                        offsetXFraction = x,
                        offsetYFraction = y,
                        widthFraction = 0.45f,
                        rotationDegrees = 0f
                    )
                }
                AutoArrangeLayout.CASCADE -> {
                    val step = (idx % 5) - (visibleItems.size.coerceAtMost(5) - 1) / 2f
                    item.copy(
                        offsetXFraction = step * 0.06f,
                        offsetYFraction = step * 0.06f - 0.05f,
                        widthFraction = 0.68f,
                        rotationDegrees = 0f
                    )
                }
                AutoArrangeLayout.CENTER_ALL -> item.copy(
                    offsetXFraction = 0f,
                    offsetYFraction = -0.04f,
                    rotationDegrees = 0f
                )
            }
        }

        _uiState.update { state ->
            state.copy(overlays = state.overlays.map { arrangedMap[it.id] ?: it })
        }
        persistSession()
        showBanner("Arranged: ${layout.label}")
    }

    // --- Playback & Browser Commands ---

    fun sendPlaybackCommand(id: String, command: OverlayCommand) {
        val seq = nextCommandSeq++
        updateOverlay(id) { item ->
            when (command) {
                OverlayCommand.Play -> item.copy(isPlaying = true, pendingCommand = command, commandSeq = seq)
                OverlayCommand.Pause -> item.copy(isPlaying = false, pendingCommand = command, commandSeq = seq)
                OverlayCommand.Restart -> item.copy(isPlaying = true, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.SetMuted -> item.copy(isMuted = command.muted, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.SetLooping -> item.copy(isLooping = command.looping, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.SetPlaybackRate -> item.copy(playbackRate = command.rate, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.SeekBy -> item.copy(pendingCommand = command, commandSeq = seq)
                OverlayCommand.Reload -> item.copy(playbackStatus = OverlayPlaybackStatus.LOADING, errorCode = null, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.BrowserSetDesktopMode -> item.copy(desktopMode = command.enabled, pendingCommand = command, commandSeq = seq)
                is OverlayCommand.BrowserLoadUrl -> item.copy(sourceUrl = command.url, title = BrowserUrlHelper.shortHost(command.url), pendingCommand = command, commandSeq = seq)
                OverlayCommand.BrowserBack, OverlayCommand.BrowserForward, OverlayCommand.BrowserReload ->
                    item.copy(pendingCommand = command, commandSeq = seq)
            }
        }
    }

    fun onBrowserStateChanged(id: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateOverlay(id) { item ->
            val safeTitle = title.trim().take(36).ifBlank { BrowserUrlHelper.shortHost(url) }
            item.copy(
                sourceUrl = url.ifBlank { item.sourceUrl },
                title = safeTitle,
                browserCanGoBack = canGoBack,
                browserCanGoForward = canGoForward
            )
        }
    }

    fun onWebPlaybackStatusChanged(id: String, status: OverlayPlaybackStatus, errorCode: Int? = null) {
        _uiState.update { state ->
            state.copy(
                overlays = state.overlays.map { item ->
                    if (item.id != id) item
                    else item.copy(
                        playbackStatus = status,
                        isPlaying = when (status) {
                            OverlayPlaybackStatus.PLAYING -> true
                            OverlayPlaybackStatus.PAUSED, OverlayPlaybackStatus.ENDED, OverlayPlaybackStatus.ERROR -> false
                            else -> item.isPlaying
                        },
                        errorCode = errorCode
                    )
                }
            )
        }
    }

    // --- Undo / Redo ---

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.overlays)
        _uiState.update { state ->
            val selected = state.selectedOverlayId?.takeIf { selId -> previous.any { it.id == selId } }
                ?: previous.maxByOrNull { it.zOrder }?.id
            state.copy(
                overlays = previous,
                selectedOverlayId = selected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        persistSession()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.overlays)
        _uiState.update { state ->
            val selected = state.selectedOverlayId?.takeIf { selId -> next.any { it.id == selId } }
                ?: next.maxByOrNull { it.zOrder }?.id
            state.copy(
                overlays = next,
                selectedOverlayId = selected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        persistSession()
    }

    // --- Saved Scenes / Presets ---

    fun saveCurrentScene(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || _uiState.value.overlays.isEmpty()) return false
        val scene = StudioScene(
            name = trimmed,
            items = _uiState.value.overlays.map { it.copy(pendingCommand = null) }
        )
        val updated = (listOf(scene) + _uiState.value.savedScenes).take(25)
        _uiState.update { it.copy(savedScenes = updated) }
        viewModelScope.launch { repository.saveScenes(updated) }
        showBanner("Saved scene \"$trimmed\"")
        return true
    }

    fun loadScene(scene: StudioScene) {
        pushUndoSnapshot()
        val restored = scene.items.mapIndexed { idx, item ->
            item.copy(
                id = UUID.randomUUID().toString(),
                zOrder = idx,
                playbackStatus = if (item.contentType == OverlayContentType.YOUTUBE) OverlayPlaybackStatus.LOADING else OverlayPlaybackStatus.READY,
                errorCode = null,
                pendingCommand = null
            )
        }
        _uiState.update {
            it.copy(
                overlays = restored,
                selectedOverlayId = restored.maxByOrNull { item -> item.zOrder }?.id,
                activeSheet = ActiveSheet.NONE,
                isCleanPreview = false
            )
        }
        persistSession()
        showBanner("Loaded \"${scene.name}\"")
    }

    fun deleteScene(sceneId: String) {
        val updated = _uiState.value.savedScenes.filterNot { it.id == sceneId }
        _uiState.update { it.copy(savedScenes = updated) }
        viewModelScope.launch { repository.saveScenes(updated) }
    }

    // --- Helpers ---

    private fun nextTopZOrder(list: List<VideoOverlayItem>): Int =
        (list.maxOfOrNull { it.zOrder } ?: -1) + 1

    private fun pushUndoSnapshot() {
        undoStack.addLast(_uiState.value.overlays.map { it.copy(pendingCommand = null) })
        while (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    private fun persistSession() {
        if (!_uiState.value.settings.autoRestoreSession) return
        val snapshot = _uiState.value.overlays.map { it.copy(pendingCommand = null) }
        viewModelScope.launch { repository.saveLastSession(snapshot) }
    }

    private fun updateOverlay(id: String, transform: (VideoOverlayItem) -> VideoOverlayItem) {
        _uiState.update { state ->
            state.copy(
                overlays = state.overlays.map { item ->
                    if (item.id == id) transform(item) else item
                }
            )
        }
    }

    private fun normalizeAngle(angle: Float): Float {
        var normalized = angle % 360f
        if (normalized > 180f) normalized -= 360f
        if (normalized < -180f) normalized += 360f
        return normalized
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
        viewModelScope.launch {
            delay(2000)
            _uiState.update { current ->
                if (current.statusBannerMessage == message) current.copy(statusBannerMessage = null)
                else current
            }
        }
    }
}
