package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.game.engine.GameEngine
import com.example.game.model.Biome
import com.example.game.model.BiomeStyle
import com.example.game.model.GameMap
import com.example.game.model.GroundKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class BlendedPalette(
  val skyTop: Color,
  val skyMid: Color,
  val skyHorizon: Color,
  val celestialCore: Color,
  val celestialHalo: Color,
  val farLayer: Color,
  val midLayer: Color,
  val nearLayer: Color,
  val groundFill: Color,
  val groundSubLayer: Color,
  val rimLight: Color,
  val accentGlow: Color,
)

fun blendBiomePalette(prev: Biome, curr: Biome, t: Float): BlendedPalette {
  val f = t.coerceIn(0f, 1f)
  return BlendedPalette(
    skyTop = lerp(prev.skyTop, curr.skyTop, f),
    skyMid = lerp(prev.skyMid, curr.skyMid, f),
    skyHorizon = lerp(prev.skyHorizon, curr.skyHorizon, f),
    celestialCore = lerp(prev.celestialCore, curr.celestialCore, f),
    celestialHalo = lerp(prev.celestialHalo, curr.celestialHalo, f),
    farLayer = lerp(prev.farLayer, curr.farLayer, f),
    midLayer = lerp(prev.midLayer, curr.midLayer, f),
    nearLayer = lerp(prev.nearLayer, curr.nearLayer, f),
    groundFill = lerp(prev.groundFill, curr.groundFill, f),
    groundSubLayer = lerp(prev.groundSubLayer, curr.groundSubLayer, f),
    rimLight = lerp(prev.rimLight, curr.rimLight, f),
    accentGlow = lerp(prev.accentGlow, curr.accentGlow, f),
  )
}

fun DrawScope.drawLuminousBackdrop(
  engine: GameEngine,
  palette: BlendedPalette,
  groundScreenY: Float,
  scale: Float,
) {
  val w = size.width
  val h = size.height
  val camX = engine.playerX
  val time = engine.worldTime
  val style = engine.currentBiome.style

  // 1. Deep multi-stop atmospheric sky gradient
  drawRect(
    brush =
      Brush.verticalGradient(
        colorStops =
          arrayOf(
            0.0f to palette.skyTop,
            0.52f to palette.skyMid,
            0.84f to palette.skyHorizon,
            1.0f to palette.groundFill,
          )
      ),
    size = size,
  )

  // 2. Twinkling celestial starfield
  for (i in 0 until 54) {
    val seedX = ((i * 197.3f + 43f) % 1000f) / 1000f
    val seedY = ((i * 311.7f + 19f) % 1000f) / 1000f
    val sx = ((seedX * w - camX * 0.015f * scale) % w + w) % w
    val sy = seedY * groundScreenY * 0.72f
    val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(time * (1.8f + (i % 5) * 0.6f) + i))
    val r = (1.1f + (i % 3) * 0.7f) * scale.coerceIn(0.6f, 1.3f)
    drawCircle(
      color = palette.celestialCore.copy(alpha = twinkle * 0.72f),
      radius = r,
      center = Offset(sx, sy),
    )
  }

  // 3. Shooting Stars / Starfall Meteors
  for (star in engine.shootingStars) {
    val t = (star.age / star.duration).coerceIn(0f, 1f)
    val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
    val hx = star.xNorm * w
    val hy = star.yNorm * groundScreenY
    val tx = hx - star.vxNorm * w * 0.16f
    val ty = hy - star.vyNorm * groundScreenY * 0.16f
    drawLine(
      brush = Brush.linearGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), Offset(hx, hy), Offset(tx, ty)),
      start = Offset(hx, hy),
      end = Offset(tx, ty),
      strokeWidth = 2.6f * scale,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
    drawCircle(color = Color.White.copy(alpha = alpha), radius = 3f * scale, center = Offset(hx, hy))
  }

  // 4. Ethereal aurora curtains in upper sky
  drawAuroraCurtain(palette.accentGlow, w, groundScreenY, time, phaseOffset = 0f, alpha = 0.15f)
  drawAuroraCurtain(palette.celestialHalo, w, groundScreenY, time, phaseOffset = 2.1f, alpha = 0.10f)

  // 5. Giant luminous Celestial Body (Sun / Eclipse Moon / Skyforge Halo)
  val celX = w * 0.74f - sin(camX * 0.00018f) * w * 0.06f
  val celY = groundScreenY * 0.35f
  val celRadius = (minOf(w, h) * 0.115f).coerceIn(36f, 84f)

  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(palette.celestialHalo.copy(alpha = 0.44f), Color.Transparent),
        center = Offset(celX, celY),
        radius = celRadius * 3.7f,
      ),
    radius = celRadius * 3.7f,
    center = Offset(celX, celY),
    blendMode = BlendMode.Screen,
  )
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(palette.celestialCore.copy(alpha = 0.78f), Color.Transparent),
        center = Offset(celX, celY),
        radius = celRadius * 1.9f,
      ),
    radius = celRadius * 1.9f,
    center = Offset(celX, celY),
    blendMode = BlendMode.Screen,
  )
  drawCircle(color = palette.celestialCore, radius = celRadius, center = Offset(celX, celY))

  // Eclipse crescent for Grotto / Citadel / Zenith
  if (style == BiomeStyle.GROTTO || style == BiomeStyle.CITADEL || style == BiomeStyle.ZENITH) {
    val eclipseAlpha =
      if (engine.previousBiome.style == BiomeStyle.REEDLANDS) engine.biomeBlend else 1f
    drawCircle(
      color = palette.skyTop.copy(alpha = 0.92f * eclipseAlpha),
      radius = celRadius * 0.84f,
      center = Offset(celX - celRadius * 0.24f, celY - celRadius * 0.08f),
    )
  }

  // Twin celestial orbital rings for Sakura Cloudfall Skyforge summit
  if (style == BiomeStyle.SKYFORGE) {
    rotate(degrees = -18f, pivot = Offset(celX, celY)) {
      drawOval(
        color = palette.accentGlow.copy(alpha = 0.55f),
        topLeft = Offset(celX - celRadius * 1.8f, celY - celRadius * 0.42f),
        size = Size(celRadius * 3.6f, celRadius * 0.84f),
        style = Stroke(width = 2.6f * scale),
        blendMode = BlendMode.Screen,
      )
    }
  }

  // Soft drifting cloud bands for Sakura Cloudfall map
  if (engine.activeMap == GameMap.SAKURA_CLOUDFALL) {
    drawDriftingClouds(palette.celestialHalo, w, groundScreenY, camX, scale)
  }

  // 6. Far parallax mountain ridges
  drawParallaxRidge(
    color = palette.farLayer,
    baseY = groundScreenY,
    camX = camX * 0.09f * scale,
    amplitude = groundScreenY * 0.24f,
    wavelength = 380f * scale,
    seed = if (engine.activeMap == GameMap.SAKURA_CLOUDFALL) 4.4f else 1.2f,
  )

  // 7. Mid parallax silhouettes & map-specific landmarks
  drawParallaxRidge(
    color = palette.midLayer,
    baseY = groundScreenY + 8f,
    camX = camX * 0.18f * scale,
    amplitude = groundScreenY * 0.15f,
    wavelength = 260f * scale,
    seed = 3.7f,
  )
  drawBiomeMidLandmarks(engine, palette, groundScreenY, scale, camX, time)

  // 8. Horizon luminous atmospheric haze
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color.Transparent, palette.accentGlow.copy(alpha = 0.15f)),
        startY = groundScreenY - 120f * scale,
        endY = groundScreenY,
      ),
    topLeft = Offset(0f, groundScreenY - 120f * scale),
    size = Size(w, 120f * scale),
    blendMode = BlendMode.Screen,
  )

  // 9. Atmospheric Foreground Particles (Sakura Petals, Rising Lanterns, or Fireflies)
  drawAmbientBiomeParticles(style, palette, w, groundScreenY, camX, scale, time)
}

private fun DrawScope.drawDriftingClouds(
  tint: Color,
  w: Float,
  groundY: Float,
  camX: Float,
  scale: Float,
) {
  for (i in 0 until 6) {
    val span = w + 320f * scale
    val cx = (((i * 290f * scale - camX * 0.055f * scale) % span) + span) % span - 160f * scale
    val cy = groundY * (0.24f + (i % 3) * 0.16f)
    val cw = (140f + (i % 3) * 45f) * scale
    val ch = 26f * scale
    drawRoundRect(
      color = tint.copy(alpha = 0.16f),
      topLeft = Offset(cx, cy),
      size = Size(cw, ch),
      cornerRadius = CornerRadius(ch * 0.5f),
      blendMode = BlendMode.Screen,
    )
  }
}

private fun DrawScope.drawAmbientBiomeParticles(
  style: BiomeStyle,
  palette: BlendedPalette,
  w: Float,
  groundY: Float,
  camX: Float,
  scale: Float,
  time: Float,
) {
  when (style) {
    BiomeStyle.BLOSSOM_TEMPLE -> {
      // Drifting glowing Sakura cherry blossom petals!
      for (i in 0 until 26) {
        val px = (((i * 187f - camX * 0.45f * scale - time * 55f * scale) % (w + 90f)) + (w + 90f)) % (w + 90f) - 45f
        val py = (((i * 73f + time * (26f + (i % 4) * 9f) * scale) % (groundY + 20f)))
        val rot = time * (55f + (i % 5) * 20f) + i * 33f
        val pw = (6.5f + (i % 3) * 2f) * scale
        val ph = pw * 0.55f
        rotate(degrees = rot, pivot = Offset(px, py)) {
          drawOval(
            color = Color(0xFFFFB7D5).copy(alpha = 0.85f),
            topLeft = Offset(px - pw * 0.5f, py - ph * 0.5f),
            size = Size(pw, ph),
          )
        }
      }
    }

    BiomeStyle.CRIMSON_SHRINE -> {
      // Gently rising glowing spirit paper lanterns (chochin)
      for (i in 0 until 16) {
        val lx = (((i * 231f - camX * 0.28f * scale) % (w + 80f)) + (w + 80f)) % (w + 80f) - 40f
        val rawY = (groundY - ((i * 67f + time * (16f + (i % 3) * 7f) * scale) % (groundY * 0.9f)))
        val sway = sin(time * 1.9f + i) * 7f * scale
        val pos = Offset(lx + sway, rawY)
        drawCircle(
          color = Color(0xFFFF8A5B).copy(alpha = 0.28f),
          radius = 15f * scale,
          center = pos,
          blendMode = BlendMode.Screen,
        )
        drawRoundRect(
          color = Color(0xFFFFD8A8),
          topLeft = Offset(pos.x - 4.5f * scale, pos.y - 6.5f * scale),
          size = Size(9f * scale, 13f * scale),
          cornerRadius = CornerRadius(3f * scale),
        )
      }
    }

    else -> {
      // Radiant drifting firefly motes
      for (i in 0 until 20) {
        val fx = (((i * 213f - camX * 0.42f * scale) % (w + 80f)) + (w + 80f)) % (w + 80f) - 40f
        val fy = groundY - 22f * scale - ((i * 53f) % (groundY * 0.55f)) +
          sin(time * 2.2f + i * 1.3f) * 14f * scale
        val pulse = 0.45f + 0.55f * sin(time * 3.4f + i)
        drawCircle(
          color = palette.accentGlow.copy(alpha = 0.25f * pulse),
          radius = 8f * scale,
          center = Offset(fx, fy),
          blendMode = BlendMode.Screen,
        )
        drawCircle(
          color = palette.celestialCore.copy(alpha = 0.85f * pulse),
          radius = 2.1f * scale,
          center = Offset(fx, fy),
        )
      }
    }
  }
}

private fun DrawScope.drawAuroraCurtain(
  tint: Color,
  w: Float,
  groundY: Float,
  time: Float,
  phaseOffset: Float,
  alpha: Float,
) {
  val path = Path()
  val topY = groundY * 0.14f
  val bandH = groundY * 0.22f
  val steps = 16
  path.moveTo(0f, topY)
  for (i in 0..steps) {
    val t = i.toFloat() / steps
    val x = t * w
    val wave = sin(t * PI.toFloat() * 2.4f + time * 0.45f + phaseOffset) * 26f
    path.lineTo(x, topY + wave)
  }
  for (i in steps downTo 0) {
    val t = i.toFloat() / steps
    val x = t * w
    val wave = cos(t * PI.toFloat() * 2.0f + time * 0.35f + phaseOffset) * 24f
    path.lineTo(x, topY + bandH + wave)
  }
  path.close()
  drawPath(
    path = path,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color.Transparent, tint.copy(alpha = alpha), Color.Transparent),
        startY = topY - 30f,
        endY = topY + bandH + 30f,
      ),
    blendMode = BlendMode.Screen,
  )
}

private fun DrawScope.drawParallaxRidge(
  color: Color,
  baseY: Float,
  camX: Float,
  amplitude: Float,
  wavelength: Float,
  seed: Float,
) {
  val path = Path()
  path.moveTo(0f, baseY + 60f)
  val stepPx = 28f
  var x = 0f
  while (x <= size.width + stepPx) {
    val wx = (x + camX) / wavelength
    val h =
      (sin(wx + seed) * 0.55f + sin(wx * 2.3f + seed * 1.9f) * 0.28f + cos(wx * 0.6f) * 0.17f)
    val y = baseY - (0.45f + 0.55f * ((h + 1f) * 0.5f)) * amplitude
    path.lineTo(x, y)
    x += stepPx
  }
  path.lineTo(size.width + stepPx, baseY + 60f)
  path.close()
  drawPath(path, color = color)
}

private fun DrawScope.drawBiomeMidLandmarks(
  engine: GameEngine,
  palette: BlendedPalette,
  groundY: Float,
  scale: Float,
  camX: Float,
  time: Float,
) {
  val w = size.width
  val spacing = 360f * scale
  val scroll = camX * 0.32f * scale
  val firstIdx = floor((scroll - spacing) / spacing).toInt()
  val lastIdx = floor((scroll + w + spacing) / spacing).toInt()
  val style = engine.currentBiome.style

  for (idx in firstIdx..lastIdx) {
    val x = idx * spacing - scroll
    when (style) {
      BiomeStyle.GROTTO, BiomeStyle.CITADEL, BiomeStyle.ZENITH -> {
        val pillarW = 36f * scale
        drawRect(
          color = palette.nearLayer.copy(alpha = 0.82f),
          topLeft = Offset(x - pillarW * 0.5f, 0f),
          size = Size(pillarW, groundY),
        )
        val archPath = Path().apply {
          moveTo(x, groundY * 0.36f)
          quadraticTo(x + spacing * 0.5f, groundY * 0.08f, x + spacing, groundY * 0.36f)
        }
        drawPath(
          path = archPath,
          color = palette.nearLayer,
          style = Stroke(width = 7f * scale, cap = StrokeCap.Round),
        )
        for (k in 1..5) {
          val t = k / 6f
          val lx = x + spacing * t
          val archY =
            (1 - t) * (1 - t) * (groundY * 0.36f) +
              2 * (1 - t) * t * (groundY * 0.08f) +
              t * t * (groundY * 0.36f)
          val cordLen = (18f + (k % 3) * 14f) * scale
          val sway = sin(time * 1.8f + idx + k) * 3f * scale
          val lanternPos = Offset(lx + sway, archY + cordLen)
          drawLine(
            color = palette.accentGlow.copy(alpha = 0.4f),
            start = Offset(lx, archY),
            end = lanternPos,
            strokeWidth = 1.4f * scale,
          )
          drawCircle(
            color = palette.accentGlow.copy(alpha = 0.32f),
            radius = 12f * scale,
            center = lanternPos,
            blendMode = BlendMode.Screen,
          )
          drawCircle(color = palette.celestialCore, radius = 3.2f * scale, center = lanternPos)
        }
      }

      BiomeStyle.BLOSSOM_TEMPLE, BiomeStyle.CRIMSON_SHRINE -> {
        // Tiered Pagoda Temple & Curved Torii Silhouette
        val pagodaX = x + 90f * scale
        val baseW = 78f * scale
        for (tier in 0..2) {
          val tw = baseW * (1f - tier * 0.22f)
          val ty = groundY - (36f + tier * 38f) * scale
          drawRect(
            color = palette.nearLayer,
            topLeft = Offset(pagodaX - tw * 0.35f, ty),
            size = Size(tw * 0.7f, 38f * scale),
          )
          // Upturned pagoda eaves
          val roof = Path().apply {
            moveTo(pagodaX - tw * 0.75f, ty + 4f * scale)
            quadraticTo(pagodaX, ty - 14f * scale, pagodaX + tw * 0.75f, ty + 4f * scale)
            lineTo(pagodaX + tw * 0.55f, ty + 11f * scale)
            lineTo(pagodaX - tw * 0.55f, ty + 11f * scale)
            close()
          }
          drawPath(roof, color = palette.nearLayer)
          drawCircle(
            color = palette.accentGlow.copy(alpha = 0.45f),
            radius = 6f * scale,
            center = Offset(pagodaX, ty + 16f * scale),
            blendMode = BlendMode.Screen,
          )
        }
      }

      BiomeStyle.JADE_CASCADES -> {
        // Shimmering Distant Celestial Waterfalls
        val wfX = x + 120f * scale
        val wfW = (34f + (abs(idx * 17) % 24)) * scale
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, palette.accentGlow.copy(alpha = 0.36f), palette.rimLight.copy(alpha = 0.6f)),
              startY = groundY * 0.18f,
              endY = groundY,
            ),
          topLeft = Offset(wfX, groundY * 0.18f),
          size = Size(wfW, groundY * 0.82f),
          blendMode = BlendMode.Screen,
        )
        // Mist cloud at base of waterfall
        drawOval(
          color = palette.rimLight.copy(alpha = 0.30f),
          topLeft = Offset(wfX - wfW * 0.5f, groundY - 22f * scale),
          size = Size(wfW * 2f, 36f * scale),
          blendMode = BlendMode.Screen,
        )
      }

      BiomeStyle.SKYFORGE -> {
        // Floating Forged Star Monoliths in mid-sky
        val obX = x + 110f * scale
        val bob = sin(time * 1.6f + idx) * 10f * scale
        val obY = groundY * 0.46f + bob
        val diamond = Path().apply {
          moveTo(obX, obY - 48f * scale)
          lineTo(obX + 18f * scale, obY)
          lineTo(obX, obY + 48f * scale)
          lineTo(obX - 18f * scale, obY)
          close()
        }
        drawPath(diamond, color = palette.nearLayer)
        drawPath(diamond, color = palette.accentGlow.copy(alpha = 0.7f), style = Stroke(width = 2f * scale))
      }

      BiomeStyle.REEDLANDS -> {
        val reedCount = 7
        for (r in 0 until reedCount) {
          val rx = x + (r * 46f + (abs(idx * 31 + r * 17) % 28)) * scale
          val rh = (55f + (abs(idx * 13 + r * 29) % 70)) * scale
          val sway = sin(time * 2.1f + r + idx * 0.7f) * 8f * scale
          val reedPath = Path().apply {
            moveTo(rx, groundY + 4f)
            quadraticTo(rx + sway * 0.5f, groundY - rh * 0.55f, rx + sway, groundY - rh)
          }
          drawPath(
            path = reedPath,
            color = palette.nearLayer,
            style = Stroke(width = 2.6f * scale, cap = StrokeCap.Round),
          )
          if (r % 2 == 0) {
            drawCircle(
              color = palette.accentGlow.copy(alpha = 0.28f),
              radius = 9f * scale,
              center = Offset(rx + sway, groundY - rh),
              blendMode = BlendMode.Screen,
            )
            drawCircle(
              color = palette.celestialCore.copy(alpha = 0.9f),
              radius = 2.4f * scale,
              center = Offset(rx + sway, groundY - rh),
            )
          }
        }
      }
    }
  }
}

fun DrawScope.drawTerrainAndPlatforms(
  engine: GameEngine,
  palette: BlendedPalette,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val h = size.height
  val time = engine.worldTime

  for (seg in engine.grounds) {
    val left = worldToScreenX(seg.startX)
    val right = worldToScreenX(seg.endX)
    if (right < -40f || left > size.width + 40f) continue
    val topY = worldToScreenY(seg.groundY)
    val segW = right - left

    when (seg.kind) {
      GroundKind.SOLID -> {
        drawRect(
          color = palette.groundFill,
          topLeft = Offset(left, topY),
          size = Size(segW + 1.5f, h - topY + 20f),
        )
        val strataH = 44f * scale
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(palette.groundSubLayer, palette.groundFill),
              startY = topY,
              endY = topY + strataH,
            ),
          topLeft = Offset(left, topY),
          size = Size(segW + 1.5f, strataH),
        )
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, palette.rimLight.copy(alpha = 0.34f)),
              startY = topY - 14f * scale,
              endY = topY,
            ),
          topLeft = Offset(left, topY - 14f * scale),
          size = Size(segW + 1f, 14f * scale),
          blendMode = BlendMode.Screen,
        )
        drawLine(
          color = palette.rimLight,
          start = Offset(left, topY),
          end = Offset(right, topY),
          strokeWidth = 3.8f * scale,
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = palette.accentGlow.copy(alpha = 0.5f),
          radius = 6f * scale,
          center = Offset(right, topY),
          blendMode = BlendMode.Screen,
        )
      }

      GroundKind.BRINE_POOL -> {
        val basinDepth = 58f * scale
        val waterY = topY + 12f * scale
        drawRect(
          color = palette.groundFill,
          topLeft = Offset(left, topY + basinDepth),
          size = Size(segW + 2f, h - (topY + basinDepth) + 20f),
        )
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color(0xFF47F3D8).copy(alpha = 0.85f), Color(0xFF0E4D64)),
              startY = waterY,
              endY = topY + basinDepth,
            ),
          topLeft = Offset(left, waterY),
          size = Size(segW + 1f, basinDepth - 12f * scale),
        )
        val wavePath = Path()
        val steps = 14
        for (i in 0..steps) {
          val t = i.toFloat() / steps
          val wx = left + segW * t
          val wy = waterY + sin(t * 16f + time * 6f) * 2.5f * scale
          if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
        }
        drawPath(
          path = wavePath,
          color = Color(0xFFD6FFF9),
          style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
        )
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color(0xFF47F3D8).copy(alpha = 0.25f)),
              startY = waterY - 26f * scale,
              endY = waterY,
            ),
          topLeft = Offset(left, waterY - 26f * scale),
          size = Size(segW, 26f * scale),
          blendMode = BlendMode.Screen,
        )
      }

      GroundKind.CHASM -> {
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, palette.accentGlow.copy(alpha = 0.14f), palette.skyTop),
              startY = topY - 12f * scale,
              endY = h,
            ),
          topLeft = Offset(left, topY - 12f * scale),
          size = Size(segW, h - topY + 20f),
        )
      }
    }
  }

  for (plat in engine.platforms) {
    val left = worldToScreenX(plat.startX)
    val right = worldToScreenX(plat.endX)
    if (right < -40f || left > size.width + 40f) continue
    val topY = worldToScreenY(plat.y)
    val platH = plat.thickness * scale
    val platW = right - left

    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(palette.accentGlow.copy(alpha = 0.28f), Color.Transparent),
          startY = topY + platH,
          endY = topY + platH + 34f * scale,
        ),
      topLeft = Offset(left + 8f * scale, topY + platH),
      size = Size((platW - 16f * scale).coerceAtLeast(4f), 34f * scale),
      blendMode = BlendMode.Screen,
    )

    val slabPath = Path().apply {
      moveTo(left, topY)
      lineTo(right, topY)
      lineTo(right - 14f * scale, topY + platH)
      lineTo(left + 14f * scale, topY + platH)
      close()
    }
    drawPath(slabPath, color = palette.groundSubLayer)
    drawLine(
      color = palette.rimLight,
      start = Offset(left, topY),
      end = Offset(right, topY),
      strokeWidth = 4f * scale,
      cap = StrokeCap.Round,
    )
  }
}

fun DrawScope.drawUmbraTide(
  engine: GameEngine,
  scale: Float,
) {
  val h = size.height
  val time = engine.worldTime
  val baseWidth = (24f + engine.umbraThreat * 145f) * scale
  val tidePath = Path().apply {
    moveTo(0f, 0f)
    val steps = 18
    for (i in 0..steps) {
      val t = i.toFloat() / steps
      val y = t * h
      val jag =
        sin(t * 22f - time * 9.5f) * 16f * scale +
          cos(t * 11f + time * 6.2f) * 10f * scale
      lineTo((baseWidth + jag).coerceAtLeast(8f), y)
    }
    lineTo(0f, h)
    close()
  }

  drawPath(
    path = tidePath,
    color = Color(0xFF8B2FC9).copy(alpha = 0.55f),
    style = Stroke(width = 14f * scale),
    blendMode = BlendMode.Screen,
  )
  drawPath(
    path = tidePath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color(0xFF04010A), Color(0xFF160529), Color(0xFF42105E)),
        startX = 0f,
        endX = baseWidth + 24f * scale,
      ),
  )
  drawPath(
    path = tidePath,
    color = Color(0xFFD966FF).copy(alpha = 0.85f),
    style = Stroke(width = 2.6f * scale),
  )
}
