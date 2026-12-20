package com.yugmora.go2gether.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppMode { RIDER, CAPTAIN }

val LocalAppMode = staticCompositionLocalOf { AppMode.RIDER }

object YugmoraSpacing {
    val CardRadius = 14.dp
    val PillRadius = 50.dp
    val ScreenPad  = 16.dp
    val CardPad    = 14.dp
    val GapSm      = 8.dp
    val GapMd      = 12.dp
}

private val LightColorScheme = lightColorScheme(
    primary = YugmoraColors.Primary,
    onPrimary = Color.White,
    primaryContainer = YugmoraColors.UnselectedTier,
    onPrimaryContainer = YugmoraColors.PrimaryActive,
    secondary = YugmoraColors.Secondary,
    onSecondary = Color.White,
    background = YugmoraColors.Background,
    onBackground = YugmoraColors.Heading,
    surface = YugmoraColors.CardBackground,
    onSurface = YugmoraColors.Heading,
    surfaceVariant = YugmoraColors.SecondaryBg,
    onSurfaceVariant = YugmoraColors.BodyText,
    outline = YugmoraColors.Border,
    error = YugmoraColors.CancelButton,
    onError = Color.White
)

// Auto-dark dusk mode for Captain handlebar mounts (keeps exact brand accents)
private val CaptainDarkColorScheme = darkColorScheme(
    primary = YugmoraColors.Focus,
    onPrimary = YugmoraColors.DarkNavy,
    primaryContainer = YugmoraColors.PrimaryActive,
    onPrimaryContainer = Color.White,
    secondary = YugmoraColors.Secondary,
    onSecondary = Color.White,
    background = YugmoraColors.DarkNavy,
    onBackground = Color.White,
    surface = Color(0xFF1E293B),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF334155),
    error = YugmoraColors.CancelButton,
    onError = Color.White
)

private val RiderTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = YugmoraColors.Heading),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = YugmoraColors.Heading),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = YugmoraColors.BodyText),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = YugmoraColors.SecondaryText)
)

// Oversized 24sp–36sp bold scale for glanceable Captain handlebar UI
private val CaptainTypography = Typography(
    headlineLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun YugmoraTheme(
    mode: AppMode = AppMode.RIDER,
    useDarkForCaptain: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (mode == AppMode.CAPTAIN && useDarkForCaptain) {
        CaptainDarkColorScheme
    } else {
        LightColorScheme
    }
    val typography = if (mode == AppMode.CAPTAIN) CaptainTypography else RiderTypography

    CompositionLocalProvider(LocalAppMode provides mode) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content
        )
    }
}