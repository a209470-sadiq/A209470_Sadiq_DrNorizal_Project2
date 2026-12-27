package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ═════════════════════════════════════════════════════════════
// MATERIAL 3 THEME
// Seed color: #FF7A1A (Solar Orange, SDG 7 Clean Energy)
// ═════════════════════════════════════════════════════════════

// ───── Light palette ─────
val PrimaryLight = Color(0xFF9A4600)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFDBC8)
val OnPrimaryContainerLight = Color(0xFF321300)
val SecondaryLight = Color(0xFF765846)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFFFDCC8)
val OnSecondaryContainerLight = Color(0xFF2B1708)
val TertiaryLight = Color(0xFF666014)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFEEE58B)
val OnTertiaryContainerLight = Color(0xFF1F1C00)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val BackgroundLight = Color(0xFFFFF8F5)
val OnBackgroundLight = Color(0xFF221A15)
val SurfaceLight = Color(0xFFFFF8F5)
val OnSurfaceLight = Color(0xFF221A15)
val SurfaceVariantLight = Color(0xFFF4DED3)
val OnSurfaceVariantLight = Color(0xFF52443C)
val OutlineLight = Color(0xFF85746B)
val OutlineVariantLight = Color(0xFFD7C2B8)

// ───── Dark palette ─────
val PrimaryDark = Color(0xFFFFB690)
val OnPrimaryDark = Color(0xFF512300)
val PrimaryContainerDark = Color(0xFF753400)
val OnPrimaryContainerDark = Color(0xFFFFDBC8)
val SecondaryDark = Color(0xFFE6BEA9)
val OnSecondaryDark = Color(0xFF432B1B)
val SecondaryContainerDark = Color(0xFF5C4130)
val OnSecondaryContainerDark = Color(0xFFFFDCC8)
val TertiaryDark = Color(0xFFD1C973)
val OnTertiaryDark = Color(0xFF353100)
val TertiaryContainerDark = Color(0xFF4D4800)
val OnTertiaryContainerDark = Color(0xFFEEE58B)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val BackgroundDark = Color(0xFF1A120D)
val OnBackgroundDark = Color(0xFFF0DFD7)
val SurfaceDark = Color(0xFF1A120D)
val OnSurfaceDark = Color(0xFFF0DFD7)
val SurfaceVariantDark = Color(0xFF52443C)
val OnSurfaceVariantDark = Color(0xFFD7C2B8)
val OutlineDark = Color(0xFFA08D84)
val OutlineVariantDark = Color(0xFF52443C)

private val LightColors = lightColorScheme(
    primary = PrimaryLight, onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight, onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight, onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight, onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight, onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight, onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight, onError = OnErrorLight,
    errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight, onBackground = OnBackgroundLight,
    surface = SurfaceLight, onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight, onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight, outlineVariant = OutlineVariantLight,
)

private val DarkColors = darkColorScheme(
    primary = PrimaryDark, onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark, onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark, onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark, onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark, onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark, onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark, onError = OnErrorDark,
    errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark, onBackground = OnBackgroundDark,
    surface = SurfaceDark, onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark, onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark, outlineVariant = OutlineVariantDark,
)

/** Text styles: slightly bolder headings than the Material defaults (same system font). */
private val SolarTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
)

/** darkTheme defaults to false because the activity uses light system bars. */
@Composable
fun SolarCalcTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SolarTypography,
        content = content,
    )
}

// Illustration colors (sun, sky, skyline, map): artwork, so they stay fixed.
val SolarOrange      = Color(0xFFFF7A1A)
val SolarOrangeLight = Color(0xFFFFA64D)

val SkyTop     = Color(0xFFF26A00)
val SkyUpper   = Color(0xFFFF8A1F)
val SkyMiddle  = Color(0xFFFFA040)
val SkyHorizon = Color(0xFFFFB866)
val Skyline    = Color(0xFFC8570F)

val SunCore = Color(0xFFFFF3B0)
val SunMid  = Color(0xFFFFC83D)
val SunEdge = Color(0xFFFF8A1F)
val SunGlow = Color(0xFFFFE9A0)

// ───────────────────────── Styles & sizes ─────────────────────────

object AppText {
    val title: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    val subtitle: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    val statLabel: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    val statValue: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    val pill: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    val pillArrows: TextStyle
        @Composable get() = TextStyle(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), fontSize = 14.sp, fontWeight = FontWeight.Black)
}

object Dimens {
    val screenPadding = 16.dp
    val sectionGap = 20.dp
    val cardGap = 16.dp
    val cardRadius = 26.dp
    val cardPadding = 18.dp
    val infoPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    val circleButton = 46.dp
    val centerColumnWeight = 2.4f
    val sunIcon = 54.dp
    val badgeSize = 52.dp
    val badgeRadius = 16.dp
    val arCardHeight = 280.dp
    val featureCardHeight = 150.dp
    val mapHeight = 320.dp
}
