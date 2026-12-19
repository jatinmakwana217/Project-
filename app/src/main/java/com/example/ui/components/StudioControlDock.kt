package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayAspectRatio
import com.example.model.OverlayCommand
import com.example.model.OverlayContentType
import com.example.model.OverlayControlTab
import com.example.model.OverlayFrameStyle
import com.example.model.OverlayGridMode
import com.example.model.OverlayTintFilter
import com.example.model.PlacementPreset
import com.example.model.VideoOverlayItem
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGlassHeavy
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StudioTopBar(
    isFrontCamera: Boolean,
    isTorchEnabled: Boolean,
    hasTorchUnit: Boolean,
    gridMode: OverlayGridMode,
    ghostActive: Boolean,
    exposureActive: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCycleGrid: () -> Unit,
    onToggleGhost: () -> Unit,
    onToggleExposure: () -> Unit,
    onToggleTorch: () -> Unit,
    onSwitchCamera: () -> Unit,
    onEnterCleanPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = StudioGlass,
            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SignalRed)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "CamLayer",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = StudioGlass,
            modifier = Modifier
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                .horizontalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("top_undo_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("top_redo_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.cd_redo),
                        tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onToggleExposure, modifier = Modifier.testTag("top_exposure_button")) {
                    Icon(
                        Icons.Rounded.Exposure,
                        contentDescription = "Toggle exposure control",
                        tint = if (exposureActive) AmberHighlight else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onToggleGhost, modifier = Modifier.testTag("top_ghost_button")) {
                    Icon(
                        Icons.Rounded.FilterNone,
                        contentDescription = stringResource(R.string.cd_ghost_frame),
                        tint = if (ghostActive) ViewfinderCyan else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCycleGrid, modifier = Modifier.testTag("top_grid_button")) {
                    Icon(
                        Icons.Rounded.GridOn,
                        contentDescription = stringResource(R.string.cd_toggle_grid),
                        tint = if (gridMode != OverlayGridMode.OFF) ViewfinderCyan else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (hasTorchUnit && !isFrontCamera) {
                    IconButton(onClick = onToggleTorch, modifier = Modifier.testTag("top_torch_button")) {
                        Icon(
                            if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.cd_toggle_torch),
                            tint = if (isTorchEnabled) AmberHighlight else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = onSwitchCamera, modifier = Modifier.testTag("top_switch_camera_button")) {
                    Icon(
                        Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onEnterCleanPreview, modifier = Modifier.testTag("top_clean_preview_button")) {
                    Icon(
                        Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.cd_clean_preview),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SelectedOverlayDock(
    item: VideoOverlayItem,
    activeTab: OverlayControlTab,
    onSelectTab: (OverlayControlTab) -> Unit,
    onWidthChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onRotateBy: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onTintFilterChange: (OverlayTintFilter) -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onResetTransform: () -> Unit,
    onAspectRatioChange: (OverlayAspectRatio) -> Unit,
    onFrameStyleChange: (OverlayFrameStyle) -> Unit,
    onApplyPlacement: (PlacementPreset) -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDuplicate: () -> Unit,
    onEditNote: () -> Unit,
    onNoteFontSizeChange: (Float) -> Unit,
    onNoteBgAlphaChange: (Float) -> Unit,
    onOpenInFullBrowser: (String) -> Unit,
    onSendCommand: (OverlayCommand) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = StudioGlassHeavy,
        tonalElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 12.dp)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverlayControlTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val tabLabel = when (tab) {
                        OverlayControlTab.CONTENT -> when (item.contentType) {
                            OverlayContentType.YOUTUBE -> "Player"
                            OverlayContentType.BROWSER -> "Browser"
                            OverlayContentType.TEXT_NOTE -> "Note"
                            OverlayContentType.IMAGE -> "Trace"
                        }
                        else -> tab.label
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ViewfinderCyan.copy(alpha = 0.18f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) ViewfinderCyan.copy(alpha = 0.7f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ViewfinderCyan else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                OverlayControlTab.MOVE -> {
                    LabeledStudioSlider(
                        label = "Opacity",
                        valueText = "${(item.opacity * 100f).roundToInt()}%",
                        value = item.opacity,
                        valueRange = 0.1f..1f,
                        onValueChange = onOpacityChange,
                        icon = Icons.Rounded.Opacity
                    )
                    LabeledStudioSlider(
                        label = "Size",
                        valueText = "${(item.widthFraction * 100f).roundToInt()}%",
                        value = item.widthFraction,
                        valueRange = 0.22f..1.45f,
                        onValueChange = onWidthChange
                    )
                    LabeledStudioSlider(
                        label = "Rotate",
                        valueText = "${item.rotationDegrees.roundToInt()}°",
                        value = item.rotationDegrees,
                        valueRange = -180f..180f,
                        onValueChange = onRotationChange
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        StudioActionChip(label = "-90°", icon = Icons.Rounded.RotateLeft, onClick = { onRotateBy(-90f) })
                        StudioActionChip(label = "+90°", icon = Icons.Rounded.RotateRight, onClick = { onRotateBy(90f) })
                        StudioActionChip(label = "Flip H", icon = Icons.Rounded.Flip, selected = item.flipHorizontal, onClick = onFlipHorizontal)
                        StudioActionChip(label = "Flip V", icon = Icons.Rounded.Flip, selected = item.flipVertical, onClick = onFlipVertical)
                        StudioActionChip(label = "Reset", icon = Icons.Rounded.RestartAlt, onClick = onResetTransform)
                    }
                }

                OverlayControlTab.CONTENT -> {
                    when (item.contentType) {
                        OverlayContentType.YOUTUBE -> {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(onClick = { onSendCommand(OverlayCommand.Restart) }) {
                                    Icon(Icons.Rounded.Replay, contentDescription = "Restart video", tint = Color.White)
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.SeekBy(-10)) }) {
                                    Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = SignalRed,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSendCommand(if (item.isPlaying) OverlayCommand.Pause else OverlayCommand.Play) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (item.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (item.isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.SeekBy(10)) }) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.SetMuted(!item.isMuted)) }) {
                                    Icon(
                                        if (item.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (item.isMuted) "Unmute" else "Mute",
                                        tint = if (item.isMuted) TextSecondary else ViewfinderCyan
                                    )
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.SetLooping(!item.isLooping)) }) {
                                    Icon(
                                        Icons.Rounded.Repeat,
                                        contentDescription = "Toggle loop",
                                        tint = if (item.isLooping) ViewfinderCyan else TextSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Speed", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                listOf(0.5f, 1f, 1.5f, 2f).forEach { speed ->
                                    StudioActionChip(
                                        label = "${if (speed % 1f == 0f) speed.toInt() else speed}x",
                                        selected = abs(item.playbackRate - speed) < 0.05f,
                                        onClick = { onSendCommand(OverlayCommand.SetPlaybackRate(speed)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        OverlayContentType.BROWSER -> {
                            var quickUrl by remember(item.id, item.sourceUrl) { mutableStateOf(item.sourceUrl) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioSurfaceElevated)
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = ViewfinderCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                BasicTextField(
                                    value = quickUrl,
                                    onValueChange = { quickUrl = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                                    cursorBrush = SolidColor(ViewfinderCyan),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = { onSendCommand(OverlayCommand.BrowserLoadUrl(quickUrl)) }
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { onSendCommand(OverlayCommand.BrowserBack) },
                                    enabled = item.browserCanGoBack
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = if (item.browserCanGoBack) Color.White else Color.White.copy(alpha = 0.3f)
                                    )
                                }
                                IconButton(
                                    onClick = { onSendCommand(OverlayCommand.BrowserForward) },
                                    enabled = item.browserCanGoForward
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Forward",
                                        tint = if (item.browserCanGoForward) Color.White else Color.White.copy(alpha = 0.3f)
                                    )
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.BrowserReload) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White)
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.BrowserSetDesktopMode(!item.desktopMode)) }) {
                                    Icon(
                                        Icons.Rounded.DesktopWindows,
                                        contentDescription = "Toggle desktop site",
                                        tint = if (item.desktopMode) ViewfinderCyan else TextSecondary
                                    )
                                }
                                IconButton(onClick = { onOpenInFullBrowser(item.sourceUrl) }) {
                                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Open full browser", tint = ViewfinderCyan)
                                }
                            }
                        }

                        OverlayContentType.TEXT_NOTE -> {
                            LabeledStudioSlider(
                                label = "Text",
                                valueText = "${item.noteFontSizeSp.roundToInt()}sp",
                                value = item.noteFontSizeSp,
                                valueRange = 12f..32f,
                                onValueChange = onNoteFontSizeChange
                            )
                            LabeledStudioSlider(
                                label = "Card α",
                                valueText = "${(item.noteBgAlpha * 100f).roundToInt()}%",
                                value = item.noteBgAlpha,
                                valueRange = 0f..1f,
                                onValueChange = onNoteBgAlphaChange
                            )
                            Button(
                                onClick = onEditNote,
                                colors = ButtonDefaults.buttonColors(containerColor = ViewfinderCyan, contentColor = StudioObsidian),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Script / Note Text")
                            }
                        }

                        OverlayContentType.IMAGE -> {
                            Text("Trace Opacity Presets", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                                    StudioActionChip(
                                        label = "${(alpha * 100).roundToInt()}%",
                                        selected = abs(item.opacity - alpha) < 0.04f,
                                        onClick = { onOpacityChange(alpha) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                OverlayControlTab.STYLE -> {
                    Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OverlayAspectRatio.entries.forEach { ratio ->
                            StudioActionChip(
                                label = ratio.label,
                                selected = item.aspectRatio == ratio,
                                onClick = { onAspectRatioChange(ratio) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LabeledStudioSlider(
                        label = "Radius",
                        valueText = "${item.cornerRadiusDp.roundToInt()}dp",
                        value = item.cornerRadiusDp,
                        valueRange = 0f..40f,
                        onValueChange = onCornerRadiusChange
                    )
                    Text("Frame Style", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        OverlayFrameStyle.entries.forEach { style ->
                            StudioActionChip(
                                label = style.label,
                                selected = item.frameStyle == style,
                                onClick = { onFrameStyleChange(style) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Tint / Dim Filter", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        OverlayTintFilter.entries.forEach { filter ->
                            StudioActionChip(
                                label = filter.label,
                                selected = item.tintFilter == filter,
                                onClick = { onTintFilterChange(filter) }
                            )
                        }
                    }
                }

                OverlayControlTab.PLACE -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        PlacementPreset.entries.forEach { preset ->
                            StudioActionChip(label = preset.label, onClick = { onApplyPlacement(preset) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioActionChip(label = "Front", icon = Icons.Rounded.FlipToFront, onClick = onBringToFront, modifier = Modifier.weight(1f))
                        StudioActionChip(label = "Back", icon = Icons.Rounded.FlipToBack, onClick = onSendToBack, modifier = Modifier.weight(1f))
                        StudioActionChip(label = "Duplicate", icon = Icons.Rounded.ContentCopy, onClick = onDuplicate, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun StudioBottomBar(
    layerCount: Int,
    cameraAvailable: Boolean,
    zoomRatio: Float,
    maxZoomRatio: Float,
    onOpenLayers: () -> Unit,
    onOpenScenes: () -> Unit,
    onOpenBrowser: () -> Unit,
    onAddFeed: () -> Unit,
    onZoomSelected: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        AnimatedVisibility(
            visible = cameraAvailable && maxZoomRatio >= 1.9f,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = StudioGlass,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                    val options = buildList {
                        add(1f)
                        if (maxZoomRatio >= 2f) add(2f)
                        if (maxZoomRatio >= 3f) add(3f)
                    }
                    options.forEach { z ->
                        val active = abs(zoomRatio - z) < 0.2f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (active) ViewfinderCyan.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { onZoomSelected(z) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${z.toInt()}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ViewfinderCyan else Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StudioGlassHeavy,
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                BottomToolButton(
                    icon = Icons.Rounded.Layers,
                    label = if (layerCount > 0) "Layers ($layerCount)" else "Layers",
                    onClick = onOpenLayers,
                    testTag = "bottom_layers_button"
                )
                BottomToolButton(
                    icon = Icons.Rounded.Language,
                    label = "Browser",
                    onClick = onOpenBrowser,
                    tint = ViewfinderCyan,
                    testTag = "bottom_browser_button"
                )
                BottomToolButton(
                    icon = Icons.Rounded.Bookmarks,
                    label = "Scenes",
                    onClick = onOpenScenes,
                    testTag = "bottom_scenes_button"
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SignalRed,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onAddFeed)
                        .testTag("bottom_add_feed_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_feed),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(text = "Add", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun LabeledStudioSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = ViewfinderCyan, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.width(52.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan, inactiveTrackColor = StudioSurfaceHigh),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.width(44.dp))
    }
}

@Composable
fun StudioActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    selected: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ViewfinderCyan.copy(alpha = 0.2f) else StudioSurfaceHigh,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(
                width = 1.dp,
                color = if (selected) ViewfinderCyan else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) ViewfinderCyan else Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ViewfinderCyan else Color.White
            )
        }
    }
}
