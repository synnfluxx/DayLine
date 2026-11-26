package com.example.dayline

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color


internal val Ink = Color(0xFF202020)
internal val Gray = Color(0xFFA3A3A3)
internal val DarkGray = Color(0xFF888888)
internal val LightGray = Color(0xFFD5D5D2)
internal val Coral = Color(0xFFF4776A)
internal val SelectedBorder = Color(0xFFE8E8E8)
internal val DividerGray = Color(0xFFADADAD)

@Composable
fun PlannerApp() {
    MaterialTheme(
        colorScheme = lightColorScheme(
            background = Color.White,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        PlannerScreen()
    }
}