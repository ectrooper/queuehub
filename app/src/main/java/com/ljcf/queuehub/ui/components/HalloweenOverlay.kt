package com.ljcf.queuehub.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

data class SpookyParticle(
    val id: Int,
    val emoji: String,
    val startXFraction: Float,
    val startYFraction: Float,
    val delayMs: Int,
    val scale: Float,
    val driftXFraction: Float,
    val travelDistanceFraction: Float,
)

@Composable
fun HalloweenOverlay(
    modifier: Modifier = Modifier,
    durationMs: Long = 6500L, // Un poco más de tiempo para el fade-out final
    onAnimationEnd: () -> Unit
) {
    // Estado para controlar el desvanecimiento final del overlay completo
    var isExiting by remember { mutableStateOf(false) }
    val globalAlpha by animateFloatAsState(
        targetValue = if (isExiting) 0f else 1f,
        animationSpec = tween(durationMillis = 1500), // Fade-out suave de 1.5s
        label = "GlobalFadeOut"
    )

    // 1. Generamos partículas usando porcentajes
    val particles = remember {
        val emojis = listOf(
            "🦇", "👻", "🎃", "🏚️", "💀", "🧟", "🦇", "👻", "🎃", "🪓", "🔪",
            "🦇", "👻", "🎃", "💀", "🧛", "🕸️", "⚰️", "🔮", "🧹", "🌘"
        )
        emojis.mapIndexed { index, emoji ->
            val startYFraction = 0.75f + (Random.nextFloat() * 0.2f)
            val minTravel = 0.4f
            val maxTravel = startYFraction + 0.15f
            val travelDistanceFraction = -(minTravel + Random.nextFloat() * (maxTravel - minTravel))
            
            SpookyParticle(
                id = index,
                emoji = emoji,
                startXFraction = Random.nextFloat(),
                startYFraction = startYFraction,
                delayMs = index * 120,
                scale = 0.7f + Random.nextFloat() * 0.7f,
                driftXFraction = (Random.nextFloat() - 0.5f) * 0.2f,
                travelDistanceFraction = travelDistanceFraction
            )
        }
    }

    // 2. Temporizador general coordinado con el fade-out
    LaunchedEffect(Unit) {
        // Esperamos casi hasta el final de la duración
        delay((durationMs - 1500).milliseconds)
        isExiting = true
        delay(1500.milliseconds)
        onAnimationEnd()
    }

    // 3. Contenedor con alpha global aplicado y dimensiones del contenedor
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = globalAlpha }
    ) {
        val screenWidth = maxWidth.value
        val screenHeight = maxHeight.value

        particles.forEach { particle ->
            ParticleItem(
                particle = particle,
                screenWidth = screenWidth,
                screenHeight = screenHeight
            )
        }
    }
}

@Composable
private fun ParticleItem(
    particle: SpookyParticle,
    screenWidth: Float,
    screenHeight: Float
) {
    val density = LocalDensity.current
    val animatableY = remember { Animatable(0f) }
    val animatableX = remember { Animatable(0f) }
    val animatableAlpha = remember { Animatable(0f) }

    // Reducimos drásticamente la velocidad: ahora tarda 7 segundos en cruzar la pantalla completa
    val animationDuration = remember { 
        val baseSpeed = 7000 // ms para 100% de la pantalla
        (baseSpeed * abs(particle.travelDistanceFraction)).toInt().coerceAtLeast(3000)
    }

    // Calculamos las distancias reales
    val travelDistancePx = with(density) { (particle.travelDistanceFraction * screenHeight).dp.toPx() }
    val driftXPx = with(density) { (particle.driftXFraction * screenWidth).dp.toPx() }

    LaunchedEffect(particle) {
        delay(particle.delayMs.milliseconds)
        
        launch {
            // Aparece suavemente
            animatableAlpha.animateTo(1f, tween(800))
            // Se mantiene visible durante la mayor parte del trayecto
            val stayDuration = animationDuration - 2000L
            if (stayDuration > 0) delay(stayDuration.milliseconds)
            // Desaparece muy suavemente al final
            animatableAlpha.animateTo(0f, tween(1200))
        }

        launch {
            animatableX.animateTo(
                targetValue = driftXPx,
                animationSpec = tween(durationMillis = animationDuration, easing = LinearEasing)
            )
        }

        launch {
            animatableY.animateTo(
                targetValue = travelDistancePx,
                animationSpec = tween(durationMillis = animationDuration, easing = LinearEasing)
            )
        }
    }

    Text(
        text = particle.emoji,
        fontSize = (32 * particle.scale).sp,
        modifier = Modifier
            .offset(
                x = (particle.startXFraction * (screenWidth - 40)).dp,
                y = (particle.startYFraction * screenHeight).dp
            )
            .graphicsLayer {
                translationY = animatableY.value
                translationX = animatableX.value
            }
            .alpha(animatableAlpha.value)
    )
}
