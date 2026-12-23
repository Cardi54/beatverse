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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.beatverse.app.audio.AudioTelemetry
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.domain.model.*
import com.beatverse.app.ui.components.NeonCard
import com.beatverse.app.ui.components.TransportStrip
import com.beatverse.app.ui.theme.*

@Composable
fun MusicPlaygroundScreen(
    project: BeatProject, telemetry: AudioTelemetry, loopEnabled: Boolean, selectedPresets: Map<String, String>,
    onPlayPause: () -> Unit, onStop: () -> Unit, onToggleLoop: () -> Unit,
    onApplyPreset: (PlaygroundPreset) -> Unit, onToggleLayerMute: (String) -> Unit, onSaveProject: (String) -> Unit
) {
    val palette = LocalBeatVersePalette.current
    val s = LocalStrings.current
    val layers = listOf(
        Triple("Davul", if (s.lang == AppLang.EN) "Drums" else "Davul", NeonOrange to listOf(InstrumentRole.KICK, InstrumentRole.SNARE, InstrumentRole.HI_HAT, InstrumentRole.CLAP)),
        Triple("Bass", "Bass", NeonPurple to listOf(InstrumentRole.BASS)),
        Triple("Melodi", if (s.lang == AppLang.EN) "Melody" else "Melodi", NeonCyan to listOf(InstrumentRole.SYNTH, InstrumentRole.PLUCK)),
        Triple("Atmosfer", if (s.lang == AppLang.EN) "Atmosphere" else "Atmosfer", NeonBlue to listOf(InstrumentRole.FX))
    )
    val pulseRadius by animateFloatAsState(if (telemetry.isPlaying) 1f + telemetry.amplitude * 0.4f else 1f, label = "pg")

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TransportStrip("Playground • ${project.name}", project.bpm, telemetry.isPlaying, loopEnabled, onPlayPause, onStop, onToggleLoop)
        NeonCard(glowColor = palette.accent) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        layers.forEachIndexed { idx, (_, _, pair) ->
                            val (color, roles) = pair
                            if (project.tracks.any { it.role in roles && !it.muted && it.steps.any { st -> st } }) {
                                drawCircle(color.copy(alpha = 0.85f), radius = (16f + idx * 10f) * pulseRadius, center = c, style = Stroke(5f))
                            }
                        }
                    }
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(s.mixLayersTitle, style = MaterialTheme.typography.titleLarge)
                    Text(s.mixLayersSub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onSaveProject(project.name) }) { Icon(Icons.Rounded.Save, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s.saveBtn) }
                }
            }
        }
        layers.forEach { (keyCategory, displayCategory, pair) ->
            val (color, roles) = pair
            val presets = PresetLibrary.playgroundPresets.filter { it.layerCategory == keyCategory }
            val active = project.tracks.any { it.role in roles && !it.muted }
            NeonCard(glowColor = if (active) color else TextSecondary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(if (active) color else TextSecondary))
                        Spacer(Modifier.width(8.dp))
                        Text("$displayCategory ${s.layerSuffix}", style = MaterialTheme.typography.titleMedium, color = if (active) TextPrimary else TextSecondary)
                    }
                    Switch(checked = active, onCheckedChange = { onToggleLayerMute(keyCategory) })
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = selectedPresets[keyCategory] == preset.id, onClick = { onApplyPreset(preset) }, label = { Text(preset.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = color.copy(alpha = 0.25f), selectedLabelColor = color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MusicLibraryScreen(onPreviewPatch: (SoundPatch) -> Unit, onAssignPatch: (SoundPatch) -> Unit, onLoadGenreTemplate: (MusicGenre) -> Unit) {
    val s = LocalStrings.current
    var selectedGenre by remember { mutableStateOf(MusicGenre.HIP_HOP) }
    val patches = remember(selectedGenre) { PresetLibrary.patchesForGenre(selectedGenre) }
    val accent = Color(selectedGenre.accentHex)

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.libraryTitle, style = MaterialTheme.typography.headlineMedium)
        Text(s.librarySub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MusicGenre.entries.forEach { genre ->
                val col = Color(genre.accentHex)
                FilterChip(selected = genre == selectedGenre, onClick = { selectedGenre = genre }, label = { Text(genre.title) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = col.copy(alpha = 0.25f), selectedLabelColor = col))
            }
        }
        NeonCard(glowColor = accent, onClick = { onLoadGenreTemplate(selectedGenre) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("${selectedGenre.title} ${s.starterPack}", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text("${selectedGenre.defaultBpm} BPM • ${s.starterPackSub}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Icon(Icons.Rounded.Bolt, null, tint = accent)
            }
        }
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            patches.forEach { patch ->
                NeonCard(glowColor = accent) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(patch.name, style = MaterialTheme.typography.titleMedium)
                            Text("${patch.role.displayLabel(s.lang)} • ${patch.baseFreq.toInt()} Hz • CC0 DSP", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = { onPreviewPatch(patch) }) { Icon(Icons.Rounded.VolumeUp, "Preview", tint = accent) }
                            FilledTonalButton(onClick = { onAssignPatch(patch) }) { Text(s.useBtn) }
                        }
                    }
                }
            }
        }
    }
}
