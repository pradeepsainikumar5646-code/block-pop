package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalGameSkin = staticCompositionLocalOf { GameSkin.CLASSIC }

private val BlockPopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    skin: GameSkin = GameSkin.CLASSIC,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = GlossGreenTop,
        onPrimary = Color.White,
        secondary = CrownGold,
        onSecondary = Color(0xFF3A2400),
        tertiary = AccentCyanLink,
        background = skin.bgMid,
        onBackground = Color.White,
        surface = skin.modalInner,
        onSurface = Color.White,
        surfaceVariant = skin.modalWell,
        onSurfaceVariant = Color(0xFFD6E2FF),
        error = AlertRed,
        onError = Color.White,
    )

    CompositionLocalProvider(LocalGameSkin provides skin) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlockPopTypography,
            shapes = BlockPopShapes,
            content = content,
        )
    }
}
