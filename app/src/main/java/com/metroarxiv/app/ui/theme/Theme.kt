package com.metroarxiv.app.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class AppTheme(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val swatchColor: Color,
    val swatchAccent: Color,
    val colorScheme: ColorScheme
) {
    PAPER_LIGHT(
        id = "paper_light",
        label = "Paper",
        isDark = false,
        swatchColor = Color(0xFFF8F9FA),
        swatchAccent = Color(0xFFB31B1B),
        colorScheme = lightColorScheme(
            primary = Color(0xFFB31B1B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFDECEC),
            onPrimaryContainer = Color(0xFF8C1414),
            secondary = Color(0xFF1B6E3A),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE3F5EA),
            onSecondaryContainer = Color(0xFF1B6E3A),
            background = Color(0xFFF8F9FA),
            onBackground = Color(0xFF1A1C1E),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF1A1C1E),
            surfaceVariant = Color(0xFFEEF0F3),
            onSurfaceVariant = Color(0xFF5A6069),
            outline = Color(0xFFD5D9DF)
        )
    ),
    WARM_SEPIA(
        id = "warm_sepia",
        label = "Sepia",
        isDark = false,
        swatchColor = Color(0xFFF4ECD8),
        swatchAccent = Color(0xFF8B4513),
        colorScheme = lightColorScheme(
            primary = Color(0xFF8B4513),
            onPrimary = Color(0xFFFFF8F0),
            primaryContainer = Color(0xFFEADBC4),
            onPrimaryContainer = Color(0xFF5C2C0C),
            secondary = Color(0xFF4A6B3A),
            onSecondary = Color(0xFFFFFBF4),
            secondaryContainer = Color(0xFFDCE5D1),
            onSecondaryContainer = Color(0xFF2F4724),
            background = Color(0xFFF4ECD8),
            onBackground = Color(0xFF2E261E),
            surface = Color(0xFFFBF5E6),
            onSurface = Color(0xFF2E261E),
            surfaceVariant = Color(0xFFE8DEC6),
            onSurfaceVariant = Color(0xFF6B5E4E),
            outline = Color(0xFFD1C4A8)
        )
    ),
    MIDNIGHT_DARK(
        id = "midnight_dark",
        label = "Midnight",
        isDark = true,
        swatchColor = Color(0xFF16181D),
        swatchAccent = Color(0xFFEF6C6C),
        colorScheme = darkColorScheme(
            primary = Color(0xFFEF6C6C),
            onPrimary = Color(0xFF3E0A0A),
            primaryContainer = Color(0xFF4A1B1B),
            onPrimaryContainer = Color(0xFFFFDAD6),
            secondary = Color(0xFF66C78A),
            onSecondary = Color(0xFF0A3319),
            secondaryContainer = Color(0xFF174528),
            onSecondaryContainer = Color(0xFFC5F2D5),
            background = Color(0xFF121418),
            onBackground = Color(0xFFE8EAEE),
            surface = Color(0xFF1B1E24),
            onSurface = Color(0xFFE8EAEE),
            surfaceVariant = Color(0xFF262A33),
            onSurfaceVariant = Color(0xFFA0A7B4),
            outline = Color(0xFF343A46)
        )
    ),
    AMOLED_BLACK(
        id = "amoled_black",
        label = "AMOLED",
        isDark = true,
        swatchColor = Color(0xFF000000),
        swatchAccent = Color(0xFFFF6B6B),
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF6B6B),
            onPrimary = Color(0xFF2A0505),
            primaryContainer = Color(0xFF3D1212),
            onPrimaryContainer = Color(0xFFFFD8D8),
            secondary = Color(0xFF69DB7C),
            onSecondary = Color(0xFF082911),
            secondaryContainer = Color(0xFF133A1D),
            onSecondaryContainer = Color(0xFFC8F7D2),
            background = Color(0xFF000000),
            onBackground = Color(0xFFECECEC),
            surface = Color(0xFF0D0D0F),
            onSurface = Color(0xFFECECEC),
            surfaceVariant = Color(0xFF1C1C20),
            onSurfaceVariant = Color(0xFF9C9CA6),
            outline = Color(0xFF2A2A30)
        )
    ),
    FOREST_DARK(
        id = "forest_dark",
        label = "Forest",
        isDark = true,
        swatchColor = Color(0xFF121A16),
        swatchAccent = Color(0xFF6FCF97),
        colorScheme = darkColorScheme(
            primary = Color(0xFF6FCF97),
            onPrimary = Color(0xFF092817),
            primaryContainer = Color(0xFF1A3A29),
            onPrimaryContainer = Color(0xFFC9F2DA),
            secondary = Color(0xFF93C5FD),
            onSecondary = Color(0xFF0C2340),
            secondaryContainer = Color(0xFF1E3A5F),
            onSecondaryContainer = Color(0xFFD6E9FF),
            background = Color(0xFF101713),
            onBackground = Color(0xFFE3ECE6),
            surface = Color(0xFF18221D),
            onSurface = Color(0xFFE3ECE6),
            surfaceVariant = Color(0xFF233029),
            onSurfaceVariant = Color(0xFF9CB0A4),
            outline = Color(0xFF314239)
        )
    ),
    NORD_DARK(
        id = "nord_dark",
        label = "Nord",
        isDark = true,
        swatchColor = Color(0xFF2E3440),
        swatchAccent = Color(0xFF88C0D0),
        colorScheme = darkColorScheme(
            primary = Color(0xFF88C0D0),
            onPrimary = Color(0xFF102A33),
            primaryContainer = Color(0xFF3B4D59),
            onPrimaryContainer = Color(0xFFD8EFF5),
            secondary = Color(0xFFA3BE8C),
            onSecondary = Color(0xFF1E2B15),
            secondaryContainer = Color(0xFF34422A),
            onSecondaryContainer = Color(0xFFDFECCF),
            background = Color(0xFF242933),
            onBackground = Color(0xFFECEFF4),
            surface = Color(0xFF2E3440),
            onSurface = Color(0xFFECEFF4),
            surfaceVariant = Color(0xFF3B4252),
            onSurfaceVariant = Color(0xFFB0BACB),
            outline = Color(0xFF4C566A)
        )
    );

    companion object {
        private const val PREFS_NAME = "metro_arxiv_prefs"
        private const val KEY_APP_THEME = "app_theme_id"

        fun fromId(id: String?): AppTheme = entries.find { it.id == id } ?: PAPER_LIGHT

        fun load(context: Context): AppTheme {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return fromId(prefs.getString(KEY_APP_THEME, PAPER_LIGHT.id))
        }

        fun save(context: Context, theme: AppTheme) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_APP_THEME, theme.id).apply()
        }
    }
}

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
fun MetroArxivTheme(
    appTheme: AppTheme = AppTheme.PAPER_LIGHT,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !appTheme.isDark
            insetsController.isAppearanceLightNavigationBars = !appTheme.isDark
            @Suppress("DEPRECATION")
            window.statusBarColor = appTheme.colorScheme.surface.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = appTheme.colorScheme.surface.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = appTheme.colorScheme,
        typography = MetroArxivTypography,
        content = content
    )
}
