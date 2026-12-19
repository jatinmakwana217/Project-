package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.VideoOverlayItem
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import kotlin.math.roundToInt

@Composable
fun TextNoteOverlayContent(
    item: VideoOverlayItem,
    modifier: Modifier = Modifier
) {
    val bgColor = StudioObsidian.copy(alpha = item.noteBgAlpha.coerceIn(0f, 1f))
    val textColor = Color(item.noteTextColorHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            if (item.title.isNotBlank()) {
                Text(
                    text = item.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ViewfinderCyan,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = item.noteText.ifBlank { "Tap Edit to write script or notes…" },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = item.noteFontSizeSp.sp,
                    lineHeight = (item.noteFontSizeSp * 1.35f).sp
                ),
                color = textColor
            )
        }
    }
}

@Composable
fun ImageTraceOverlayContent(
    item: VideoOverlayItem,
    modifier: Modifier = Modifier
) {
    val parsedUri = remember(item.imageUri) {
        runCatching { Uri.parse(item.imageUri) }.getOrNull()
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        if (parsedUri != null) {
            AsyncImage(
                model = parsedUri,
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "Image unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditNoteBottomSheet(
    existingNote: VideoOverlayItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, text: String, fontSizeSp: Float, bgAlpha: Float, textColorHex: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingNote?.id) { mutableStateOf(existingNote?.title ?: "Teleprompter") }
    var text by remember(existingNote?.id) { mutableStateOf(existingNote?.noteText ?: "") }
    var fontSizeSp by remember(existingNote?.id) { mutableFloatStateOf(existingNote?.noteFontSizeSp ?: 18f) }
    var bgAlpha by remember(existingNote?.id) { mutableFloatStateOf(existingNote?.noteBgAlpha ?: 0.72f) }
    var textColorHex by remember(existingNote?.id) { mutableLongStateOf(existingNote?.noteTextColorHex ?: 0xFFF4F6FA) }

    val colorChoices = listOf(
        0xFFF4F6FA to "White",
        0xFF00E5FF to "Cyan",
        0xFFFFD60A to "Amber",
        0xFF2EE59D to "Mint",
        0xFFFF3B4E to "Red"
    )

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
                text = stringResource(R.string.note_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Note Header") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ViewfinderCyan,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedLabelColor = ViewfinderCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Script, reminders, or checklist") },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ViewfinderCyan,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedLabelColor = ViewfinderCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_editor_text_input")
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Font Size", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text("${fontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelMedium, color = ViewfinderCyan)
            }
            Slider(
                value = fontSizeSp,
                onValueChange = { fontSizeSp = it },
                valueRange = 12f..32f,
                colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan, inactiveTrackColor = StudioSurfaceHigh)
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Card Backdrop Opacity", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text("${(bgAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = ViewfinderCyan)
            }
            Slider(
                value = bgAlpha,
                onValueChange = { bgAlpha = it },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = ViewfinderCyan, activeTrackColor = ViewfinderCyan, inactiveTrackColor = StudioSurfaceHigh)
            )
            Spacer(Modifier.height(6.dp))
            Text("Text Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                colorChoices.forEach { (hex, label) ->
                    val selected = textColorHex == hex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape
                            )
                            .clickable { textColorHex = hex }
                    ) {}
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onSave(title, text, fontSizeSp, bgAlpha, textColorHex) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ViewfinderCyan, contentColor = StudioObsidian),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("note_editor_save_button")
            ) {
                Text(if (existingNote != null) "Update Note" else "Place Note on Camera", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
