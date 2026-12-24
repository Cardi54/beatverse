package com.beatverse.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.BeatProject
import com.beatverse.app.domain.model.ScaleMode
import com.beatverse.app.ui.components.TransportStrip
import com.beatverse.app.ui.theme.*
import kotlinx.coroutines.delay

private enum class BeatMakerTab { PAD_4X4, MATRIX_8X8, PIANO_CHORDS, DJ_MIC }

@Composable
fun BeatMakerScreen(
    project: BeatProject, isPlaying: Boolean, currentStep: Int, activePatternIndex: Int,
    loopEnabled: Boolean, overdubRecord: Boolean, hapticEnabled: Boolean, canUndo: Boolean,
    micReady: List<Boolean>, micPitch: List<Float>, recordingSlot: Int?,
    onPlayPause: () -> Unit, onStop: () -> Unit, onToggleLoop: () -> Unit, onToggleOverdub: () -> Unit, onUndo: () -> Unit,
    onSelectPattern: (Int) -> Unit, onToggleSongChain: () -> Unit, onSelectScaleMode: (ScaleMode) -> Unit, onBpmChange: (Int) -> Unit,
    onTapTempo: () -> Unit, onGenerateGroove: () -> Unit, onSwingChange: (Int) -> Unit, onEchoChange: (Float) -> Unit,
    onSidechainChange: (Float) -> Unit, onTapeWarmthChange: (Float) -> Unit,
    onUpdateDjFx: (Boolean, Float, Float, Boolean) -> Unit,
    onToggleMicRecord: (Int) -> Unit, onTriggerMicPad: (Int) -> Unit, onSetMicPitch: (Int, Float) -> Unit,
    onTrackVolumeChange: (Int, Float) -> Unit, onCycleTrackPatch: (Int) -> Unit,
    onTriggerPad: (Int, String?) -> Unit, onTriggerChordOrNote: (Int) -> Unit, onToggleMelodyStep: (Int, Int) -> Unit,
    onToggleStep: (Int, Int) -> Unit, onToggleMute: (Int) -> Unit, onToggleSolo: (Int) -> Unit, onClearAll: () -> Unit, onSaveProject: (String) -> Unit
) {
    val palette = LocalBeatVersePalette.current
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(BeatMakerTab.PAD_4X4) }
    var secondPageSteps by remember { mutableStateOf(false) }
    var selectedScalePad by remember { mutableIntStateOf(0) }
    var showMixer by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var projectNameInput by remember(project.name) { mutableStateOf(project.name) }
    val padColors = remember { listOf(NeonPurple, NeonBlue, NeonCyan, NeonOrange, Color(0xFFF15BB5), Color(0xFF00BBF9), Color(0xFFFFBE0B), Color(0xFF06D6A0)) }
    val scaleLabels = remember(s.lang) { scalePadLabels(s.lang) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TransportStrip("${project.name} [${project.activePattern.label}]", project.bpm, isPlaying, loopEnabled, onPlayPause, onStop, onToggleLoop)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                project.patterns.forEachIndexed { idx, pat ->
                    val isSel = project.activePatternIndex == idx; val isPlay = isPlaying && activePatternIndex == idx
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (isSel) palette.primary else BgCard)
                        .border(if (isPlay) 2.dp else 1.dp, if (isPlay) palette.accent else palette.primary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .clickable { onSelectPattern(idx) }.padding(horizontal = 14.dp, vertical = 7.dp)) { Text(pat.label, fontWeight = FontWeight.Black, color = Color.White) }
                }
            }
            FilterChip(selected = project.songChainMode, onClick = onToggleSongChain, label = { Text(s.songChain) },
                leadingIcon = { Icon(Icons.Rounded.AllInclusive, null, Modifier.size(16.dp)) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                FilterChip(selected = activeTab == BeatMakerTab.PAD_4X4, onClick = { activeTab = BeatMakerTab.PAD_4X4 }, label = { Text(s.tab4x4, fontSize = 11.sp) })
                FilterChip(selected = activeTab == BeatMakerTab.MATRIX_8X8, onClick = { activeTab = BeatMakerTab.MATRIX_8X8 }, label = { Text(s.tab8x8, fontSize = 11.sp) })
                FilterChip(selected = activeTab == BeatMakerTab.PIANO_CHORDS, onClick = { activeTab = BeatMakerTab.PIANO_CHORDS }, label = { Text(s.tabPiano, fontSize = 11.sp) })
                FilterChip(selected = activeTab == BeatMakerTab.DJ_MIC, onClick = { activeTab = BeatMakerTab.DJ_MIC }, label = { Text(s.tabDjMic, fontSize = 11.sp) })
            }
            Row {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.Rounded.Undo, "Undo", tint = if (canUndo) palette.accent else TextSecondary.copy(alpha = 0.3f))
                }
                IconButton(onClick = onClearAll) { Icon(Icons.Rounded.DeleteSweep, "Clear", tint = TextSecondary) }
                IconButton(onClick = { showSaveDialog = true }) { Icon(Icons.Rounded.Save, "Save", tint = palette.accent) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BgCard).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${project.bpm} BPM", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(66.dp))
            Slider(value = project.bpm.toFloat(), onValueChange = { onBpmChange(it.toInt()) }, valueRange = 60f..180f, modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.primary))
            IconButton(onClick = onToggleOverdub) { Icon(Icons.Rounded.FiberManualRecord, "Rec", tint = if (overdubRecord) Color.Red else TextSecondary) }
            IconButton(onClick = { showMixer = !showMixer }) { Icon(Icons.Rounded.Tune, "Mix", tint = if (showMixer) palette.accent else TextSecondary) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onTapTempo, modifier = Modifier.weight(1f)) { Text(s.tapTempo) }
            FilledTonalButton(onClick = onGenerateGroove, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(s.inspireMe)
            }
        }
        if (showMixer) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BgCard).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${s.swingLabel}: %${project.swingPercent}", style = MaterialTheme.typography.labelMedium)
                Slider(value = project.swingPercent.toFloat(), onValueChange = { onSwingChange(it.toInt()) }, valueRange = 0f..45f)
                Text("${s.echoLabel}: %${(project.echoMix * 100).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = project.echoMix, onValueChange = onEchoChange, valueRange = 0f..0.6f)
                Text("${s.sidechainLabel}: %${(project.sidechainPump * 100).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = project.sidechainPump, onValueChange = onSidechainChange, valueRange = 0f..1f)
                Text("${s.tapeWarmthLabel}: %${(project.tapeWarmth * 100).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = project.tapeWarmth, onValueChange = onTapeWarmthChange, valueRange = 0f..1f)
                HorizontalDivider(color = TextSecondary.copy(alpha = 0.2f))
                project.tracks.forEachIndexed { idx, track ->
                    val patch = remember(track.patchId) { PresetLibrary.findPatch(track.patchId) }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.width(92.dp).clickable { onCycleTrackPatch(idx) }) {
                            Text(track.role.displayLabel(s.lang), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.accent)
                            Text(patch.name, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
                        }
                        Slider(value = track.volume, onValueChange = { onTrackVolumeChange(idx, it) }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                        Text("S", fontWeight = FontWeight.Black, fontSize = 12.sp, color = if (track.solo) NeonCyan else TextSecondary,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (track.solo) NeonCyan.copy(alpha = 0.2f) else BgDeep)
                                .clickable { onToggleSolo(idx) }.padding(horizontal = 8.dp, vertical = 4.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("M", fontWeight = FontWeight.Black, fontSize = 12.sp, color = if (track.muted) NeonOrange else TextSecondary,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (track.muted) NeonOrange.copy(alpha = 0.2f) else BgDeep)
                                .clickable { onToggleMute(idx) }.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
        when (activeTab) {
            BeatMakerTab.PAD_4X4 -> {
                val all16 = remember(project.genre) { PresetLibrary.patchesForGenre(project.genre).take(16) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 4) {
                                val idx = row * 4 + col; val patch = all16[idx]; val color = padColors[idx % padColors.size]
                                var pressed by remember { mutableStateOf(false) }
                                val animScale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "pad")
                                LaunchedEffect(pressed) { if (pressed) { delay(90); pressed = false } }
                                Box(modifier = Modifier.weight(1f).aspectRatio(1.15f).scale(animScale).clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(color.copy(alpha = if (pressed) 0.85f else 0.35f), BgCard)))
                                    .border(1.5.dp, color.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        pressed = true; if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTriggerPad(project.tracks.indexOfFirst { it.role == patch.role }.coerceAtLeast(0), patch.id)
                                    }.padding(6.dp), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(patch.role.shortCode, fontWeight = FontWeight.Black, color = color, fontSize = 14.sp)
                                        Text(patch.name.substringAfter(" "), fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                Text("${s.sequencerTitle} (${project.activePattern.label})", style = MaterialTheme.typography.titleMedium)
                project.tracks.forEachIndexed { tIdx, track ->
                    val col = padColors[tIdx % padColors.size]
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(track.role.displayLabel(s.lang), style = MaterialTheme.typography.labelMedium, color = if (track.muted) TextSecondary else col)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("SOLO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (track.solo) NeonCyan else TextSecondary, modifier = Modifier.clickable { onToggleSolo(tIdx) })
                                Text(if (track.muted) s.mutedTag else s.activeTag, fontSize = 11.sp, color = if (track.muted) NeonOrange else palette.accent, modifier = Modifier.clickable { onToggleMute(tIdx) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                            track.steps.forEachIndexed { sIdx, active ->
                                val isCur = isPlaying && currentStep == sIdx
                                Box(modifier = Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (active) col else if (sIdx % 4 == 0) BgCard else BgSurface)
                                    .border(if (isCur) 1.5.dp else 0.5.dp, if (isCur) Color.White else col.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                    .clickable { onToggleStep(tIdx, sIdx) })
                            }
                        }
                    }
                }
            }
            BeatMakerTab.MATRIX_8X8 -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.matrixTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !secondPageSteps, onClick = { secondPageSteps = false }, label = { Text("1-8") })
                        FilterChip(selected = secondPageSteps, onClick = { secondPageSteps = true }, label = { Text("9-16") })
                    }
                }
                val stepOffset = if (secondPageSteps) 8 else 0
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    project.tracks.forEachIndexed { tIdx, track ->
                        val col = padColors[tIdx % padColors.size]
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(track.role.shortCode, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = col, modifier = Modifier.width(34.dp).clickable { onTriggerPad(tIdx, null) })
                            for (c in 0 until 8) {
                                val sIdx = stepOffset + c; val active = track.steps[sIdx]; val isCur = isPlaying && currentStep == sIdx
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(if (active) col else BgCard)
                                    .border(if (isCur) 2.dp else 1.dp, if (isCur) Color.White else col.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .clickable { if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleStep(tIdx, sIdx) })
                            }
                        }
                    }
                }
            }
            BeatMakerTab.PIANO_CHORDS -> {
                Text("${project.genre.title} • ${s.pianoSub}", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = project.scaleMode == mode,
                            onClick = { onSelectScaleMode(mode) },
                            label = { Text(if (s.lang == AppLang.EN) mode.enName else mode.trName, fontSize = 11.sp) }
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until 3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 4) {
                                val idx = r * 4 + c; val col = if (idx < 4) NeonPurple else NeonCyan; val sel = selectedScalePad == idx
                                Box(modifier = Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) col.copy(alpha = 0.45f) else BgCard)
                                    .border(1.5.dp, col.copy(alpha = if (sel) 1f else 0.4f), RoundedCornerShape(14.dp))
                                    .clickable { selectedScalePad = idx; if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onTriggerChordOrNote(idx) },
                                    contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(if (idx < 4) s.chordTag else s.noteTag, fontSize = 10.sp, color = col, fontWeight = FontWeight.Bold)
                                        Text(scaleLabels[idx], fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Text("${s.melodyStrip} (${s.selectedTag}: ${scaleLabels[selectedScalePad]})", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    project.activePattern.melodySteps.forEachIndexed { sIdx, v ->
                        val isCur = isPlaying && currentStep == sIdx
                        Box(modifier = Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(6.dp))
                            .background(when { v in 0..3 -> NeonPurple; v >= 4 -> NeonCyan; else -> BgCard })
                            .border(if (isCur) 2.dp else 0.5.dp, if (isCur) Color.White else palette.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .clickable { onToggleMelodyStep(sIdx, selectedScalePad) }, contentAlignment = Alignment.Center) {
                            if (v >= 0) Text(if (v < 4) "A${v + 1}" else "${v - 3}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BgDeep)
                        }
                    }
                }
            }
            BeatMakerTab.DJ_MIC -> DjAndMicPanel(micReady, micPitch, recordingSlot, onUpdateDjFx, onToggleMicRecord, onTriggerMicPad, onSetMicPitch)
        }
    }
    if (showSaveDialog) {
        AlertDialog(onDismissRequest = { showSaveDialog = false }, title = { Text(s.saveProjectTitle) },
            text = { OutlinedTextField(value = projectNameInput, onValueChange = { projectNameInput = it }, label = { Text(s.trackNameHint) }, singleLine = true) },
            confirmButton = { Button(onClick = { onSaveProject(projectNameInput); showSaveDialog = false }) { Text(s.saveBtn) } },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text(s.cancelBtn) } })
    }
}
