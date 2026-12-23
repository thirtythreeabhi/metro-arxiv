package com.metroarxiv.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val ArxivCrimson = Color(0xFFB31B1B)
private val ArxivCrimsonDark = Color(0xFF8C1414)
private val SoftRose = Color(0xFFFDECEC)
private val SurfaceWhite = Color(0xFFFFFFFF)
private val BackgroundLight = Color(0xFFF8F9FA)
private val SurfaceVariantLight = Color(0xFFEEF0F3)
private val OnSurfaceDark = Color(0xFF1A1C1E)
private val OnSurfaceMuted = Color(0xFF5A6069)
private val SuccessGreen = Color(0xFF1B6E3A)
private val SuccessGreenContainer = Color(0xFFE3F5EA)

private val MetroArxivLightColors = lightColorScheme(
    primary = ArxivCrimson,
    onPrimary = Color.White,
    primaryContainer = SoftRose,
    onPrimaryContainer = ArxivCrimsonDark,
    secondary = SuccessGreen,
    onSecondary = Color.White,
    secondaryContainer = SuccessGreenContainer,
    onSecondaryContainer = SuccessGreen,
    background = BackgroundLight,
    onBackground = OnSurfaceDark,
    surface = SurfaceWhite,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceMuted,
    outline = Color(0xFFD5D9DF)
)

private val MetroArxivTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun MetroArxivTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MetroArxivLightColors,
        typography = MetroArxivTypography,
        content = content
    )
}
