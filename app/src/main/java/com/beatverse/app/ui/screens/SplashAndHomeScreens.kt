package com.beatverse.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatverse.app.data.local.UserProfileState
import com.beatverse.app.domain.model.BeatProject
import com.beatverse.app.domain.model.MusicGenre
import com.beatverse.app.ui.components.CoverArtCanvas
import com.beatverse.app.ui.components.NeonCard
import com.beatverse.app.ui.navigation.Screen
import com.beatverse.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val s = LocalStrings.current
    val pulse = rememberInfiniteTransition(label = "splash")
    val scale by pulse.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "scale")
    LaunchedEffect(Unit) { delay(950); onFinished() }
    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgDeep, Color(0xFF150E2E), BgDeep))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(250.dp)) {
            drawCircle(NeonPurple.copy(alpha = 0.25f), radius = size.minDimension * 0.48f * scale, style = Stroke(4f))
            drawCircle(NeonCyan.copy(alpha = 0.35f), radius = size.minDimension * 0.34f / scale, style = Stroke(3f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(84.dp).scale(scale).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonPurple, NeonBlue, NeonCyan))),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(44.dp)) }
            Spacer(Modifier.height(16.dp))
            Text("BEATVERSE", fontSize = 32.sp, fontWeight = FontWeight.Black, color = TextPrimary, letterSpacing = 3.sp)
            Text(s.splashSub, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
        }
    }
}

@Composable
fun LanguageSelectScreen(currentLang: AppLang, onSelectAndContinue: (AppLang) -> Unit) {
    var chosen by remember { mutableStateOf(currentLang) }
    val s = if (chosen == AppLang.EN) EnStrings else TrStrings
    Column(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgDeep, Color(0xFF14112B), BgDeep))).padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Language, null, tint = NeonCyan, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(14.dp))
        Text(s.chooseLangTitle, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(s.chooseLangSub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(28.dp))
        AppLang.entries.forEach { lang ->
            val selected = chosen == lang
            NeonCard(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                glowColor = if (selected) NeonCyan else TextSecondary.copy(alpha = 0.3f),
                onClick = { chosen = lang }
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.TR) "🇹🇷  Türkçe" else "🇬🇧  English", style = MaterialTheme.typography.titleLarge)
                    if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = NeonCyan)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { onSelectAndContinue(chosen) }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text(s.continueBtn, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun HomeScreen(
    profile: UserProfileState, recentProjects: List<BeatProject>,
    onNavigate: (Screen) -> Unit, onLoadGenre: (MusicGenre) -> Unit, onOpenProject: (BeatProject) -> Unit
) {
    val palette = LocalBeatVersePalette.current
    val s = LocalStrings.current
    val nextQuest = profile.quests.firstOrNull { !it.completed } ?: profile.quests.first()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("${s.hello}, ${profile.producerName}", style = MaterialTheme.typography.headlineMedium)
                Text("${s.level} ${profile.level} • ${profile.xp} XP", color = palette.accent, style = MaterialTheme.typography.labelMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = { onNavigate(Screen.VISUAL_MUSIC) }) { Icon(Icons.Rounded.AutoAwesome, "Visual", tint = palette.accent) }
                FilledTonalIconButton(onClick = { onNavigate(Screen.CREATIVE_STUDIO) }) { Icon(Icons.Rounded.Palette, "Studio", tint = NeonOrange) }
                FilledTonalIconButton(onClick = { onNavigate(Screen.PROFILE) }) { Icon(Icons.Rounded.Person, "Profile", tint = palette.primary) }
            }
        }
        NeonCard(glowColor = NeonOrange, onClick = { onNavigate(Screen.PROFILE) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = NeonOrange, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${s.dailyQuestTag} (+${nextQuest.xpReward} XP)", style = MaterialTheme.typography.labelMedium, color = NeonOrange)
                        Text(nextQuest.title, style = MaterialTheme.typography.titleMedium)
                        Text(nextQuest.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Text("${nextQuest.progress}/${nextQuest.targetCount}", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        }
        Text(s.enterStudio, style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            NeonCard(Modifier.weight(1f), glowColor = palette.primary, onClick = { onNavigate(Screen.BEAT_MAKER) }) {
                Icon(Icons.Rounded.GridView, null, tint = palette.primary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("Beat Maker", style = MaterialTheme.typography.titleMedium)
                Text(s.beatMakerSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            NeonCard(Modifier.weight(1f), glowColor = palette.accent, onClick = { onNavigate(Screen.PLAYGROUND) }) {
                Icon(Icons.Rounded.Layers, null, tint = palette.accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("Playground", style = MaterialTheme.typography.titleMedium)
                Text(s.playgroundSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            NeonCard(Modifier.weight(1f), glowColor = palette.secondary, onClick = { onNavigate(Screen.VISUAL_MUSIC) }) {
                Icon(Icons.Rounded.Waves, null, tint = palette.secondary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("Visual Music", style = MaterialTheme.typography.titleMedium)
                Text(s.visualSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            NeonCard(Modifier.weight(1f), glowColor = NeonOrange, onClick = { onNavigate(Screen.CREATIVE_STUDIO) }) {
                Icon(Icons.Rounded.Brush, null, tint = NeonOrange, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("Creative Studio", style = MaterialTheme.typography.titleMedium)
                Text(s.studioSub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
        Text(s.quickGenres, style = MaterialTheme.typography.titleLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MusicGenre.entries.forEach { genre ->
                val col = Color(genre.accentHex)
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(col.copy(alpha = 0.18f))
                        .clickable { onLoadGenre(genre); onNavigate(Screen.BEAT_MAKER) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(genre.title, fontWeight = FontWeight.Bold, color = col)
                        Text("${genre.defaultBpm} BPM", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        }
        if (recentProjects.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.recentWorks, style = MaterialTheme.typography.titleLarge)
                Text(s.seeAll, color = palette.accent, modifier = Modifier.clickable { onNavigate(Screen.MY_PROJECTS) })
            }
            recentProjects.take(3).forEach { proj ->
                NeonCard(onClick = { onOpenProject(proj); onNavigate(Screen.BEAT_MAKER) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoverArtCanvas(proj.cover, Modifier.size(54.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleMedium)
                            Text("${proj.genre.title} • ${proj.bpm} BPM", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                        Icon(Icons.Rounded.PlayCircle, null, tint = palette.accent, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}
