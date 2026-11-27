package com.filepocket.app

import android.view.Window
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Composable internal fun FilePocketTheme(window: Window, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("appearance", Context.MODE_PRIVATE) }
    var mode by remember { mutableStateOf(ThemeMode.parse(preferences.getString("theme", "system"))) }
    val dark = mode.isDark(isSystemInDarkTheme())
    val appearance = Appearance(mode, dark) { next ->
        preferences.edit().putString("theme", next.storedValue).apply()
        mode = next
    }
    val p = if (dark) BrowserPalette.Dark else BrowserPalette.Light
    val colors = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = colors.copy(primary = Color(p.primary), onPrimary = Color(p.onPrimary),
        primaryContainer = Color(p.selected), onPrimaryContainer = Color(p.text),
        background = Color(p.background), onBackground = Color(p.text),
        surface = Color(p.surface), onSurface = Color(p.text),
        surfaceVariant = Color(p.background), onSurfaceVariant = Color(p.secondaryText),
        surfaceContainerHighest = Color(p.background), surfaceContainerHigh = Color(p.surface),
        surfaceContainer = Color(p.surface), surfaceContainerLow = Color(p.surface), surfaceContainerLowest = Color(p.surface),
        outline = Color(p.outline), outlineVariant = Color(p.outline).copy(alpha = .35f),
        secondaryContainer = Color(p.selected), onSecondaryContainer = Color(p.text))
    val typography = Typography(
        titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp))
    SideEffect {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground, LocalAppearance provides appearance, content = content)
    }
}
