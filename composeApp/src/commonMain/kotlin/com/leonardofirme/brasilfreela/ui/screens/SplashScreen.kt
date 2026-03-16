// composeApp/src/commonMain/kotlin/com/leonardofirme/brasilfreela/ui/screens/SplashScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onNavigateToNext: () -> Unit) {
    // Estados de animação (iniciam em 0 para opacidade e 0.8 para escala)
    val opacidade = remember { Animatable(0f) }
    val escala = remember { Animatable(0.8f) }

    LaunchedEffect(Unit) {
        // Roda as animações em paralelo para o efeito de "surgimento 3D"
        launch {
            opacidade.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1500, easing = EaseInOutQuart)
            )
        }
        launch {
            escala.animateTo(
                targetValue = 1f, // Escala final (tamanho original)
                animationSpec = tween(durationMillis = 1800, easing = EaseInOutQuart)
            )
        }

        // Mantém a tela visível após a animação antes de navegar
        delay(2800)
        onNavigateToNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Brasil Freela",
            style = MaterialTheme.typography.displayMedium, // Fonte maior para impacto
            fontWeight = FontWeight.ExtraBold, // Peso extra para autoridade
            letterSpacing = (-2).sp, // Kerning negativo para visual moderno
            color = MaterialTheme.colorScheme.primary, // Seu Ouro #FFC000
            modifier = Modifier
                .scale(escala.value) // Aplica a animação de escala
                .alpha(opacidade.value) // Aplica a animação de opacidade
        )
    }
}