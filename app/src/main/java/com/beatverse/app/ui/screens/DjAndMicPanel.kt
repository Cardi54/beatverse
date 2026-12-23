package com.beatverse.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.beatverse.app.ui.theme.*

@Composable
fun DjAndMicPanel(
    micReady: List<Boolean>,
    micPitch: List<Float>,
    recordingSlot: Int?,
    onUpdateDjFx: (Boolean, Float, Float, Boolean) -> Unit,
    onToggleMicRecord: (Int) -> Unit,
    onTriggerMicPad: (Int) -> Unit,
    onSetMicPitch: (Int, Float) -> Unit
) {
    val s = LocalStrings.current
    val palette = LocalBeatVersePalette.current
    val context = LocalContext.current

    var djActive by remember { mutableStateOf(false) }
    var djX by remember { mutableFloatStateOf(0.5f) }
    var djY by remember { mutableFloatStateOf(0f) }
    var tapeStopHeld by remember { mutableStateOf(false) }
    var selectedMicSlot by remember { mutableIntStateOf(0) }
    var pendingSlot by remember { mutableStateOf<Int?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val slot = pendingSlot; pendingSlot = null
        if (granted && slot != null) onToggleMicRecord(slot)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.djPadTitle, style = MaterialTheme.typography.titleMedium, color = palette.accent)
        Text(s.djPadSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.radialGradient(listOf(if (djActive) NeonPurple.copy(alpha = 0.4f) else BgCard, BgDeep)))
                .border(1.5.dp, if (djActive) NeonCyan else palette.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .pointerInput(tapeStopHeld) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.pressed) {
                                change.consume()
                                val x = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val y = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                djActive = true; djX = x; djY = y
                                onUpdateDjFx(true, x, y, tapeStopHeld)
                            } else if (djActive) {
                                djActive = false; djX = 0.5f; djY = 0f
                                onUpdateDjFx(false, 0.5f, 0f, tapeStopHeld)
                            }
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(TextSecondary.copy(alpha = 0.25f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2f)
                drawLine(TextSecondary.copy(alpha = 0.25f), Offset(0f, size.height * 0.45f), Offset(size.width, size.height * 0.45f), 2f)
                val px = djX * size.width
                val py = (1f - djY) * size.height
                drawCircle(if (djActive) NeonCyan else palette.primary, radius = if (djActive) 28f else 14f, center = Offset(px, py))
            }
            Text("LPF", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
            Text("HPF", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp))
            Text("STUTTER 1/16", fontSize = 11.sp, color = NeonOrange, modifier = Modifier.align(Alignment.TopCenter).padding(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (tapeStopHeld) NeonOrange else BgCard)
                .border(1.5.dp, NeonOrange, RoundedCornerShape(14.dp))
                .pointerInput(djActive, djX, djY) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.pressed) {
                                change.consume()
                                if (!tapeStopHeld) { tapeStopHeld = true; onUpdateDjFx(djActive, djX, djY, true) }
                            } else if (tapeStopHeld) {
                                tapeStopHeld = false; onUpdateDjFx(djActive, djX, djY, false)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(s.tapeStopBtn, fontWeight = FontWeight.Black, color = if (tapeStopHeld) BgDeep else NeonOrange, fontSize = 13.sp)
        }

        HorizontalDivider(color = TextSecondary.copy(alpha = 0.2f))
        Text(s.micTitle, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
        Text(s.micSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            for (slot in 0 until 4) {
                val ready = micReady.getOrElse(slot) { false }
                val isRec = recordingSlot == slot
                val isSel = selectedMicSlot == slot
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isRec) Color.Red.copy(alpha = 0.28f) else if (ready) NeonCyan.copy(alpha = 0.18f) else BgCard)
                        .border(1.5.dp, if (isRec) Color.Red else if (isSel) NeonCyan else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .clickable { selectedMicSlot = slot; if (ready) onTriggerMicPad(slot) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Mic ${slot + 1}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(if (ready) "READY" else s.micEmpty, fontSize = 10.sp, color = if (ready) NeonCyan else TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(
                        onClick = {
                            selectedMicSlot = slot
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                onToggleMicRecord(slot)
                            } else {
                                pendingSlot = slot
                                permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(if (isRec) Icons.Rounded.Stop else Icons.Rounded.Mic, null, Modifier.size(14.dp), tint = if (isRec) Color.Red else NeonOrange)
                        Spacer(Modifier.width(3.dp))
                        Text(if (isRec) s.micStop else s.micRecord, fontSize = 10.sp)
                    }
                }
            }
        }

        val curPitch = micPitch.getOrElse(selectedMicSlot) { 1f }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("${s.micPitch} (Mic ${selectedMicSlot + 1}): ${String.format("%.2fx", curPitch)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(155.dp))
            Slider(value = curPitch, onValueChange = { onSetMicPitch(selectedMicSlot, it) }, valueRange = 0.6f..1.6f, modifier = Modifier.weight(1f))
        }
    }
}
