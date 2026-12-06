package com.example.game.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.GameEngine
import com.example.game.model.ComfortSettings
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameCanvas(
  engine: GameEngine,
  frameTick: Long,
  comfort: ComfortSettings,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    @Suppress("UNUSED_EXPRESSION")
    frameTick

    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val isPortrait = h > w
    // Landscape-tuned cinematic framing with generous reaction runway ahead of Lumen
    val scale = if (isPortrait) w / 960f else h / 610f
    val playerScreenAnchorX = if (isPortrait) w * 0.25f else w * 0.22f
    val baseGroundScreenY = if (isPortrait) h * 0.65f else h * 0.78f

    val shakeScale = if (comfort.reducedShake) 0.22f else 1f
    val shakeX =
      if (engine.shakeIntensity > 0.1f) sin(engine.worldTime * 95f) * engine.shakeIntensity * shakeScale * scale else 0f
    val shakeY =
      if (engine.shakeIntensity > 0.1f) cos(engine.worldTime * 83f) * engine.shakeIntensity * 0.7f * shakeScale * scale else 0f

    val worldToScreenX: (Float) -> Float = { wx ->
      playerScreenAnchorX + (wx - engine.playerX) * scale
    }
    val worldToScreenY: (Float) -> Float = { wy ->
      baseGroundScreenY + (wy - engine.cameraY) * scale
    }

    val palette = blendBiomePalette(engine.previousBiome, engine.currentBiome, engine.biomeBlend)

    withTransform({ translate(left = shakeX, top = shakeY) }) {
      drawLuminousBackdrop(
        engine = engine,
        palette = palette,
        groundScreenY = worldToScreenY(0f),
        scale = scale,
      )
      drawTerrainAndPlatforms(
        engine = engine,
        palette = palette,
        worldToScreenX = worldToScreenX,
        worldToScreenY = worldToScreenY,
        scale = scale,
      )
      drawWorldEntities(
        engine = engine,
        palette = palette,
        highContrast = comfort.highContrastTelegraphs,
        worldToScreenX = worldToScreenX,
        worldToScreenY = worldToScreenY,
        scale = scale,
      )
      drawUmbraTide(engine = engine, scale = scale)
    }

    // Screen-space luminous swipe gesture trails + action confirmation label
    val swipeLabelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      textSize = 30f
      isFakeBoldText = true
    }
    for (trail in engine.swipeTrails) {
      val t = (trail.age / trail.duration).coerceIn(0f, 1f)
      val alpha = (1f - t) * 0.92f
      val start = Offset(trail.startX, trail.startY)
      val end = Offset(trail.endX, trail.endY)
      drawLine(
        brush =
          Brush.linearGradient(
            colors = listOf(Color.Transparent, trail.color.copy(alpha = alpha * 0.58f), Color.White.copy(alpha = alpha)),
            start = start,
            end = end,
          ),
        start = start,
        end = end,
        strokeWidth = 15f * (1f - t * 0.48f),
        cap = StrokeCap.Round,
        blendMode = BlendMode.Screen,
      )
      drawCircle(
        color = Color.White.copy(alpha = alpha),
        radius = 8f * (1f - t * 0.4f),
        center = end,
        blendMode = BlendMode.Screen,
      )
      if (trail.label.isNotEmpty()) {
        val alphaInt = (alpha * 255f).toInt().coerceIn(0, 255)
        swipeLabelPaint.color =
          android.graphics.Color.argb(
            alphaInt,
            (trail.color.red * 255).toInt(),
            (trail.color.green * 255).toInt(),
            (trail.color.blue * 255).toInt(),
          )
        swipeLabelPaint.setShadowLayer(10f, 0f, 0f, android.graphics.Color.argb(alphaInt, 8, 14, 34))
        drawContext.canvas.nativeCanvas.drawText(trail.label, end.x, end.y - 20f - t * 18f, swipeLabelPaint)
      }
    }

    if (engine.screenFlashAlpha > 0.01f && !comfort.reducedFlash) {
      drawRect(
        color = engine.screenFlashColor.copy(alpha = engine.screenFlashAlpha.coerceIn(0f, 0.35f)),
        size = size,
        blendMode = BlendMode.Screen,
      )
    }
  }
}
