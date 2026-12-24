package com.beatverse.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beatverse.app.audio.AudioTelemetry
import com.beatverse.app.domain.model.*
import com.beatverse.app.ui.components.*
import com.beatverse.app.ui.theme.*
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun VisualMusicScreen(
    project: BeatProject, telemetry: AudioTelemetry, loopEnabled: Boolean, videoProgress: Float?,
    onBack: () -> Unit, onPlayPause: () -> Unit, onStop: () -> Unit, onToggleLoop: () -> Unit,
    onSelectStyle: (VisualizerStyle) -> Unit, onTriggerPad: (Int) -> Unit, onExportVideo: () -> Unit
) {
    val s = LocalStrings.current
    var phaseTick by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(telemetry.isPlaying, telemetry.currentStep, telemetry.amplitude) {
        phaseTick += if (telemetry.isPlaying) 0.25f + telemetry.amplitude * 0.4f else 0.05f
    }
    val particles = remember { List(36) { Triple(Random.nextFloat(), Random.nextFloat(), 3f + Random.nextFloat() * 7f) } }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SubScreenTopBar("Visual Music", onBack) }
            FilledTonalButton(onClick = onExportVideo, enabled = videoProgress == null) {
                Icon(Icons.Rounded.Movie, null, Modifier.size(16.dp), tint = NeonOrange)
                Spacer(Modifier.width(4.dp))
                Text(if (videoProgress != null) "%${(videoProgress * 100).toInt()}" else s.videoBtn, color = NeonOrange)
            }
        }
        if (videoProgress != null) {
            LinearProgressIndicator(progress = { videoProgress }, modifier = Modifier.fillMaxWidth(), color = NeonOrange)
        }
        TransportStrip(project.visualizerStyle.displayTitle(s.lang), project.bpm, telemetry.isPlaying, loopEnabled, onPlayPause, onStop, onToggleLoop)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VisualizerStyle.entries.forEach { style ->
                FilterChip(selected = project.visualizerStyle == style, onClick = { onSelectStyle(style) }, label = { Text(style.displayTitle(s.lang)) })
            }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
                if (project.visualizerStyle == VisualizerStyle.FREQUENCY_AURORA) {
                    Brush.verticalGradient(listOf(NeonPurple.copy(alpha = 0.25f + telemetry.bassEnergy * 0.6f), NeonBlue.copy(alpha = 0.2f + telemetry.highEnergy * 0.5f), BgDeep))
                } else Brush.verticalGradient(listOf(BgCard, BgDeep))
            )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height; val cx = w / 2f; val cy = h / 2f
                val amp = telemetry.amplitude; val bass = telemetry.bassEnergy
                when (project.visualizerStyle) {
                    VisualizerStyle.NEON_WAVES -> listOf(NeonCyan, NeonPurple, NeonOrange).forEachIndexed { idx, col ->
                        val path = Path(); val wa = (28f + amp * 130f) * (1f - idx * 0.2f)
                        for (x in 0..w.toInt() step 10) {
                            val y = cy + sin((x * 0.015f) + phaseTick + idx) * wa
                            if (x == 0) path.moveTo(x.toFloat(), y) else path.lineTo(x.toFloat(), y)
                        }
                        drawPath(path, col, style = Stroke(5f))
                    }
                    VisualizerStyle.GEOMETRIC_PULSE -> for (ring in 1..4) {
                        val r = (40f + ring * 38f) * (1f + bass * 0.45f)
                        rotate(phaseTick * 18f * if (ring % 2 == 0) 1f else -1f, Offset(cx, cy)) {
                            drawRect(if (ring % 2 == 0) NeonCyan else NeonPurple, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(4f))
                        }
                    }
                    VisualizerStyle.PARTICLE_STORM -> particles.forEachIndexed { idx, (px, py, rad) ->
                        val spread = 1f + amp * 0.8f
                        val x = ((px - 0.5f) * spread + 0.5f) * w
                        val y = ((py - 0.5f) * spread + 0.5f + sin(phaseTick + idx) * 0.04f) * h
                        val col = listOf(NeonCyan, NeonPurple, NeonOrange, NeonBlue)[idx % 4]
                        drawCircle(col.copy(alpha = 0.75f), rad * (1f + bass * 1.3f), Offset(x, y))
                    }
                    VisualizerStyle.FREQUENCY_AURORA -> {
                        val bars = 16; val barW = w / (bars * 1.4f)
                        for (b in 0 until bars) {
                            val level = if (b < 8) bass else telemetry.highEnergy
                            val bh = (24f + level * h * 0.55f) * (0.6f + 0.4f * sin(phaseTick + b))
                            val bx = (b + 0.5f) * (w / bars)
                            drawLine(if (b % 2 == 0) NeonCyan else NeonOrange, Offset(bx, h - 20f), Offset(bx, (h - 20f - bh).coerceAtLeast(20f)), barW)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(0 to "Kick", 1 to "Snare", 4 to "Bass", 6 to if (s.lang == AppLang.EN) "Lead" else "Melodi").forEach { (idx, label) ->
                Button(onClick = { onTriggerPad(idx) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = BgCard)) {
                    Text(label, color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CreativeStudioScreen(project: BeatProject, onBack: () -> Unit, onUpdateCover: (String, CoverDesign) -> Unit, onSaveProject: (String) -> Unit) {
    val s = LocalStrings.current
    var titleInput by remember(project.id, project.name, project.cover) { mutableStateOf(project.name) }
    var collectionInput by remember(project.id, project.name, project.cover) { mutableStateOf(project.cover.collection) }
    var styleIdx by remember(project.id, project.name, project.cover) { mutableIntStateOf(project.cover.styleIndex) }
    var paletteIdx by remember(project.id, project.name, project.cover) { mutableIntStateOf(project.cover.paletteIndex) }
    var emblemIdx by remember(project.id, project.name, project.cover) { mutableIntStateOf(project.cover.emblemIndex) }
    val previewCover = CoverDesign(titleInput.ifBlank { project.name }, collectionInput.ifBlank { "Collection" }, styleIdx, paletteIdx, emblemIdx)
    val palNames = if (s.lang == AppLang.EN) listOf("Purple", "Orange", "Cyan", "Pink") else listOf("Mor", "Turuncu", "Turkuaz", "Pembe")
    val styNames = if (s.lang == AppLang.EN) listOf("Rings", "Rays", "Cube") else listOf("Halkalar", "Işınlar", "Küp")
    val embNames = if (s.lang == AppLang.EN) listOf("Wave", "Vinyl", "Bolt", "Star") else listOf("Dalga", "Plak", "Şimşek", "Yıldız")

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SubScreenTopBar(s.studioTitle, onBack)
        Text(s.studioDesc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CoverArtCanvas(previewCover, Modifier.size(170.dp))
                Spacer(Modifier.height(8.dp))
                Text(previewCover.title, style = MaterialTheme.typography.titleLarge)
                Text("${previewCover.collection} • ${project.genre.title}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
            }
        }
        OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text(s.trackTitleHint) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = collectionInput, onValueChange = { collectionInput = it }, label = { Text(s.collectionHint) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        NeonCard {
            Text(s.paletteLabel, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { palNames.forEachIndexed { i, l -> FilterChip(paletteIdx == i, { paletteIdx = i }, { Text(l) }) } }
            Text(s.patternLabel, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { styNames.forEachIndexed { i, l -> FilterChip(styleIdx == i, { styleIdx = i }, { Text(l) }) } }
            Text(s.emblemLabel, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { embNames.forEachIndexed { i, l -> FilterChip(emblemIdx == i, { emblemIdx = i }, { Text(l) }) } }
        }
        Button(onClick = { onUpdateCover(titleInput, previewCover); onSaveProject(titleInput) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text(s.applySaveCover, fontWeight = FontWeight.Bold)
        }
    }
}
