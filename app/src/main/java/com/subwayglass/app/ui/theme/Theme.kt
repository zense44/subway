package com.subwayglass.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.subwayglass.app.data.SubwayLine

/** 지하철 HUD 다크 팔레트 (메모 글래스와 같은 계열의 흑요석 톤 + 노선색 악센트). */
object HudColors {
    val Ground = Color(0xFF0B0E12)
    val Elev = Color(0xFF12171E)
    val Glass = Color(0x0BFFFFFF)
    val Border = Color(0x1CFFFFFF)
    val BorderStrong = Color(0x38FFFFFF)
    val Text = Color(0xFFF3F6FA)
    val TextDim = Color(0xFF9AA5B4)
    val TextMuted = Color(0xFF6C7787)

    val Green = Color(0xFF49E5A0)
    val GreenBg = Color(0x2149E5A0)
    val Amber = Color(0xFFF4BE63)
    val AmberBg = Color(0x21F4BE63)
    val Sky = Color(0xFF6CC8FF)
    val SkyBg = Color(0x216CC8FF)
    val Silver = Color(0xFFC2CCD9)
    val SilverBg = Color(0x1FC2CCD9)

    val Danger = Color(0xFFFF6B72)
    val DangerBg = Color(0x21FF6B72)
    val Orange = Color(0xFFFF9F43)
    val TabActive = Color(0xFF1C232D)
    val Ink = Color(0xFF062115)
}

fun lineColor(line: SubwayLine): Color = Color(line.colorArgb)

private val SubwayGlassColorScheme = darkColorScheme(
    primary = HudColors.Green,
    onPrimary = HudColors.Ink,
    secondary = HudColors.Amber,
    background = HudColors.Ground,
    onBackground = HudColors.Text,
    surface = HudColors.Elev,
    onSurface = HudColors.Text,
    surfaceVariant = HudColors.Elev,
    onSurfaceVariant = HudColors.TextDim,
    error = HudColors.Danger,
    onError = HudColors.Ink,
)

@Composable
fun SubwayGlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SubwayGlassColorScheme,
        typography = Typography(),
        content = content,
    )
}
