package io.appfactory.tapebrief.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import android.graphics.Color as AndroidColor

@Composable
fun TapeBriefTheme(
    themeMode: StudioThemeMode = StudioThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themeMode) {
            StudioThemeMode.DARK -> true
            StudioThemeMode.LIGHT -> false
            StudioThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
    val context = LocalContext.current
    DisposableEffect(context, darkTheme) {
        val style = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { darkTheme }
        (context as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style,
        )
        onDispose { }
    }
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> TapeBriefDarkColors
            else -> TapeBriefLightColors
        }
    val extras = if (darkTheme) DarkStudioExtras else LightStudioExtras

    CompositionLocalProvider(LocalStudioExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TapeBriefTypography,
            shapes = TapeBriefShapes,
            content = content,
        )
    }
}

@Composable
fun AppFactoryTheme(darkTheme: Boolean = true, dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    TapeBriefTheme(
        themeMode = if (darkTheme) StudioThemeMode.DARK else StudioThemeMode.LIGHT,
        dynamicColor = dynamicColor,
        content = content,
    )
}
