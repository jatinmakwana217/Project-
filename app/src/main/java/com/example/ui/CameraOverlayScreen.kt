package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.ActiveSheet
import com.example.model.CuratedStarterFeeds
import com.example.model.OverlayGridMode
import com.example.ui.components.AddFeedBottomSheet
import com.example.ui.components.CameraPreviewLayer
import com.example.ui.components.DraggableVideoOverlay
import com.example.ui.components.EditNoteBottomSheet
import com.example.ui.components.FullBrowserSheet
import com.example.ui.components.LayersBottomSheet
import com.example.ui.components.ScenesBottomSheet
import com.example.ui.components.SelectedOverlayDock
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.StudioBackdrop
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioTopBar
import com.example.ui.components.ViewfinderGuidesOverlay
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioGlassHeavy
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import kotlin.math.roundToInt

@Composable
fun CameraOverlayScreen(
    viewModel: CameraOverlayViewModel = viewModel()
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setCameraPermissionGranted(granted)
        if (!granted) permissionDeniedOnce = true
    }

    // Zero-permission Android Photo Picker for Image Trace Overlays
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.addImageOverlay(uri)
        }
    }

    // Keep screen awake during filming / studio use
    DisposableEffect(currentView, uiState.settings.keepScreenOn) {
        currentView.keepScreenOn = uiState.settings.keepScreenOn
        onDispose { currentView.keepScreenOn = false }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setCameraPermissionGranted(granted)
    }

    BackHandler(enabled = uiState.isCleanPreview || uiState.activeSheet != ActiveSheet.NONE) {
        if (uiState.activeSheet != ActiveSheet.NONE) {
            viewModel.setActiveSheet(ActiveSheet.NONE)
        } else if (uiState.isCleanPreview) {
            viewModel.toggleCleanPreview()
        }
    }

    if (!uiState.cameraPermissionGranted && !uiState.studioFallbackMode) {
        CameraPermissionGateScreen(
            showSettingsButton = permissionDeniedOnce,
            onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                runCatching { context.startActivity(intent) }
            },
            onContinueStudioMode = { viewModel.enableStudioFallbackMode() }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { maxWidth.toPx() }
        val canvasHeightPx = with(density) { maxHeight.toPx() }

        // Layer 0: Real-Time CameraX Viewfinder + Pinch Zoom + EV + Ghost Frame + Focus Reticle
        CameraPreviewLayer(
            permissionGranted = uiState.cameraPermissionGranted,
            isFrontCamera = uiState.isFrontCamera,
            isTorchEnabled = uiState.isTorchEnabled,
            zoomRatio = uiState.cameraZoomRatio,
            exposureIndex = uiState.exposureIndex,
            ghostFrameBitmap = uiState.ghostFrameBitmap,
            ghostFrameAlpha = uiState.ghostFrameAlpha,
            ghostFrameRequestSeq = uiState.ghostFrameRequestSeq,
            focusReticle = uiState.focusReticle,
            onCapabilitiesChanged = { available, hasTorch, maxZoom, minEv, maxEv, error ->
                viewModel.updateCameraCapabilities(available, hasTorch, maxZoom, minEv, maxEv, error)
            },
            onZoomPinched = { viewModel.setCameraZoomRatio(it) },
            onGhostFrameCaptured = { viewModel.onGhostFrameCaptured(it) },
            onFocusTap = { x, y -> viewModel.triggerFocusReticle(x, y) },
            onBackgroundTap = { viewModel.selectOverlay(null) },
            modifier = Modifier.fillMaxSize()
        )

        // Layer 1: Viewfinder Grid & Snap Guides
        ViewfinderGuidesOverlay(
            gridMode = if (uiState.isCleanPreview) OverlayGridMode.OFF else uiState.settings.gridMode,
            snapHorizontalActive = uiState.snapHorizontalActive,
            snapVerticalActive = uiState.snapVerticalActive,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: Multi-Layer Overlaid Feeds (YouTube, Browser, Text Note, Image)
        val sortedOverlays = remember(uiState.overlays) { uiState.overlays.sortedBy { it.zOrder } }
        sortedOverlays.forEachIndexed { index, item ->
            DraggableVideoOverlay(
                item = item,
                layerIndex = index + 1,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                isSelected = item.id == uiState.selectedOverlayId,
                isCleanPreview = uiState.isCleanPreview,
                showCoordinates = uiState.settings.showCoordinates,
                onSelect = { viewModel.selectOverlay(item.id) },
                onTransformStart = { viewModel.recordTransformGestureStart() },
                onTransformDelta = { dx, dy, scale, rot ->
                    viewModel.transformOverlay(item.id, dx, dy, scale, rot)
                },
                onTransformEnd = { viewModel.clearSnapGuides() },
                onResizeDelta = { scale -> viewModel.transformOverlay(item.id, 0f, 0f, scale, 0f) },
                onRotateDelta = { deg -> viewModel.transformOverlay(item.id, 0f, 0f, 1f, deg) },
                onToggleLock = { viewModel.toggleLock(item.id) },
                onToggleInteractive = { viewModel.toggleInteractiveMode(item.id) },
                onEditNote = { viewModel.openNoteEditor(item.id) },
                onOpenInFullBrowser = { url -> viewModel.openFullBrowser(url) },
                onBrowserStateChanged = { url, title, back, forward ->
                    viewModel.onBrowserStateChanged(item.id, url, title, back, forward)
                },
                onSendCommand = { cmd -> viewModel.sendPlaybackCommand(item.id, cmd) },
                onRemove = { viewModel.removeOverlay(item.id) },
                onStatusChanged = { status, code -> viewModel.onWebPlaybackStatusChanged(item.id, status, code) }
            )
        }

        // Layer 3: Empty Overlay Onboarding Card
        AnimatedVisibility(
            visible = uiState.overlays.isEmpty() && !uiState.isCleanPreview,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = StudioGlassHeavy,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 360.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SignalRed.copy(alpha = 0.18f))
                            .border(1.dp, SignalRed.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SignalRed, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CamLayer Live Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Overlay YouTube feeds, a full web browser, teleprompter notes, or trace images over your camera.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.setActiveSheet(ActiveSheet.ADD_FEED) },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Feed")
                        }
                        OutlinedButton(
                            onClick = { viewModel.openFullBrowser() },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = ViewfinderCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Browser", color = ViewfinderCyan)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            val first = CuratedStarterFeeds.first()
                            viewModel.addYouTubeOverlay(first.videoId, first.title, first.defaultAspect)
                        }
                    ) {
                        Text("Quick launch: ${CuratedStarterFeeds.first().title}", style = MaterialTheme.typography.labelLarge, color = ViewfinderCyan)
                    }
                }
            }
        }

        // Layer 4: Top Floating HUD Bar + Optional EV Exposure Slider Pill
        AnimatedVisibility(
            visible = !uiState.isCleanPreview,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StudioTopBar(
                    isFrontCamera = uiState.isFrontCamera,
                    isTorchEnabled = uiState.isTorchEnabled,
                    hasTorchUnit = uiState.hasTorchUnit,
                    gridMode = uiState.settings.gridMode,
                    ghostActive = uiState.ghostFrameBitmap != null,
                    exposureActive = uiState.showExposureSlider,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    onUndo = { viewModel.undo() },
                    onRedo = { viewModel.redo() },
                    onCycleGrid = { viewModel.cycleGridMode() },
                    onToggleGhost = { viewModel.requestGhostFrameCapture() },
                    onToggleExposure = { viewModel.toggleExposureSlider() },
                    onToggleTorch = { viewModel.toggleTorch() },
                    onSwitchCamera = { viewModel.toggleCameraLens() },
                    onEnterCleanPreview = { viewModel.toggleCleanPreview() }
                )

                // Floating EV Exposure Control Pill
                AnimatedVisibility(visible = uiState.showExposureSlider && uiState.exposureMaxIndex > uiState.exposureMinIndex) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioGlassHeavy,
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .border(1.dp, AmberHighlight.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Exposure, contentDescription = null, tint = AmberHighlight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("EV", style = MaterialTheme.typography.labelMedium, color = AmberHighlight)
                            Slider(
                                value = uiState.exposureIndex.toFloat(),
                                onValueChange = { viewModel.setExposureIndex(it.roundToInt()) },
                                valueRange = uiState.exposureMinIndex.toFloat()..uiState.exposureMaxIndex.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberHighlight,
                                    activeTrackColor = AmberHighlight,
                                    inactiveTrackColor = StudioSurfaceHigh
                                ),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text(
                                text = if (uiState.exposureIndex > 0) "+${uiState.exposureIndex}" else "${uiState.exposureIndex}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }
                }

                // Floating Ghost Frame Opacity Pill
                AnimatedVisibility(visible = uiState.ghostFrameBitmap != null && !uiState.showExposureSlider) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StudioGlassHeavy,
                        modifier = Modifier
                            .padding(horizontal = 28.dp, vertical = 4.dp)
                            .widthIn(max = 320.dp)
                            .border(1.dp, ViewfinderCyan.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text("Ghost α", style = MaterialTheme.typography.labelSmall, color = ViewfinderCyan)
                            Slider(
                                value = uiState.ghostFrameAlpha,
                                onValueChange = { viewModel.setGhostFrameAlpha(it) },
                                valueRange = 0.05f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text(
                                "${(uiState.ghostFrameAlpha * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                if (!uiState.cameraPermissionGranted || !uiState.cameraAvailable) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StudioGlassHeavy,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .border(1.dp, ViewfinderCyan.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                            .clickable {
                                if (!uiState.cameraPermissionGranted) {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                    ) {
                        Text(
                            text = if (!uiState.cameraPermissionGranted) "Studio Mode • Tap to Enable Camera"
                            else stringResource(R.string.camera_unavailable_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = ViewfinderCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Status Toast Banner
        AnimatedVisibility(
            visible = uiState.statusBannerMessage != null && !uiState.isCleanPreview,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp)
        ) {
            uiState.statusBannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StudioGlassHeavy,
                    modifier = Modifier.border(1.dp, ViewfinderCyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = ViewfinderCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Layer 5: Clean Preview Exit Pill
        AnimatedVisibility(
            visible = uiState.isCleanPreview,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = StudioGlassHeavy,
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { viewModel.toggleCleanPreview() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = stringResource(R.string.cd_show_hud), tint = ViewfinderCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show Controls", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }

        // Layer 6: Contextual Dock + Persistent Bottom Bar
        AnimatedVisibility(
            visible = !uiState.isCleanPreview,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                val selected = uiState.selectedOverlay
                if (selected != null) {
                    SelectedOverlayDock(
                        item = selected,
                        activeTab = uiState.activeTab,
                        onSelectTab = { viewModel.setActiveTab(it) },
                        onWidthChange = { viewModel.setOverlayWidthFraction(selected.id, it) },
                        onOpacityChange = { viewModel.setOverlayOpacity(selected.id, it) },
                        onRotationChange = { viewModel.setOverlayRotation(selected.id, it) },
                        onRotateBy = { viewModel.rotateOverlayBy(selected.id, it) },
                        onCornerRadiusChange = { viewModel.setCornerRadius(selected.id, it) },
                        onTintFilterChange = { viewModel.setTintFilter(selected.id, it) },
                        onFlipHorizontal = { viewModel.toggleFlipHorizontal(selected.id) },
                        onFlipVertical = { viewModel.toggleFlipVertical(selected.id) },
                        onResetTransform = { viewModel.resetTransform(selected.id) },
                        onAspectRatioChange = { viewModel.setAspectRatio(selected.id, it) },
                        onFrameStyleChange = { viewModel.setFrameStyle(selected.id, it) },
                        onApplyPlacement = { viewModel.applyPlacementPreset(selected.id, it) },
                        onBringToFront = { viewModel.bringToFront(selected.id) },
                        onSendToBack = { viewModel.sendToBack(selected.id) },
                        onDuplicate = { viewModel.duplicateOverlay(selected.id) },
                        onEditNote = { viewModel.openNoteEditor(selected.id) },
                        onNoteFontSizeChange = { viewModel.setNoteFontSize(selected.id, it) },
                        onNoteBgAlphaChange = { viewModel.setNoteBgAlpha(selected.id, it) },
                        onOpenInFullBrowser = { url -> viewModel.openFullBrowser(url) },
                        onSendCommand = { cmd -> viewModel.sendPlaybackCommand(selected.id, cmd) }
                    )
                }

                StudioBottomBar(
                    layerCount = uiState.overlays.size,
                    cameraAvailable = uiState.cameraPermissionGranted && uiState.cameraAvailable,
                    zoomRatio = uiState.cameraZoomRatio,
                    maxZoomRatio = uiState.maxCameraZoomRatio,
                    onOpenLayers = { viewModel.setActiveSheet(ActiveSheet.LAYERS) },
                    onOpenScenes = { viewModel.setActiveSheet(ActiveSheet.SCENES) },
                    onOpenBrowser = { viewModel.openFullBrowser() },
                    onAddFeed = { viewModel.setActiveSheet(ActiveSheet.ADD_FEED) },
                    onZoomSelected = { viewModel.setCameraZoomRatio(it) }
                )
            }
        }

        // Modal Sheets & Full-Screen Browser
        when (uiState.activeSheet) {
            ActiveSheet.ADD_FEED -> AddFeedBottomSheet(
                recentFeeds = uiState.recentFeeds,
                onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                onAddFeed = { url, title, aspect -> viewModel.addYouTubeOverlay(url, title, aspect) },
                onAddBrowserOverlay = { url, aspect -> viewModel.addBrowserOverlay(url, null, aspect) },
                onOpenFullBrowser = { viewModel.openFullBrowser() },
                onOpenNoteEditor = { viewModel.openNoteEditor(null) },
                onPickImageOverlay = {
                    viewModel.setActiveSheet(ActiveSheet.NONE)
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            ActiveSheet.FULL_BROWSER -> FullBrowserSheet(
                initialUrl = uiState.browserInitialUrl,
                bookmarks = uiState.bookmarks,
                onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                onPinPageAsOverlay = { url, title, desktopMode, aspect ->
                    viewModel.addBrowserOverlay(url, title, aspect, desktopMode)
                },
                onPinYouTubeVideo = { videoId, title ->
                    viewModel.addYouTubeOverlay(videoId, title)
                },
                onToggleBookmark = { title, url ->
                    viewModel.toggleBookmark(title, url)
                }
            )
            ActiveSheet.EDIT_NOTE -> {
                val existing = uiState.overlays.firstOrNull { it.id == uiState.editingNoteId }
                EditNoteBottomSheet(
                    existingNote = existing,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                    onSave = { title, text, fontSize, bgAlpha, colorHex ->
                        viewModel.saveTextNoteOverlay(existing?.id, title, text, fontSize, bgAlpha, colorHex)
                    }
                )
            }
            ActiveSheet.LAYERS -> LayersBottomSheet(
                overlays = uiState.overlays,
                selectedOverlayId = uiState.selectedOverlayId,
                onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                onSelect = { viewModel.selectOverlay(it) },
                onToggleVisibility = { viewModel.toggleVisibility(it) },
                onToggleLock = { viewModel.toggleLock(it) },
                onMoveStep = { id, up -> viewModel.moveLayerStep(id, up) },
                onBringToFront = { viewModel.bringToFront(it) },
                onSendToBack = { viewModel.sendToBack(it) },
                onDuplicate = { viewModel.duplicateOverlay(it) },
                onRemove = { viewModel.removeOverlay(it) },
                onClearAll = { viewModel.clearAllOverlays() },
                onAutoArrange = { viewModel.applyAutoArrange(it) },
                onOpenSettings = { viewModel.setActiveSheet(ActiveSheet.SETTINGS) },
                onAddNew = { viewModel.setActiveSheet(ActiveSheet.ADD_FEED) }
            )
            ActiveSheet.SCENES -> ScenesBottomSheet(
                savedScenes = uiState.savedScenes,
                canSaveCurrent = uiState.overlays.isNotEmpty(),
                onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                onSaveScene = { viewModel.saveCurrentScene(it) },
                onLoadScene = { viewModel.loadScene(it) },
                onDeleteScene = { viewModel.deleteScene(it) }
            )
            ActiveSheet.SETTINGS -> SettingsBottomSheet(
                settings = uiState.settings,
                hasOverlays = uiState.overlays.isNotEmpty(),
                ghostActive = uiState.ghostFrameBitmap != null,
                ghostAlpha = uiState.ghostFrameAlpha,
                onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onGhostAlphaChange = { viewModel.setGhostFrameAlpha(it) },
                onClearGhost = { viewModel.clearGhostFrame() },
                onClearAll = { viewModel.clearAllOverlays() }
            )
            ActiveSheet.NONE -> Unit
        }
    }
}

@Composable
private fun CameraPermissionGateScreen(
    showSettingsButton: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onContinueStudioMode: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        StudioBackdrop(modifier = Modifier.fillMaxSize())
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = StudioSurface.copy(alpha = 0.92f),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_camera_studio),
                        contentDescription = "CamLayer viewfinder preview art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(SignalRed))
                        Spacer(Modifier.width(8.dp))
                        Text("CamLayer", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleMedium, color = ViewfinderCyan, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.permission_subtitle), style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = ViewfinderCyan, contentColor = StudioObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("grant_camera_permission_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.permission_grant_button), style = MaterialTheme.typography.titleSmall)
                    }
                    if (showSettingsButton) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onOpenSettings, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.permission_settings_button), color = Color.White)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onContinueStudioMode, modifier = Modifier.testTag("continue_studio_mode_button")) {
                        Text(stringResource(R.string.permission_continue_studio), color = TextSecondary)
                    }
                }
            }
        }
    }
}
