package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayCommand
import com.example.model.OverlayContentType
import com.example.model.OverlayFrameStyle
import com.example.model.OverlayGridMode
import com.example.model.OverlayPlaybackStatus
import com.example.model.OverlayTintFilter
import com.example.model.VideoOverlayItem
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioGlassHeavy
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.ViewfinderCyan
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DraggableVideoOverlay(
    item: VideoOverlayItem,
    layerIndex: Int,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    isSelected: Boolean,
    isCleanPreview: Boolean,
    showCoordinates: Boolean,
    onSelect: () -> Unit,
    onTransformStart: () -> Unit,
    onTransformDelta: (deltaXFraction: Float, deltaYFraction: Float, scaleFactor: Float, deltaRotation: Float) -> Unit,
    onTransformEnd: () -> Unit,
    onResizeDelta: (scaleFactor: Float) -> Unit,
    onRotateDelta: (deltaDegrees: Float) -> Unit,
    onToggleLock: () -> Unit,
    onToggleInteractive: () -> Unit,
    onEditNote: () -> Unit,
    onOpenInFullBrowser: (String) -> Unit,
    onBrowserStateChanged: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onSendCommand: (OverlayCommand) -> Unit,
    onRemove: () -> Unit,
    onStatusChanged: (OverlayPlaybackStatus, Int?) -> Unit
) {
    if (!item.isVisible || canvasWidthPx <= 0f || canvasHeightPx <= 0f) return

    val density = LocalDensity.current
    val currentItem by rememberUpdatedState(item)
    val currentCanvasW by rememberUpdatedState(canvasWidthPx)
    val currentCanvasH by rememberUpdatedState(canvasHeightPx)
    var gestureUndoRecorded by remember(item.id) { mutableStateOf(false) }

    val overlayWidthPx = (canvasWidthPx * item.widthFraction).coerceAtLeast(140f)
    val overlayHeightPx = (overlayWidthPx / item.aspectRatio.ratio).coerceAtLeast(90f)
    val overlayWidthDp = with(density) { overlayWidthPx.toDp() }
    val overlayHeightDp = with(density) { overlayHeightPx.toDp() }

    val frameShape: Shape = when (item.frameStyle) {
        OverlayFrameStyle.CIRCLE_MASK -> CircleShape
        OverlayFrameStyle.BORDERLESS -> RoundedCornerShape(item.cornerRadiusDp.coerceAtMost(6f).dp)
        else -> RoundedCornerShape(item.cornerRadiusDp.dp)
    }

    val frameBorderColor = when {
        isSelected && !isCleanPreview && item.isLocked -> AmberHighlight
        isSelected && !isCleanPreview -> ViewfinderCyan
        item.frameStyle == OverlayFrameStyle.NEON_CYAN -> ViewfinderCyan.copy(alpha = 0.85f)
        item.frameStyle == OverlayFrameStyle.SIGNAL_RED -> SignalRed.copy(alpha = 0.9f)
        item.frameStyle == OverlayFrameStyle.SHADOW_CARD -> Color.White.copy(alpha = 0.35f)
        else -> Color.Transparent
    }

    val frameBorderWidth = when {
        isSelected && !isCleanPreview -> 2.dp
        item.frameStyle == OverlayFrameStyle.NEON_CYAN -> 2.dp
        item.frameStyle == OverlayFrameStyle.SIGNAL_RED -> 2.dp
        item.frameStyle == OverlayFrameStyle.SHADOW_CARD -> 1.dp
        else -> 0.dp
    }

    val tintScrimColor = when (item.tintFilter) {
        OverlayTintFilter.NONE -> Color.Transparent
        OverlayTintFilter.DARKEN -> Color.Black.copy(alpha = 0.36f)
        OverlayTintFilter.CYAN_BLUEPRINT -> ViewfinderCyan.copy(alpha = 0.22f)
        OverlayTintFilter.WARM_AMBER -> AmberHighlight.copy(alpha = 0.20f)
        OverlayTintFilter.MONO -> Color(0x5522262E)
    }

    val translationX = item.offsetXFraction * canvasWidthPx
    val translationY = item.offsetYFraction * canvasHeightPx

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(overlayWidthDp)
                .height(overlayHeightDp)
                .graphicsLayer {
                    this.translationX = translationX
                    this.translationY = translationY
                    this.rotationZ = item.rotationDegrees
                    this.transformOrigin = TransformOrigin.Center
                }
        ) {
            val elevationDp = if (item.frameStyle == OverlayFrameStyle.SHADOW_CARD || item.frameStyle == OverlayFrameStyle.ROUNDED) 14.dp else 0.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = elevationDp, shape = frameShape, clip = false)
                    .graphicsLayer {
                        alpha = item.opacity
                        scaleX = if (item.flipHorizontal) -1f else 1f
                        scaleY = if (item.flipVertical) -1f else 1f
                    }
                    .clip(frameShape)
                    .border(width = frameBorderWidth, color = frameBorderColor, shape = frameShape)
            ) {
                when (item.contentType) {
                    OverlayContentType.YOUTUBE -> YouTubeOverlayPlayer(
                        item = item,
                        onStatusChanged = onStatusChanged,
                        onOpenInBrowser = onOpenInFullBrowser,
                        onRetry = { onSendCommand(OverlayCommand.Reload) },
                        modifier = Modifier.fillMaxSize()
                    )
                    OverlayContentType.BROWSER -> BrowserOverlayView(
                        item = item,
                        onBrowserStateChanged = onBrowserStateChanged,
                        modifier = Modifier.fillMaxSize()
                    )
                    OverlayContentType.TEXT_NOTE -> TextNoteOverlayContent(
                        item = item,
                        modifier = Modifier.fillMaxSize()
                    )
                    OverlayContentType.IMAGE -> ImageTraceOverlayContent(
                        item = item,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Optional Tint / Dim Scrim Filter
                if (tintScrimColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tintScrimColor)
                    )
                }
            }

            // Transparent gesture shield when in Drag/Transform mode
            if (!item.isInteractive && !isCleanPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("overlay_gesture_shield_${item.id}")
                        .pointerInput(item.id, item.isLocked) {
                            detectTapGestures(
                                onTap = { onSelect() },
                                onDoubleTap = {
                                    if (currentItem.contentType == OverlayContentType.TEXT_NOTE) {
                                        onEditNote()
                                    } else {
                                        onToggleInteractive()
                                    }
                                }
                            )
                        }
                        .pointerInput(item.id, item.isLocked) {
                            if (!currentItem.isLocked) {
                                detectTransformGestures(panZoomLock = false) { _, pan, zoom, rotation ->
                                    if (!gestureUndoRecorded) {
                                        gestureUndoRecorded = true
                                        onTransformStart()
                                    }
                                    onSelect()
                                    val rad = Math.toRadians(currentItem.rotationDegrees.toDouble())
                                    val cosA = cos(rad).toFloat()
                                    val sinA = sin(rad).toFloat()
                                    val screenDx = pan.x * cosA - pan.y * sinA
                                    val screenDy = pan.x * sinA + pan.y * cosA
                                    onTransformDelta(
                                        screenDx / currentCanvasW,
                                        screenDy / currentCanvasH,
                                        zoom,
                                        rotation
                                    )
                                }
                            }
                        }
                        .pointerInput(item.id, item.isLocked) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.all { !it.pressed }) {
                                        if (gestureUndoRecorded) gestureUndoRecorded = false
                                        onTransformEnd()
                                    }
                                }
                            }
                        }
                )
            }

            // Selection chrome: Top floating action pill + Resize & Rotate handles
            if (isSelected && !isCleanPreview) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StudioGlassHeavy,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, with(density) { (-52).dp.roundToPx() }) }
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                        .pointerInput(item.id, item.isLocked) {
                            if (!currentItem.isLocked) {
                                detectDragGestures(
                                    onDragStart = {
                                        onSelect()
                                        onTransformStart()
                                    },
                                    onDragEnd = { onTransformEnd() },
                                    onDragCancel = { onTransformEnd() }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val rad = Math.toRadians(currentItem.rotationDegrees.toDouble())
                                    val cosA = cos(rad).toFloat()
                                    val sinA = sin(rad).toFloat()
                                    val screenDx = dragAmount.x * cosA - dragAmount.y * sinA
                                    val screenDy = dragAmount.x * sinA + dragAmount.y * cosA
                                    onTransformDelta(screenDx / currentCanvasW, screenDy / currentCanvasH, 1f, 0f)
                                }
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = stringResource(R.string.cd_move_handle),
                            tint = if (item.isLocked) AmberHighlight else ViewfinderCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        item.contentType == OverlayContentType.YOUTUBE && item.playbackStatus == OverlayPlaybackStatus.PLAYING -> EmeraldLive
                                        item.contentType == OverlayContentType.YOUTUBE && item.playbackStatus == OverlayPlaybackStatus.ERROR -> SignalRed
                                        item.contentType == OverlayContentType.BROWSER -> ViewfinderCyan
                                        else -> EmeraldLive
                                    }
                                )
                        )
                        Text(
                            text = "#$layerIndex ${item.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 2.dp)
                        )

                        // Context-specific quick button
                        when (item.contentType) {
                            OverlayContentType.YOUTUBE -> {
                                IconButton(onClick = onToggleInteractive) {
                                    Icon(
                                        imageVector = if (item.isInteractive) Icons.Rounded.TouchApp else Icons.Rounded.PanTool,
                                        contentDescription = if (item.isInteractive) "Switch to move mode" else "Interact with player",
                                        tint = if (item.isInteractive) ViewfinderCyan else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onSendCommand(OverlayCommand.SetMuted(!item.isMuted)) }) {
                                    Icon(
                                        imageVector = if (item.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (item.isMuted) "Unmute video" else "Mute video",
                                        tint = if (item.isMuted) Color.White.copy(alpha = 0.7f) else ViewfinderCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            OverlayContentType.BROWSER -> {
                                IconButton(onClick = onToggleInteractive) {
                                    Icon(
                                        imageVector = if (item.isInteractive) Icons.Rounded.TouchApp else Icons.Rounded.PanTool,
                                        contentDescription = if (item.isInteractive) "Switch to move mode" else "Browse interactively",
                                        tint = if (item.isInteractive) ViewfinderCyan else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onOpenInFullBrowser(item.sourceUrl) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = "Expand in full browser",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            OverlayContentType.TEXT_NOTE -> {
                                IconButton(onClick = onEditNote) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit note text",
                                        tint = ViewfinderCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            OverlayContentType.IMAGE -> Unit
                        }

                        IconButton(onClick = onToggleLock) {
                            Icon(
                                imageVector = if (item.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (item.isLocked) "Unlock overlay" else "Lock overlay",
                                tint = if (item.isLocked) AmberHighlight else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove overlay",
                                tint = SignalRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom-Right 1-Finger Resize Handle (48dp touch target)
                if (!item.isLocked) {
                    val resizeCd = stringResource(R.string.cd_resize_handle)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 18.dp, y = 18.dp)
                            .size(48.dp)
                            .semantics { contentDescription = resizeCd }
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        onSelect()
                                        onTransformStart()
                                    },
                                    onDragEnd = { onTransformEnd() },
                                    onDragCancel = { onTransformEnd() }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val delta = (dragAmount.x + dragAmount.y * 0.5f) / currentCanvasW
                                    val scale = (currentItem.widthFraction + delta).coerceIn(0.22f, 1.45f) / currentItem.widthFraction
                                    onResizeDelta(scale)
                                }
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(ViewfinderCyan)
                                .border(2.dp, StudioObsidian, CircleShape)
                        ) {
                            Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = StudioObsidian, modifier = Modifier.size(15.dp))
                        }
                    }

                    // Bottom-Left 1-Finger Rotate Handle (48dp touch target)
                    val rotateCd = stringResource(R.string.cd_rotate_handle)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-18).dp, y = 18.dp)
                            .size(48.dp)
                            .semantics { contentDescription = rotateCd }
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        onSelect()
                                        onTransformStart()
                                    },
                                    onDragEnd = { onTransformEnd() },
                                    onDragCancel = { onTransformEnd() }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val deltaDeg = (dragAmount.x - dragAmount.y) * 0.35f
                                    onRotateDelta(deltaDeg)
                                }
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(StudioGlassHeavy)
                                .border(1.5.dp, ViewfinderCyan, CircleShape)
                        ) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = null, tint = ViewfinderCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Precision coordinate telemetry chip
                if (showCoordinates) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioGlassHeavy,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 26.dp)
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    ) {
                        val sizePct = (item.widthFraction * 100f).roundToInt()
                        val alphaPct = (item.opacity * 100f).roundToInt()
                        val deg = item.rotationDegrees.roundToInt()
                        Text(
                            text = "${item.contentType.label}  •  $sizePct%  •  ${deg}°  •  α$alphaPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = ViewfinderCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ViewfinderGuidesOverlay(
    gridMode: OverlayGridMode,
    snapHorizontalActive: Boolean,
    snapVerticalActive: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val guideColor = Color.White.copy(alpha = 0.22f)
        val stroke = 1.dp.toPx()

        when (gridMode) {
            OverlayGridMode.OFF -> Unit
            OverlayGridMode.RULE_OF_THIRDS -> {
                drawLine(guideColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
                drawLine(guideColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), stroke)
                drawLine(guideColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
                drawLine(guideColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), stroke)
            }
            OverlayGridMode.GOLDEN -> {
                val g1 = 0.382f
                val g2 = 0.618f
                drawLine(guideColor, Offset(w * g1, 0f), Offset(w * g1, h), stroke)
                drawLine(guideColor, Offset(w * g2, 0f), Offset(w * g2, h), stroke)
                drawLine(guideColor, Offset(0f, h * g1), Offset(w, h * g1), stroke)
                drawLine(guideColor, Offset(0f, h * g2), Offset(w, h * g2), stroke)
            }
            OverlayGridMode.CROSSHAIR -> {
                val len = 26.dp.toPx()
                val cx = w / 2f
                val cy = h / 2f
                drawLine(guideColor, Offset(cx - len, cy), Offset(cx + len, cy), 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(guideColor, Offset(cx, cy - len), Offset(cx, cy + len), 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(guideColor, radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(stroke))
            }
        }

        val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        if (snapVerticalActive) {
            drawLine(ViewfinderCyan.copy(alpha = 0.9f), Offset(w / 2f, 0f), Offset(w / 2f, h), 1.5.dp.toPx(), pathEffect = dash)
        }
        if (snapHorizontalActive) {
            drawLine(ViewfinderCyan.copy(alpha = 0.9f), Offset(0f, h / 2f), Offset(w, h / 2f), 1.5.dp.toPx(), pathEffect = dash)
        }
    }
}
