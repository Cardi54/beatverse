package com.beatverse.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatverse.app.data.PresetLibrary
import com.beatverse.app.data.local.UserProfileState
import com.beatverse.app.domain.model.BeatProject
import com.beatverse.app.ui.components.CoverArtCanvas
import com.beatverse.app.ui.components.NeonCard
import com.beatverse.app.ui.components.SubScreenTopBar
import com.beatverse.app.ui.theme.*

@Composable
fun MyProjectsScreen(
    projects: List<BeatProject>, videoProgress: Float?,
    onEditProject: (BeatProject) -> Unit, onDuplicateProject: (BeatProject) -> Unit,
    onDeleteProject: (BeatProject) -> Unit, onExportWav: (BeatProject) -> Unit,
    onExportVideo: (BeatProject) -> Unit, onShareCard: (BeatProject) -> Unit, onSaveActiveProject: () -> Unit
) {
    val palette = LocalBeatVersePalette.current
    val s = LocalStrings.current
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(s.projectsTitle, style = MaterialTheme.typography.headlineMedium)
                Text("${projects.size} ${s.savedCountSuffix}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            FilledTonalButton(onClick = onSaveActiveProject) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(s.saveActiveBtn)
            }
        }
        if (videoProgress != null) {
            LinearProgressIndicator(progress = { videoProgress }, modifier = Modifier.fillMaxWidth(), color = NeonOrange)
        }
        if (projects.isEmpty()) {
            NeonCard(Modifier.fillMaxWidth()) {
                Text(s.noProjectsTitle, style = MaterialTheme.typography.titleMedium)
                Text(s.noProjectsSub, color = TextSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(projects, key = { it.id }) { proj ->
                    NeonCard(glowColor = Color(proj.genre.accentHex)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoverArtCanvas(proj.cover, Modifier.size(64.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleMedium)
                                Text("${proj.genre.title} • ${proj.bpm} BPM • ${proj.cover.collection}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteProject(proj) }) { Icon(Icons.Rounded.DeleteOutline, "Del", tint = NeonOrange) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onEditProject(proj) }) { Text(s.editBtn, fontSize = 12.sp) }
                            TextButton(onClick = { onDuplicateProject(proj) }) { Text(s.duplicateBtn, fontSize = 12.sp) }
                            TextButton(onClick = { onExportWav(proj) }) { Text("WAV", color = palette.accent, fontSize = 12.sp) }
                            TextButton(onClick = { onShareCard(proj) }) { Text(s.cardBtn, color = palette.secondary, fontSize = 12.sp) }
                            TextButton(onClick = { onExportVideo(proj) }, enabled = videoProgress == null) { Text(s.videoBtn, color = NeonOrange, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(profile: UserProfileState, onBack: () -> Unit, onSelectTheme: (String) -> Unit, onSaveSettings: (String, Boolean, Boolean, AppLang) -> Unit) {
    val palette = LocalBeatVersePalette.current
    val s = LocalStrings.current
    var nameInput by remember(profile.producerName) { mutableStateOf(profile.producerName) }
    var lowLatency by remember(profile.lowLatencyAudio) { mutableStateOf(profile.lowLatencyAudio) }
    var haptic by remember(profile.hapticFeedback) { mutableStateOf(profile.hapticFeedback) }
    var selectedLang by remember(profile.appLang) { mutableStateOf(profile.appLang) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SubScreenTopBar(s.profileTitle, onBack)
        NeonCard(glowColor = NeonOrange) { Text(s.proGiftTitle, style = MaterialTheme.typography.titleMedium, color = NeonOrange); Spacer(Modifier.height(4.dp)); Text(s.proGiftSub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
        NeonCard(glowColor = NeonOrange) { Text(s.proGiftTitle, style = MaterialTheme.typography.titleMedium, color = NeonOrange); Spacer(Modifier.height(4.dp)); Text(s.proGiftSub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
        NeonCard(glowColor = palette.primary) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(profile.producerName, style = MaterialTheme.typography.titleLarge)
                    Text("${s.level} ${profile.level} ${s.producerLabel} • ${s.totalXp} ${profile.xp} XP", color = palette.accent, style = MaterialTheme.typography.labelMedium)
                }
                Icon(Icons.Rounded.MilitaryTech, null, tint = NeonOrange, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { profile.xpInCurrentLevel / 200f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = palette.accent, trackColor = BgDeep)
            Text("${s.nextLevelXp} ${200 - profile.xpInCurrentLevel} XP", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Text(s.dailyQuestsTitle, style = MaterialTheme.typography.titleLarge)
        profile.quests.forEach { q ->
            NeonCard(glowColor = if (q.completed) palette.accent else NeonOrange) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(q.title, style = MaterialTheme.typography.titleMedium)
                        Text(q.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (q.completed) s.doneTag else "+${q.xpReward} XP", color = if (q.completed) palette.accent else NeonOrange, fontWeight = FontWeight.Bold)
                        Text("${q.progress}/${q.targetCount}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Text(s.badgesTitle, style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            profile.badges.forEach { badge ->
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (badge.unlocked) palette.primary.copy(alpha = 0.25f) else BgCard)
                    .border(1.dp, if (badge.unlocked) palette.accent else TextSecondary.copy(alpha = 0.2f), RoundedCornerShape(14.dp)).padding(10.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (badge.unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock, null, tint = if (badge.unlocked) palette.accent else TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(badge.title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
        Text(s.themesTitle, style = MaterialTheme.typography.titleLarge)
        PresetLibrary.unlockableThemes.forEach { theme ->
            val unlocked = profile.level >= theme.requiredLevel; val selected = profile.selectedThemeId == theme.id
            NeonCard(glowColor = Color(theme.primaryHex), onClick = { if (unlocked) onSelectTheme(theme.id) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Color(theme.primaryHex)))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(theme.name, style = MaterialTheme.typography.titleMedium)
                            Text(if (unlocked) s.themeOpen else "${s.themeUnlockPrefix} ${theme.requiredLevel}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                    if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = palette.accent) else if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = TextSecondary)
                }
            }
        }
        Text(s.settingsTitle, style = MaterialTheme.typography.titleLarge)
        NeonCard {
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text(s.producerNameHint) }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text(s.languageLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLang.entries.forEach { lang ->
                    FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang; onSaveSettings(nameInput, lowLatency, haptic, lang) }, label = { Text(lang.label) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.lowLatencyLabel); Switch(checked = lowLatency, onCheckedChange = { lowLatency = it })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.hapticLabel); Switch(checked = haptic, onCheckedChange = { haptic = it })
            }
            Button(onClick = { onSaveSettings(nameInput, lowLatency, haptic, selectedLang) }, modifier = Modifier.fillMaxWidth()) { Text(s.saveSettingsBtn) }
        }
        NeonCard(glowColor = palette.accent) {
            Text(s.licenseTitle, style = MaterialTheme.typography.titleMedium, color = palette.accent)
            Spacer(Modifier.height(4.dp))
            Text(s.licenseBody, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}
