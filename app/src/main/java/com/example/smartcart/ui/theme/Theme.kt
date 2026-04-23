package com.example.smartcart.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.core.view.WindowCompat
import com.example.smartcart.R

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
)

@Composable
fun SmartCartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val smartCartDarkScheme = darkColorScheme(
        primary = colorResource(R.color.smartcart_orange),
        onPrimary = colorResource(R.color.black),
        primaryContainer = colorResource(R.color.smartcart_primary_container),
        onPrimaryContainer = colorResource(R.color.smartcart_on_primary_container),
        secondary = colorResource(R.color.smartcart_orange_dark),
        onSecondary = colorResource(R.color.black),
        tertiary = colorResource(R.color.smartcart_timer_cyan),
        onTertiary = colorResource(R.color.black),
        background = colorResource(R.color.smartcart_surface),
        onBackground = colorResource(R.color.smartcart_on_dark),
        surface = colorResource(R.color.smartcart_surface),
        onSurface = colorResource(R.color.smartcart_on_dark),
        surfaceVariant = colorResource(R.color.smartcart_surface_variant),
        onSurfaceVariant = colorResource(R.color.smartcart_on_surface_variant),
    )

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> smartCartDarkScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
