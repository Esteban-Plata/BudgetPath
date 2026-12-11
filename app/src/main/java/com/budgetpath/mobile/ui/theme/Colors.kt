package com.budgetpath.mobile.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

//Starts app in Light Mode
val LocalDarkTheme = compositionLocalOf { false }

// Picks light or dark colors
@Composable
private fun pick(light: Color, dark: Color): Color {
    if (LocalDarkTheme.current) {
        return dark
    }
    return light
}


// Light and Dark

val ScreenBackgroundLight = Color(0xFFFAFAFA)
val ScreenBackgroundDark = Color(0xFF121212)

val CardBackgroundLight = Color(0xFFFFFFFF)
val CardBackgroundDark = Color(0xFF1E1E1E)

val TextPrimaryLight = Color(0xFF000000)
val TextPrimaryDark = Color(0xFFEDEDED)

val BottomBarBackgroundLight = Color(0xFFF3EDF7)
val BottomBarBackgroundDark = Color(0xFF211F26)


// Colors for screens

val ScreenBackground: Color
    @Composable get() = pick(ScreenBackgroundLight, ScreenBackgroundDark)

// Background of cards
val CardBackground: Color
    @Composable get() = pick(CardBackgroundLight, CardBackgroundDark)

// Main text color
val TextPrimary: Color
    @Composable get() = pick(TextPrimaryLight, TextPrimaryDark)

val CardBorder: Color
    @Composable get() = pick(Color(0xFFE3E8F0), Color(0xFF2E3440))

val BottomBarBackground: Color
    @Composable get() = pick(BottomBarBackgroundLight, BottomBarBackgroundDark)

val BottomBarIndicator: Color
    @Composable get() = pick(Color(0xFFE8DEF8), Color(0xFF4A4458))

val NavyCard: Color
    @Composable get() = pick(Color(0xFF0B2239), Color(0xFF14304D))

val PillBackground: Color
    @Composable get() = pick(Color(0xFF171C1E), Color(0xFF2B3436))

val LinkBlue: Color
    @Composable get() = pick(Color(0xFF1565C0), Color(0xFF64B5F6))

// Icon color on the profile menu cards
val MenuIcon: Color
    @Composable get() = pick(Color(0xFF4A3A8F), Color(0xFFC9BEFF))

// Color of a switched-on toggle icon
val ToggleOn: Color
    @Composable get() = pick(Color(0xFF232270), Color(0xFF9FA8FF))


//Shared

val PillText = Color(0xFFFFFFFF)
val ProgressFill = Color(0xFF5CF5F5)
val ProgressTrack = Color(0xFF2E3B3B)
val NavText = Color(0x00000000)


//Transaction Type colors
// "Square" is tile behind the icon


val BillsSquare: Color
    @Composable get() = pick(Color(0xFFD3F4D3), Color(0xFF1F3A1F))
val BillsIcon: Color
    @Composable get() = pick(Color(0xFF4C7C24), Color(0xFF9CCC65))

val ShoppingColor: Color
    @Composable get() = pick(Color(0xFFFFF4DC), Color(0xFF3D3217))
val ShoppingIcon: Color
    @Composable get() = pick(Color(0xFFF6A419), Color(0xFFF6B13A))

val FoodColor: Color
    @Composable get() = pick(Color(0xFFFFE7E7), Color(0xFF3F1D24))
val FoodIcon: Color
    @Composable get() = pick(Color(0xFFE11D48), Color(0xFFFF6B81))

val GasColor: Color
    @Composable get() = pick(Color(0xFFE3EEFB), Color(0xFF17283D))
val GasIcon: Color
    @Composable get() = pick(Color(0xFF206CC3), Color(0xFF5AA2F0))