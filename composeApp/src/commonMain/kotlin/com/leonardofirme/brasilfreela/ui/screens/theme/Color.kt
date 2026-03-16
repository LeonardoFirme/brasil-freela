// composeApp/src/commonMain/kotlin/com/leonardofirme/brasilfreela/ui/theme/Theme.kt
package com.leonardofirme.brasilfreela.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val White = Color(0xFFFFFFFF)
val PrimaryGold = Color(0xFFFFC000)
val DarkGray = Color(0xFF1A1A1A)
val MediumGray = Color(0xFF757575)

private val BrasilFreelaColorScheme = lightColorScheme(
    primary = PrimaryGold,
    onPrimary = Color.White,
    background = White,
    surface = White,
    onBackground = DarkGray,
    onSurface = DarkGray,
    outline = MediumGray
)

@Composable
fun BrasilFreelaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BrasilFreelaColorScheme,
        content = content
    )
}