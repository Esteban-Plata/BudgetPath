package com.budgetpath.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun BudgetPathTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // These match the colors in Colors.kt, so default text turns light on dark backgrounds
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = ScreenBackgroundDark,
            surface = CardBackgroundDark,
            surfaceContainer = BottomBarBackgroundDark,
            onBackground = TextPrimaryDark,
            onSurface = TextPrimaryDark
        )
    } else {
        lightColorScheme(
            background = ScreenBackgroundLight,
            surface = CardBackgroundLight,
            surfaceContainer = BottomBarBackgroundLight,
            onBackground = TextPrimaryLight,
            onSurface = TextPrimaryLight
        )
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
