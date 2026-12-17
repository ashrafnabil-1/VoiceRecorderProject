package com.ashrafanaam.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AppLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = PureWhite,
    secondary = GoldHighlight,
    onSecondary = CharcoalInk,
    tertiary = ExpenseCrimson,
    onTertiary = PureWhite,
    background = CreamBackground,
    onBackground = CharcoalInk,
    surface = PureWhite,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSandSurface,
    onSurfaceVariant = CharcoalInk
)

private val AppDarkColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = PureWhite,
    secondary = GoldHighlight,
    onSecondary = CharcoalInk,
    tertiary = ExpenseCrimson,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = LightOnDark,
    surface = DarkSurface,
    onSurface = LightOnDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightOnDark
)

@Composable
fun NativeAppTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
