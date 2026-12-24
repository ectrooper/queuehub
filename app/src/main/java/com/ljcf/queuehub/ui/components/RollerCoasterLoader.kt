package com.ljcf.queuehub.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Un Composable de carga tipo montaña rusa (RollerCoasterLoader) inspirado en loaders CSS,
 * implementado utilizando Jetpack Compose Native Canvas (DrawScope), drawCircle y drawLine.
 * Las partículas corren por encima de la línea base y por la parte interna del loop,
 * con salida fluida, velocidad simétrica y desvanecimiento al final de la línea.
 *
 * @param modifier Modificador para el Composable. Por defecto incluye aspect ratio 2f.
 * @param color Color principal de la vía y las partículas (por defecto el dorado oficial: Color(0xFFFFD54F)).
 */
@Suppress("unused")
@Composable
fun RollerCoasterLoader(
  modifier: Modifier = Modifier,
  color: Color = Color(0xFFFFD54F),
  strokeWidthDp: Float = 2.5f,
  particleRadiusDp: Float = 3.5f
) {
  val infiniteTransition = rememberInfiniteTransition(label = "RollerCoasterTransition")
  val animProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "RollerCoasterProgress"
  )

  // Desfases de tiempo (delays) secuenciales para las 3 partículas (en milisegundos convertidos a fracción de 2000ms)
  val delays = listOf(0f, 75f / 2000f, 150f / 2000f)

  Canvas(
    modifier = modifier.aspectRatio(2f)
  ) {
    val width = size.width
    val height = size.height

    val strokeWidth = strokeWidthDp.dp.toPx()
    val particleRadius = particleRadiusDp.dp.toPx()

    // Geometría ajustada de la vía:
    val baselineY = height - strokeWidth / 2f
    val baselineTopY = height - strokeWidth

    // Radio del loop circular ajustado para que repose exactamente sobre la línea base sin sobresalir
    val loopRadius = (height - strokeWidth) / 2f
    val loopCenterX = width / 2f
    val loopCenterY = loopRadius

    // Posición Y de la partícula sobre la línea base
    val particleYOnBaseline = baselineTopY - particleRadius

    // Radio efectivo de la órbita de la partícula por la parte interna del loop
    val particleLoopRadius = loopRadius - particleRadius

    // 1. Dibujar la vía (Track)
    // - Línea base horizontal de x = 0 a x = width
    drawLine(
      color = color,
      start = Offset(0f, baselineY),
      end = Offset(width, baselineY),
      strokeWidth = strokeWidth
    )

    // - Loop circular con Stroke
    drawCircle(
      color = color,
      radius = loopRadius,
      center = Offset(loopCenterX, loopCenterY),
      style = Stroke(width = strokeWidth)
    )

    // 2. Dibujar las 3 partículas (bolitas simulando el tren de la coaster)
    for (delay in delays) {
      val rawP = animProgress - delay
      val p = if (rawP < 0f) rawP + 1f else rawP

      val particleOffset: Offset = when {
        // Fase 1 (0% - 10%): Entra desde fuera a la izquierda por encima de la línea base hasta el centro
        p < 0.1f -> {
          val p1 = p / 0.1f
          val startX = -particleRadius
          val endX = loopCenterX
          val currentX = startX + (endX - startX) * p1
          Offset(currentX, particleYOnBaseline)
        }

        // Fase 2 (10% - 60%): Gira 360º por la parte INTERNA del loop circular
        p < 0.6f -> {
          val p2 = (p - 0.1f) / 0.5f
          val angle = (Math.PI / 2.0) - (2.0 * Math.PI * p2)
          val currentX = loopCenterX + particleLoopRadius * cos(angle).toFloat()
          val currentY = loopCenterY + particleLoopRadius * sin(angle).toFloat()
          Offset(currentX, currentY)
        }

        // Fase 3 (60% - 70%): Sale hacia la derecha de forma simétrica a la entrada
        else -> {
          val p3 = ((p - 0.6f) / 0.1f).coerceIn(0f, 1f)
          val startX = loopCenterX
          val endX = width + particleRadius
          val currentX = startX + (endX - startX) * p3
          Offset(currentX, particleYOnBaseline)
        }
      }

      // Calcular la opacidad (alpha): se desvanece suavemente (fade out) al llegar al final de la línea derecha
      val alpha = when {
        p < 0.65f -> 1f
        p < 0.70f -> 1f - ((p - 0.65f) / 0.05f)
        else -> 0f
      }

      if (alpha > 0f) {
        // Dibujar la partícula (círculo relleno con alpha)
        drawCircle(
          color = color.copy(alpha = alpha),
          radius = particleRadius,
          center = particleOffset
        )
      }
    }
  }
}
