package com.beatverse.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beatverse.app.domain.model.CoverDesign
import com.beatverse.app.ui.navigation.Screen
import com.beatverse.app.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    glowColor: Color = LocalBeatVersePalette.current.primary,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Brush.linearGradient(listOf(BgCard, BgSurface.copy(alpha = 0.95f))))
        .border(1.dp, glowColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
        .let { if (onClick != null) it.clickable { onClick() } else it }
        .padding(14.dp)
    Column(modifier = base, content = content)
}

@Composable
fun TransportStrip(
    title: String, bpm: Int, isPlaying: Boolean, loopEnabled: Boolean,
    onPlayPause: () -> Unit, onStop: () -> Unit, onToggleLoop: () -> Unit
) {
    val palette = LocalBeatVersePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BgCard)
            .border(1.dp, palette.primary.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$bpm BPM • ${if (isPlaying) "Çalıyor" else "Hazır"}", style = MaterialTheme.typography.labelMedium, color = palette.accent)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = onToggleLoop) {
                Icon(Icons.Rounded.Repeat, "Loop", tint = if (loopEnabled) palette.accent else TextSecondary)
            }
            IconButton(onClick = onStop) { Icon(Icons.Rounded.Stop, "Durdur", tint = TextPrimary) }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                    .clickable { onPlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat", tint = Color.White)
            }
        }
    }
}

@Composable
fun CoverArtCanvas(cover: CoverDesign, modifier: Modifier = Modifier) {
    val palettes = listOf(
        listOf(Color(0xFF9D4EDD), Color(0xFF3A86FF), Color(0xFF00F5D4)),
        listOf(Color(0xFFFF6D00), Color(0xFFE63946), Color(0xFFFFBE0B)),
        listOf(Color(0xFF00F5D4), Color(0xFF0077B6), Color(0xFF7209B7)),
        listOf(Color(0xFFF72585), Color(0xFF4CC9F0), Color(0xFF3A0CA3))
    )
    val cols = palettes[cover.paletteIndex % palettes.size]
    Box(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(cols)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.36f
            when (cover.styleIndex % 3) {
                0 -> for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.25f), radius = r * k * 0.38f, center = c, style = Stroke(3f))
                1 -> for (i in 0 until 8) {
                    val ang = (i * 45.0) * Math.PI / 180.0
                    drawLine(Color.White.copy(alpha = 0.35f), c, Offset(c.x + (cos(ang) * r * 1.2f).toFloat(), c.y + (sin(ang) * r * 1.2f).toFloat()), strokeWidth = 3f)
                }
                else -> {
                    drawRect(Color.White.copy(alpha = 0.2f), topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2), style = Stroke(4f))
                    drawCircle(Color.Black.copy(alpha = 0.25f), radius = r * 0.55f, center = c)
                }
            }
        }
        val emblem = when (cover.emblemIndex % 4) {
            0 -> Icons.Rounded.GraphicEq; 1 -> Icons.Rounded.Album; 2 -> Icons.Rounded.Bolt; else -> Icons.Rounded.AutoAwesome
        }
        Icon(emblem, null, tint = Color.White, modifier = Modifier.size(34.dp))
    }
}

@Composable
fun BeatVerseBottomBar(currentRoute: String?, onNavigate: (Screen) -> Unit) {
    val items = listOf(
        Triple(Screen.HOME, "Keşfet", Icons.Rounded.Home),
        Triple(Screen.BEAT_MAKER, "Beat", Icons.Rounded.GridView),
        Triple(Screen.PLAYGROUND, "Oyun", Icons.Rounded.Layers),
        Triple(Screen.LIBRARY, "Sesler", Icons.Rounded.LibraryMusic),
        Triple(Screen.MY_PROJECTS, "Projeler", Icons.Rounded.Folder)
    )
    NavigationBar(containerColor = BgSurface) {
        items.forEach { (screen, label, icon) ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(screen) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = LocalBeatVersePalette.current.accent,
                    selectedTextColor = LocalBeatVersePalette.current.accent,
                    indicatorColor = LocalBeatVersePalette.current.primary.copy(alpha = 0.22f),
                    unselectedIconColor = TextSecondary, unselectedTextColor = TextSecondary
                )
            )
        }
    }
}
