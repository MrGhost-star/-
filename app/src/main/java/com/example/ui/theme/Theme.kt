package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class SukkariExtendedColors(
    val inRange: Color,
    val low: Color,
    val urgentLow: Color,
    val high: Color,
    val urgentHigh: Color,
    val stale: Color,
    val gold: Color,
    val goldContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color,
    val brandGreen: Color,
    val navy: Color,
    val warningBanner: Color,
    val successContainer: Color,
    val warningContainer: Color,
    val dangerContainer: Color,
    // Fresh Health layered surface tokens
    val heroMid: Color = BotanicalGreenMid,
    val mintCard: Color = FreshMint,
    val apricotCard: Color = SoftApricotSurface,
    val sandCard: Color = SandSurfaceAlt,
    val sageCard: Color = SoftSageMistSurface,
    val apricotAccent: Color = HighlightApricot,
    val apricotText: Color = GlucoseHigh,
    val heroText: Color = Color(0xFFF7F4EC),
    val heroSubText: Color = Color(0xFFD2E5DC),
)

private val LightExtendedColors = SukkariExtendedColors(
    inRange = GlucoseInRange,
    low = GlucoseLow,
    urgentLow = GlucoseUrgentLow,
    high = GlucoseHigh,
    urgentHigh = GlucoseUrgentHigh,
    stale = GlucoseStale,
    gold = HighlightApricot,
    goldContainer = SoftApricotSurface,
    heroStart = DeepForestGreen,
    heroMid = BotanicalGreenMid,
    heroEnd = SecondaryGreen,
    cardBorder = WarmBorder,
    brandGreen = SecondaryGreen,
    navy = CharcoalGreenText,
    warningBanner = HighlightApricot,
    successContainer = FreshMint,
    warningContainer = SoftApricotSurface,
    dangerContainer = DangerContainerLight,
    mintCard = FreshMint,
    apricotCard = SoftApricotSurface,
    sandCard = SandSurfaceAlt,
    sageCard = SoftSageMistSurface,
    apricotAccent = HighlightApricot,
    apricotText = GlucoseHigh,
    heroText = Color(0xFFF9F6EF),
    heroSubText = Color(0xFFD3E7DC),
)

private val DarkExtendedColors = SukkariExtendedColors(
    inRange = GlucoseInRangeDark,
    low = GlucoseLowDark,
    urgentLow = GlucoseUrgentLowDark,
    high = GlucoseHighDark,
    urgentHigh = GlucoseUrgentHighDark,
    stale = GlucoseStaleDark,
    gold = GlucoseHighDark,
    goldContainer = DarkApricotTint,
    heroStart = Color(0xFF102E26),
    heroMid = Color(0xFF174035),
    heroEnd = Color(0xFF1F5443),
    cardBorder = DarkForestOutline,
    brandGreen = SukkariGreenDark,
    navy = DarkTextPrimary,
    warningBanner = GlucoseHighDark,
    successContainer = DarkMintTint,
    warningContainer = DarkApricotTint,
    dangerContainer = Color(0xFF3E211E),
    mintCard = DarkMintTint,
    apricotCard = DarkApricotTint,
    sandCard = DarkSandTint,
    sageCard = DarkForestSurfaceAlt,
    apricotAccent = GlucoseHighDark,
    apricotText = GlucoseHighDark,
    heroText = Color(0xFFF4F2EB),
    heroSubText = Color(0xFFBBD6CA),
)

val LocalSukkariColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColors = lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = Color(0xFFF9F6EF),
    primaryContainer = FreshMint,
    onPrimaryContainer = DeepForestGreen,
    secondary = SecondaryGreen,
    onSecondary = Color(0xFFF9F6EF),
    secondaryContainer = FreshMint,
    onSecondaryContainer = DeepForestGreen,
    tertiary = HighlightApricot,
    onTertiary = DeepForestGreen,
    tertiaryContainer = SoftApricotSurface,
    onTertiaryContainer = CharcoalGreenText,
    background = WarmIvory,
    onBackground = CharcoalGreenText,
    surface = WarmCreamSurface,
    onSurface = CharcoalGreenText,
    surfaceVariant = SandSurfaceAlt,
    onSurfaceVariant = MutedCharcoalGreen,
    outline = WarmBorder,
    outlineVariant = WarmDivider,
    error = GlucoseLow,
    onError = Color.White,
    errorContainer = DangerContainerLight,
    onErrorContainer = Color(0xFF7A221B),
)

private val DarkColors = darkColorScheme(
    primary = SukkariGreenDark,
    onPrimary = Color(0xFF0D211B),
    primaryContainer = DarkMintTint,
    onPrimaryContainer = Color(0xFFD8EFE4),
    secondary = Color(0xFF4B9E79),
    onSecondary = Color(0xFF0B1C16),
    secondaryContainer = DarkMintTint,
    onSecondaryContainer = Color(0xFFD2EBE0),
    tertiary = GlucoseHighDark,
    onTertiary = Color(0xFF2E2009),
    tertiaryContainer = DarkApricotTint,
    onTertiaryContainer = Color(0xFFFBE1B4),
    background = DarkForestBackground,
    onBackground = DarkTextPrimary,
    surface = DarkForestSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkForestSurfaceAlt,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkForestOutline,
    outlineVariant = Color(0xFF223B32),
    error = GlucoseLowDark,
    onError = Color(0xFF3E120E),
    errorContainer = Color(0xFF44221E),
    onErrorContainer = Color(0xFFFAD3CE),
)

private val SukkariShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object SukkariTheme {
    val extended: SukkariExtendedColors
        @Composable get() = LocalSukkariColors.current
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSukkariColors provides extended,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SukkariTypography,
            shapes = SukkariShapes,
            content = content,
        )
    }
}
