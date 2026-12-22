package com.komugi.workout.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ── Ledger brand constants（與課程帳本 class_calendar 相同的視覺底盤） ──────────
val LedgerInk = Color(0xFF161A1E)
val LedgerPaper = Color(0xFFEEF1F0)
val LedgerLemon = Color(0xFFB8E62E)

/** 深色模式的強邊框色（class_calendar DarkPalette.line）。 */
val LedgerLineDark = Color(0xFF3D4A54)

/** 深色模式的弱分隔線色（class_calendar DarkPalette.lineSoft）。 */
val LedgerLineSoftDark = Color(0xFF2C363E)

/** 深色模式的 hard shadow 色（class_calendar DarkPalette.shadow）。 */
val LedgerShadowDark = Color(0xFF07090B)

enum class AppTheme(
    val id: String,
    val label: String,
    val description: String,
    val previewColor: Color
) {
    FOREST("forest", "森林綠", "沉穩、專注", Color(0xFF5F8F3E)),
    OCEAN("ocean", "海洋藍", "清爽、冷靜", Color(0xFF3E7CB1)),
    SUNSET("sunset", "暖陽橘", "活力、溫暖", Color(0xFFE86A2C));

    companion object {
        fun fromId(id: String?): AppTheme =
            entries.firstOrNull { it.id == id } ?: FOREST
    }
}

/** 目前套用的主題，供需要依主題切換圖檔的元件使用。 */
val LocalAppTheme = staticCompositionLocalOf { AppTheme.FOREST }

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "跟隨系統"),
    LIGHT("light", "淺色"),
    DARK("dark", "深色");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

class ThemeManager(context: Context) {

    private val prefs = context.getSharedPreferences("komugi_theme", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        AppTheme.fromId(prefs.getString("theme_id", null))
    )
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private val _mode = MutableStateFlow(
        ThemeMode.fromId(prefs.getString("theme_mode", null))
    )
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun setTheme(value: AppTheme) {
        prefs.edit().putString("theme_id", value.id).apply()
        _theme.value = value
    }

    fun setMode(value: ThemeMode) {
        prefs.edit().putString("theme_mode", value.id).apply()
        _mode.value = value
    }
}

/**
 * 三種主題共用課程帳本的 ledger 底盤（Paper 底、白卡面、Ink 文字、
 * Lemon 強調），差異只在 secondary / tertiary accent，
 * 取自 class_calendar 的 course colors。
 */
private fun ledgerLightScheme(
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    onTertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color
): ColorScheme = lightColorScheme(
    primary = LedgerInk,
    onPrimary = Color.White,
    primaryContainer = LedgerLemon,
    onPrimaryContainer = LedgerInk,
    inversePrimary = LedgerLemon,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = LedgerPaper,
    onBackground = LedgerInk,
    surface = Color.White,
    onSurface = LedgerInk,
    surfaceVariant = Color(0xFFE3E9E8),
    onSurfaceVariant = Color(0xFF48525A),
    surfaceTint = LedgerInk,
    inverseSurface = LedgerInk,
    inverseOnSurface = LedgerPaper,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF7C888F),
    outlineVariant = Color(0xFFC9D1D0),
    scrim = Color(0xFF000000),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDDE4E3),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF1F4F3),
    surfaceContainerLow = Color(0xFFF6F8F7),
    surfaceContainerLowest = Color.White
)

private fun ledgerDarkScheme(
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color
): ColorScheme = darkColorScheme(
    primary = LedgerLemon,
    onPrimary = LedgerInk,
    primaryContainer = LedgerLemon,
    onPrimaryContainer = LedgerInk,
    inversePrimary = LedgerInk,
    secondary = secondary,
    onSecondary = LedgerInk,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = LedgerInk,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = LedgerInk,
    onBackground = LedgerPaper,
    surface = Color(0xFF1D242A),
    onSurface = LedgerPaper,
    surfaceVariant = Color(0xFF262F36),
    onSurfaceVariant = Color(0xFFB4C0C7),
    surfaceTint = LedgerLemon,
    inverseSurface = LedgerPaper,
    inverseOnSurface = LedgerInk,
    error = Color(0xFFFF6B60),
    onError = LedgerInk,
    errorContainer = Color(0xFF5A1A14),
    onErrorContainer = Color(0xFFFFDAD5),
    outline = Color(0xFF7D8C96),
    outlineVariant = Color(0xFF3A464F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A333B),
    surfaceDim = LedgerInk,
    surfaceContainer = Color(0xFF1D242A),
    surfaceContainerHigh = Color(0xFF222A31),
    surfaceContainerHighest = Color(0xFF2A333B),
    surfaceContainerLow = Color(0xFF1A2025),
    surfaceContainerLowest = Color(0xFF101418)
)

// FOREST：olive + teal
private val ForestLight = ledgerLightScheme(
    secondary = Color(0xFF5F8F3E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE9D0),
    onSecondaryContainer = Color(0xFF1E3310),
    tertiary = Color(0xFF0E9594),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDECEA),
    onTertiaryContainer = Color(0xFF003736)
)

private val ForestDark = ledgerDarkScheme(
    secondary = Color(0xFF9CC47A),
    secondaryContainer = Color(0xFF2E4423),
    onSecondaryContainer = Color(0xFFDDE9D0),
    tertiary = Color(0xFF45BDBB),
    tertiaryContainer = Color(0xFF0B3D3C),
    onTertiaryContainer = Color(0xFFCDECEA)
)

// OCEAN：steel blue + teal
private val OceanLight = ledgerLightScheme(
    secondary = Color(0xFF3E7CB1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E6F2),
    onSecondaryContainer = Color(0xFF0E2E47),
    tertiary = Color(0xFF0E9594),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDECEA),
    onTertiaryContainer = Color(0xFF003736)
)

private val OceanDark = ledgerDarkScheme(
    secondary = Color(0xFF7FB0D9),
    secondaryContainer = Color(0xFF1E3A52),
    onSecondaryContainer = Color(0xFFD6E6F2),
    tertiary = Color(0xFF45BDBB),
    tertiaryContainer = Color(0xFF0B3D3C),
    onTertiaryContainer = Color(0xFFCDECEA)
)

// SUNSET：burnt orange + ochre
private val SunsetLight = ledgerLightScheme(
    secondary = Color(0xFFE86A2C),
    onSecondary = LedgerInk,
    secondaryContainer = Color(0xFFFBE0D0),
    onSecondaryContainer = Color(0xFF5A2408),
    tertiary = Color(0xFFC9971C),
    onTertiary = LedgerInk,
    tertiaryContainer = Color(0xFFF3E5BE),
    onTertiaryContainer = Color(0xFF4A3806)
)

private val SunsetDark = ledgerDarkScheme(
    secondary = Color(0xFFF08A4B),
    secondaryContainer = Color(0xFF5A2E14),
    onSecondaryContainer = Color(0xFFFBE0D0),
    tertiary = Color(0xFFE3BC55),
    tertiaryContainer = Color(0xFF4A3A10),
    onTertiaryContainer = Color(0xFFF3E5BE)
)

fun appColorScheme(appTheme: AppTheme, darkTheme: Boolean): ColorScheme =
    when (appTheme) {
        AppTheme.FOREST -> if (darkTheme) ForestDark else ForestLight
        AppTheme.OCEAN -> if (darkTheme) OceanDark else OceanLight
        AppTheme.SUNSET -> if (darkTheme) SunsetDark else SunsetLight
    }

/** 課程帳本的形狀系統：Stamp 3 / Control 5 / Card 8 / large 12 / extraLarge 16。 */
private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(5.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

/**
 * 全域 TopAppBar 配色：課程帳本的 Ink header，淺色／深色皆然，
 * 文字用 Paper。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun komugiTopAppBarColors(): TopAppBarColors {
    return TopAppBarDefaults.topAppBarColors(
        containerColor = LedgerInk,
        titleContentColor = LedgerPaper,
        navigationIconContentColor = LedgerPaper,
        actionIconContentColor = LedgerPaper
    )
}

@Composable
fun KomugiTheme(
    appTheme: AppTheme = AppTheme.FOREST,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppTheme provides appTheme) {
        MaterialTheme(
            colorScheme = appColorScheme(appTheme, darkTheme),
            typography = Typography(),
            shapes = LedgerShapes,
            content = content
        )
    }
}
