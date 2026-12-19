package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AutoArrangeLayout
import com.example.model.CuratedStarterFeeds
import com.example.model.OverlayAspectRatio
import com.example.model.OverlayContentType
import com.example.model.OverlayGridMode
import com.example.model.RecentFeed
import com.example.model.StudioScene
import com.example.model.VideoOverlayItem
import com.example.model.ViewfinderSettings
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import com.example.util.BrowserUrlHelper
import com.example.util.YouTubeUrlParser
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFeedBottomSheet(
    recentFeeds: List<RecentFeed>,
    onDismiss: () -> Unit,
    onAddFeed: (url: String, title: String?, aspectRatio: OverlayAspectRatio) -> Boolean,
    onAddBrowserOverlay: (url: String, aspectRatio: OverlayAspectRatio) -> Boolean,
    onOpenFullBrowser: () -> Unit,
    onOpenNoteEditor: () -> Unit,
    onPickImageOverlay: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    var isBrowserMode by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf("") }
    var selectedAspect by remember { mutableStateOf(OverlayAspectRatio.LANDSCAPE_16_9) }
    var showError by remember { mutableStateOf(false) }

    val parsedPreview = remember(urlInput, isBrowserMode) {
        if (!isBrowserMode) YouTubeUrlParser.parse(urlInput) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.add_feed_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(Modifier.height(10.dp))

            // 4 Quick Overlay Type Launchers
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickTypeCard(
                    icon = Icons.Rounded.PlayArrow,
                    label = "YouTube",
                    accent = SignalRed,
                    selected = !isBrowserMode,
                    onClick = {
                        isBrowserMode = false
                        selectedAspect = OverlayAspectRatio.LANDSCAPE_16_9
                        showError = false
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickTypeCard(
                    icon = Icons.Rounded.Language,
                    label = "Web",
                    accent = ViewfinderCyan,
                    selected = isBrowserMode,
                    onClick = {
                        isBrowserMode = true
                        selectedAspect = OverlayAspectRatio.PORTRAIT_9_16
                        showError = false
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickTypeCard(
                    icon = Icons.Rounded.Description,
                    label = "Note",
                    accent = AmberHighlight,
                    selected = false,
                    onClick = onOpenNoteEditor,
                    modifier = Modifier.weight(1f)
                )
                QuickTypeCard(
                    icon = Icons.Rounded.Image,
                    label = "Image",
                    accent = Color(0xFF2EE59D),
                    selected = false,
                    onClick = onPickImageOverlay,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    showError = false
                },
                label = { Text(if (isBrowserMode) "Website URL or Search" else "YouTube Link or Video ID") },
                placeholder = {
                    Text(
                        if (isBrowserMode) stringResource(R.string.browser_url_hint)
                        else stringResource(R.string.add_feed_placeholder)
                    )
                },
                singleLine = true,
                isError = showError,
                supportingText = if (showError) {
                    {
                        Text(
                            if (isBrowserMode) stringResource(R.string.error_invalid_web_url)
                            else stringResource(R.string.error_invalid_youtube_url),
                            color = SignalRed
                        )
                    }
                } else null,
                trailingIcon = {
                    IconButton(onClick = {
                        val text = clipboard.getText()?.text.orEmpty()
                        if (text.isNotBlank()) {
                            urlInput = text.trim()
                            showError = false
                        }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.cd_paste_clipboard), tint = ViewfinderCyan)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ViewfinderCyan,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedLabelColor = ViewfinderCyan,
                    cursorColor = ViewfinderCyan
                ),
                modifier = Modifier.fillMaxWidth().testTag("add_feed_url_input")
            )

            if (!isBrowserMode) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Layer Name (optional)") },
                    placeholder = { Text("e.g. Dance tutorial, Recipe guide") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ViewfinderCyan,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedLabelColor = ViewfinderCyan,
                        cursorColor = ViewfinderCyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (parsedPreview != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceElevated)
                        .border(1.dp, ViewfinderCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(8.dp)
                ) {
                    AsyncImage(
                        model = YouTubeUrlParser.thumbnailUrl(parsedPreview.videoId),
                        contentDescription = "Preview thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(88.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(StudioObsidian)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Ready to overlay", style = MaterialTheme.typography.titleSmall, color = ViewfinderCyan)
                        Text("ID: ${parsedPreview.videoId}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Starting Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OverlayAspectRatio.entries.forEach { ratio ->
                    StudioActionChip(
                        label = ratio.label,
                        selected = selectedAspect == ratio,
                        onClick = { selectedAspect = ratio },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val ok = if (isBrowserMode) {
                            onAddBrowserOverlay(urlInput, selectedAspect)
                        } else {
                            onAddFeed(urlInput, labelInput.takeIf { it.isNotBlank() }, selectedAspect)
                        }
                        if (!ok) showError = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBrowserMode) ViewfinderCyan else SignalRed,
                        contentColor = if (isBrowserMode) StudioObsidian else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBrowserMode) "Pin Webpage" else "Add Video", style = MaterialTheme.typography.titleSmall)
                }
                if (isBrowserMode) {
                    OutlinedButton(
                        onClick = onOpenFullBrowser,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Browse", color = ViewfinderCyan)
                    }
                }
            }

            if (!isBrowserMode && recentFeeds.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text("Recent Feeds", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    recentFeeds.forEach { feed ->
                        Column(
                            modifier = Modifier
                                .width(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioSurfaceElevated)
                                .clickable { onAddFeed(feed.url, feed.title, selectedAspect) }
                                .padding(6.dp)
                        ) {
                            AsyncImage(
                                model = YouTubeUrlParser.thumbnailUrl(feed.videoId),
                                contentDescription = feed.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(StudioObsidian)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(feed.title, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = if (isBrowserMode) "Quick Sites" else "Quick-Launch Feeds",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))

            if (isBrowserMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        "YouTube" to "https://m.youtube.com",
                        "Wikipedia" to "https://en.m.wikipedia.org",
                        "Google" to "https://www.google.com",
                        "YT Live" to "https://m.youtube.com/results?search_query=live"
                    ).forEach { (name, url) ->
                        StudioActionChip(label = name, icon = Icons.Rounded.Language, onClick = { onAddBrowserOverlay(url, selectedAspect) })
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CuratedStarterFeeds.forEach { starter ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurfaceElevated)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                .clickable { onAddFeed(starter.videoId, starter.title, starter.defaultAspect) }
                                .padding(8.dp)
                        ) {
                            AsyncImage(
                                model = YouTubeUrlParser.thumbnailUrl(starter.videoId),
                                contentDescription = starter.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(84.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(StudioObsidian)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(starter.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(starter.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Icon(Icons.Rounded.Add, contentDescription = "Add starter feed", tint = ViewfinderCyan, modifier = Modifier.padding(end = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTypeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else StudioSurfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersBottomSheet(
    overlays: List<VideoOverlayItem>,
    selectedOverlayId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveStep: (String, Boolean) -> Unit,
    onBringToFront: (String) -> Unit,
    onSendToBack: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    onAutoArrange: (AutoArrangeLayout) -> Unit,
    onOpenSettings: () -> Unit,
    onAddNew: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sorted = remember(overlays) { overlays.sortedByDescending { it.zOrder } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.layers_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_open_settings), tint = ViewfinderCyan)
                    }
                    if (overlays.isNotEmpty()) {
                        OutlinedButton(onClick = onClearAll) { Text("Clear", color = SignalRed) }
                    }
                }
            }

            if (overlays.size >= 2) {
                Spacer(Modifier.height(8.dp))
                Text("Auto-Arrange Layout", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    AutoArrangeLayout.entries.forEach { layout ->
                        StudioActionChip(label = layout.label, onClick = { onAutoArrange(layout) })
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (sorted.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                ) {
                    Text("No active overlays yet.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAddNew, colors = ButtonDefaults.buttonColors(containerColor = SignalRed)) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Overlay")
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    itemsIndexed(sorted, key = { _, it -> it.id }) { idx, layer ->
                        val isSelected = layer.id == selectedOverlayId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) ViewfinderCyan.copy(alpha = 0.12f) else StudioSurfaceElevated)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ViewfinderCyan else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelect(layer.id)
                                    onDismiss()
                                }
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LayerPreviewThumb(layer = layer)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(layer.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${layer.contentType.label} • ${layer.aspectRatio.label} • α${(layer.opacity * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(onClick = { onToggleVisibility(layer.id) }) {
                                    Icon(
                                        if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = "Toggle visibility",
                                        tint = if (layer.isVisible) ViewfinderCyan else TextSecondary
                                    )
                                }
                                IconButton(onClick = { onToggleLock(layer.id) }) {
                                    Icon(
                                        if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = "Toggle lock",
                                        tint = if (layer.isLocked) AmberHighlight else TextSecondary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { onMoveStep(layer.id, true) }, enabled = idx > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move layer up", tint = if (idx > 0) Color.White else TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveStep(layer.id, false) }, enabled = idx < sorted.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move layer down", tint = if (idx < sorted.lastIndex) Color.White else TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onBringToFront(layer.id) }) {
                                    Icon(Icons.Rounded.FlipToFront, contentDescription = "Bring to front", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onSendToBack(layer.id) }) {
                                    Icon(Icons.Rounded.FlipToBack, contentDescription = "Send to back", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDuplicate(layer.id) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate layer", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRemove(layer.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", tint = SignalRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerPreviewThumb(layer: VideoOverlayItem) {
    when (layer.contentType) {
        OverlayContentType.YOUTUBE -> AsyncImage(
            model = YouTubeUrlParser.thumbnailUrl(layer.videoId),
            contentDescription = layer.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(64.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(StudioObsidian)
        )
        OverlayContentType.BROWSER -> Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(64.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(ViewfinderCyan.copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = ViewfinderCyan)
        }
        OverlayContentType.TEXT_NOTE -> Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(64.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(AmberHighlight.copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = AmberHighlight)
        }
        OverlayContentType.IMAGE -> Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(64.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2EE59D).copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF2EE59D))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenesBottomSheet(
    savedScenes: List<StudioScene>,
    canSaveCurrent: Boolean,
    onDismiss: () -> Unit,
    onSaveScene: (String) -> Boolean,
    onLoadScene: (StudioScene) -> Unit,
    onDeleteScene: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sceneName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(text = stringResource(R.string.presets_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Save multi-layer videos, browsers, notes, and image positions to reload anytime.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = sceneName,
                    onValueChange = { sceneName = it },
                    label = { Text("Scene Name") },
                    placeholder = { Text("e.g. Tutorial Setup") },
                    singleLine = true,
                    enabled = canSaveCurrent,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ViewfinderCyan, unfocusedBorderColor = OutlineSubtle, focusedLabelColor = ViewfinderCyan),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { if (onSaveScene(sceneName)) sceneName = "" },
                    enabled = canSaveCurrent && sceneName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ViewfinderCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save scene")
                }
            }
            if (!canSaveCurrent) {
                Spacer(Modifier.height(4.dp))
                Text("Add at least one overlay to save a scene.", style = MaterialTheme.typography.bodySmall, color = AmberHighlight)
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(Modifier.height(12.dp))
            if (savedScenes.isEmpty()) {
                Text("No saved scenes yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(vertical = 20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 300.dp)) {
                    itemsIndexed(savedScenes, key = { _, s -> s.id }) { _, scene ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurfaceElevated)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                .clickable { onLoadScene(scene) }
                                .padding(10.dp)
                        ) {
                            val firstLayer = scene.items.firstOrNull()
                            if (firstLayer != null) {
                                LayerPreviewThumb(layer = firstLayer)
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(scene.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("${scene.items.size} layer${if (scene.items.size == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteScene(scene.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete scene", tint = SignalRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: ViewfinderSettings,
    hasOverlays: Boolean,
    ghostActive: Boolean,
    ghostAlpha: Float,
    onDismiss: () -> Unit,
    onUpdateSettings: (ViewfinderSettings) -> Unit,
    onGhostAlphaChange: (Float) -> Unit,
    onClearGhost: () -> Unit,
    onClearAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(14.dp))

            Text("Viewfinder Grid Guide", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OverlayGridMode.entries.forEach { mode ->
                    StudioActionChip(
                        label = mode.label,
                        selected = settings.gridMode == mode,
                        onClick = { onUpdateSettings(settings.copy(gridMode = mode)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SettingsToggleRow(
                title = "Keep Screen On",
                subtitle = "Prevent display dimming during live shoots",
                checked = settings.keepScreenOn,
                onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOn = it)) }
            )
            SettingsToggleRow(
                title = "Auto-Restore Last Session",
                subtitle = "Reopen your overlays automatically on next launch",
                checked = settings.autoRestoreSession,
                onCheckedChange = { onUpdateSettings(settings.copy(autoRestoreSession = it)) }
            )
            SettingsToggleRow(
                title = "Snap to Center Guides",
                subtitle = "Magnetically align dragged overlays to center",
                checked = settings.snapToCenter,
                onCheckedChange = { onUpdateSettings(settings.copy(snapToCenter = it)) }
            )
            SettingsToggleRow(
                title = "Precision HUD Telemetry",
                subtitle = "Show type, size %, angle, and opacity readout",
                checked = settings.showCoordinates,
                onCheckedChange = { onUpdateSettings(settings.copy(showCoordinates = it)) }
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Default New Overlay Opacity", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text("${(settings.defaultOpacity * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = ViewfinderCyan)
            }
            Slider(
                value = settings.defaultOpacity,
                onValueChange = { onUpdateSettings(settings.copy(defaultOpacity = it)) },
                valueRange = 0.1f..1f,
                colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan, inactiveTrackColor = StudioSurfaceHigh)
            )

            if (ghostActive) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Ghost Freeze Frame Opacity", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text("${(ghostAlpha * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = ViewfinderCyan)
                }
                Slider(
                    value = ghostAlpha,
                    onValueChange = onGhostAlphaChange,
                    valueRange = 0.05f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan, inactiveTrackColor = StudioSurfaceHigh)
                )
                OutlinedButton(onClick = onClearGhost, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear Ghost Reference Frame", color = ViewfinderCyan)
                }
            }

            if (hasOverlays) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SignalRed)
                    Spacer(Modifier.width(6.dp))
                    Text("Clear All Active Overlays", color = SignalRed)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = StudioObsidian, checkedTrackColor = ViewfinderCyan)
        )
    }
}
