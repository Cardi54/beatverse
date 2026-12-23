package com.beatverse.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatverse.app.domain.model.UnlockableTheme

val BgDeep = Color(0xFF090A10)
val BgSurface = Color(0xFF121524)
val BgCard = Color(0xFF191D32)
val NeonPurple = Color(0xFF9D4EDD)
val NeonBlue = Color(0xFF3A86FF)
val NeonCyan = Color(0xFF00F5D4)
val NeonOrange = Color(0xFFFF6D00)
val TextPrimary = Color(0xFFF5F7FF)
val TextSecondary = Color(0xFF9BA3C2)

data class BeatVersePalette(
    val primary: Color = NeonPurple, val secondary: Color = NeonBlue,
    val accent: Color = NeonCyan, val warm: Color = NeonOrange
)

val LocalBeatVersePalette = staticCompositionLocalOf { BeatVersePalette() }

private val BeatVerseShapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp))
private val BeatVerseTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun BeatVerseTheme(
    activeTheme: UnlockableTheme? = null,
    lang: AppLang = AppLang.TR,
    content: @Composable () -> Unit
) {
    val palette = if (activeTheme != null) {
        BeatVersePalette(Color(activeTheme.primaryHex), Color(activeTheme.secondaryHex), Color(activeTheme.accentHex), NeonOrange)
    } else BeatVersePalette()
    val colorScheme = darkColorScheme(
        primary = palette.primary, secondary = palette.secondary, tertiary = palette.accent,
        background = BgDeep, surface = BgSurface, surfaceVariant = BgCard,
        onBackground = TextPrimary, onSurface = TextPrimary, onSurfaceVariant = TextSecondary
    )
    val strings = if (lang == AppLang.EN) EnStrings else TrStrings
    CompositionLocalProvider(LocalBeatVersePalette provides palette, LocalStrings provides strings) {
        MaterialTheme(colorScheme = colorScheme, shapes = BeatVerseShapes, typography = BeatVerseTypography, content = content)
    }
}
