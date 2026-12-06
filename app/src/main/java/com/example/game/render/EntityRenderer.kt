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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.GameEngine
import com.example.game.engine.ParticleKind
import com.example.game.model.ObstacleKind
import com.example.game.model.ShiftForm
import com.example.game.model.WorldObstacle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawWorldEntities(
  engine: GameEngine,
  palette: BlendedPalette,
  highContrast: Boolean,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val time = engine.worldTime

  // 1. Obstacles & interactive structures
  for (obs in engine.obstacles) {
    if (obs.shattered) continue
    val sx = worldToScreenX(obs.x)
    if (sx < -220f * scale || sx > size.width + 220f * scale) continue
    val sy = worldToScreenY(obs.y)
    when (obs.kind) {
      ObstacleKind.UPDRAFT_GEYSER -> drawUpdraftGeyser(sx, sy, obs, scale, time)
      ObstacleKind.LOTUS_SPRING_PAD -> drawLotusSpringPad(sx, sy, obs, scale, time)
      ObstacleKind.SANCTUARY_GATE -> drawSanctuaryGate(sx, sy, obs, palette, scale, time)
      ObstacleKind.AMBER_MONOLITH -> drawAmberMonolith(sx, sy, obs, scale, time, highContrast)
      ObstacleKind.VOID_OVERHANG -> drawVoidOverhang(sx, sy, obs, scale, time, highContrast)
      ObstacleKind.THORN_BARRIER -> drawThornBarrier(sx, sy, obs, scale, time, highContrast)
      ObstacleKind.PRISM_RING -> drawPrismRing(sx, sy, obs, scale, time)
    }
  }

  // 2. Lumina Motes
  for (mote in engine.motes) {
    if (mote.collected) continue
    val mx = worldToScreenX(mote.x)
    if (mx < -40f || mx > size.width + 40f) continue
    val bob = sin(time * 4.5f + mote.phase) * 5f * scale
    val my = worldToScreenY(mote.y) + bob
    val r = 7.5f * scale
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(palette.accentGlow.copy(alpha = 0.55f), Color.Transparent),
          center = Offset(mx, my),
          radius = r * 2.8f,
        ),
      radius = r * 2.8f,
      center = Offset(mx, my),
      blendMode = BlendMode.Screen,
    )
    val diamond = Path().apply {
      moveTo(mx, my - r)
      lineTo(mx + r * 0.72f, my)
      lineTo(mx, my + r)
      lineTo(mx - r * 0.72f, my)
      close()
    }
    drawPath(diamond, color = Color.White)
    drawPath(diamond, color = palette.rimLight, style = Stroke(width = 1.6f * scale))
  }

  // 3. Afterimage ghosts (speed blur & morph echo)
  for (ghost in engine.afterimages) {
    val alpha = (1f - ghost.age / ghost.duration).coerceIn(0f, 1f) * 0.48f
    val gx = worldToScreenX(ghost.x)
    val gy = worldToScreenY(ghost.y)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(ghost.color.copy(alpha = alpha), Color.Transparent),
          center = Offset(gx, gy - ghost.form.height * 0.5f * scale),
          radius = 40f * scale,
        ),
      radius = 40f * scale,
      center = Offset(gx, gy - ghost.form.height * 0.5f * scale),
      blendMode = BlendMode.Screen,
    )
  }

  // 3.5. Procedural Luminous Slipstream Trail Ribbon (flares intensely after every shapeshift!)
  drawShiftSlipstreamTrail(engine, worldToScreenX, worldToScreenY, scale)

  // 4. Player Character + Astral Ribbon
  drawAstralRibbon(engine, worldToScreenX, worldToScreenY, scale)
  drawPlayerCharacter(engine, worldToScreenX, worldToScreenY, scale)

  // 5. Expanding Morph & Impact Shockwave Rings
  for (ring in engine.shockwaves) {
    val t = (ring.age / ring.duration).coerceIn(0f, 1f)
    val rad = (12f + ring.maxRadius * (1f - (1f - t) * (1f - t))) * scale
    val alpha = (1f - t) * 0.88f
    val cx = worldToScreenX(ring.x)
    val cy = worldToScreenY(ring.y)
    drawCircle(
      color = ring.color.copy(alpha = alpha),
      radius = rad,
      center = Offset(cx, cy),
      style = Stroke(width = (5.8f * (1f - t) + 1.2f) * scale),
      blendMode = BlendMode.Screen,
    )
  }

  // 6. Procedural Luminous Particles (Sparks, Star Flares, Speed Lines, Jetpack Plume, Crystal Shards)
  drawProceduralParticles(engine, worldToScreenX, worldToScreenY, scale)

  // 7. Diegetic World Prompts & Floating Callouts (crisp native text in world space)
  drawWorldLabels(engine, worldToScreenX, worldToScreenY, scale)
}

private fun DrawScope.drawShiftSlipstreamTrail(
  engine: GameEngine,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val points = engine.particleEngine.trailPoints
  if (points.size < 2) return

  for (i in 0 until points.size - 1) {
    val p0 = points[i]
    val p1 = points[i + 1]
    val lifeFrac = (1f - p0.age / p0.lifetime).coerceIn(0f, 1f)
    val segFrac = (i + 1).toFloat() / points.size
    val alpha = (lifeFrac * segFrac * p0.intensity).coerceIn(0f, 1f)
    if (alpha <= 0.02f) continue

    val start = Offset(worldToScreenX(p0.x), worldToScreenY(p0.y))
    val end = Offset(worldToScreenX(p1.x), worldToScreenY(p1.y))
    val baseW = p0.width * (0.28f + 0.72f * segFrac) * scale

    // Pass 1: Wide additive outer bloom
    drawLine(
      color = p0.secondaryColor.copy(alpha = alpha * 0.34f),
      start = start,
      end = end,
      strokeWidth = baseW * 2.2f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
    // Pass 2: Vibrant inner colored slipstream
    drawLine(
      color = p0.primaryColor.copy(alpha = alpha * 0.75f),
      start = start,
      end = end,
      strokeWidth = baseW * 0.95f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
    // Pass 3: White-hot plasma thread core
    drawLine(
      color = Color.White.copy(alpha = alpha * 0.85f),
      start = start,
      end = end,
      strokeWidth = (baseW * 0.28f).coerceAtLeast(1.4f * scale),
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
  }
}

private fun DrawScope.drawProceduralParticles(
  engine: GameEngine,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val time = engine.worldTime
  for (p in engine.particleEngine.particles) {
    val alpha = (1f - p.age / p.lifetime).coerceIn(0f, 1f)
    val px = worldToScreenX(p.x)
    val py = worldToScreenY(p.y)
    if (px < -160f || px > size.width + 160f) continue
    val r = p.radius * scale * (0.35f + 0.65f * alpha)

    when (p.kind) {
      ParticleKind.SPARK_STREAK -> {
        val tailX = px - p.vx * 0.032f * p.streakScale * scale
        val tailY = py - p.vy * 0.032f * p.streakScale * scale
        // Soft luminous outer bloom streak
        drawLine(
          color = p.color.copy(alpha = alpha * 0.52f),
          start = Offset(tailX, tailY),
          end = Offset(px, py),
          strokeWidth = r * 2.5f,
          cap = StrokeCap.Round,
          blendMode = BlendMode.Screen,
        )
        // Razor-sharp white-hot spark core
        drawLine(
          color = p.coreColor.copy(alpha = alpha * 0.96f),
          start = Offset(tailX * 0.55f + px * 0.45f, tailY * 0.55f + py * 0.45f),
          end = Offset(px, py),
          strokeWidth = (r * 0.9f).coerceAtLeast(1.3f * scale),
          cap = StrokeCap.Round,
          blendMode = BlendMode.Screen,
        )
      }

      ParticleKind.STAR_FLARE -> {
        val twinkle = (0.65f + 0.35f * sin(time * 24f + p.flickerPhase)).coerceIn(0.3f, 1f)
        val starR = r * 2.1f * twinkle
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(p.color.copy(alpha = alpha * 0.65f * twinkle), Color.Transparent),
              center = Offset(px, py),
              radius = starR * 1.9f,
            ),
          radius = starR * 1.9f,
          center = Offset(px, py),
          blendMode = BlendMode.Screen,
        )
        // 4-point celestial star cross
        val starPath = Path().apply {
          moveTo(px, py - starR)
          lineTo(px + starR * 0.24f, py - starR * 0.24f)
          lineTo(px + starR, py)
          lineTo(px + starR * 0.24f, py + starR * 0.24f)
          lineTo(px, py + starR)
          lineTo(px - starR * 0.24f, py + starR * 0.24f)
          lineTo(px - starR, py)
          lineTo(px - starR * 0.24f, py - starR * 0.24f)
          close()
        }
        drawPath(starPath, color = p.coreColor.copy(alpha = alpha * twinkle), blendMode = BlendMode.Screen)
      }

      ParticleKind.SPEED_LINE -> {
        val lineLen = (48f + p.streakScale * 26f) * scale * alpha
        drawLine(
          brush =
            Brush.horizontalGradient(
              colors = listOf(Color.Transparent, p.color.copy(alpha = alpha * 0.55f), Color.White.copy(alpha = alpha * 0.85f)),
              startX = px - lineLen,
              endX = px,
            ),
          start = Offset(px - lineLen, py),
          end = Offset(px, py),
          strokeWidth = (p.radius * scale).coerceAtLeast(1.5f),
          cap = StrokeCap.Round,
          blendMode = BlendMode.Screen,
        )
      }

      ParticleKind.JET_THRUST -> {
        val tailX = px - p.vx * 0.024f * p.streakScale * scale
        val tailY = py - p.vy * 0.024f * p.streakScale * scale
        drawLine(
          color = p.color.copy(alpha = alpha * 0.7f),
          start = Offset(tailX, tailY),
          end = Offset(px, py),
          strokeWidth = r * 2.2f,
          cap = StrokeCap.Round,
          blendMode = BlendMode.Screen,
        )
        drawCircle(
          color = p.coreColor.copy(alpha = alpha * 0.92f),
          radius = r * 0.72f,
          center = Offset(px, py),
          blendMode = BlendMode.Screen,
        )
      }

      ParticleKind.CRYSTAL_SHARD -> {
        rotate(degrees = p.rotation, pivot = Offset(px, py)) {
          val shard = Path().apply {
            moveTo(px, py - r * 1.4f)
            lineTo(px + r * 0.9f, py)
            lineTo(px, py + r * 1.1f)
            lineTo(px - r * 0.8f, py - r * 0.2f)
            close()
          }
          drawPath(shard, color = p.color.copy(alpha = alpha))
          drawPath(shard, color = Color.White.copy(alpha = alpha * 0.75f), style = Stroke(width = 1.2f * scale))
        }
      }

      ParticleKind.ORB_GLOW -> {
        drawCircle(
          color = p.color.copy(alpha = alpha * 0.45f),
          radius = r * 2.2f,
          center = Offset(px, py),
          blendMode = BlendMode.Screen,
        )
        drawCircle(
          color = p.color.copy(alpha = alpha),
          radius = r,
          center = Offset(px, py),
        )
      }
    }
  }
}

private fun DrawScope.drawUpdraftGeyser(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val topY = sy - h

  // Radiant vertical cyan light column
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color.Transparent, Color(0xFF47E6FF).copy(alpha = 0.46f), Color(0xFFA8F7FF).copy(alpha = 0.75f)),
        startY = topY,
        endY = sy,
      ),
    topLeft = Offset(sx - w * 0.5f, topY),
    size = Size(w, h),
    blendMode = BlendMode.Screen,
  )

  // Rising animated energy wind ribbons
  for (i in 0..3) {
    val offset = ((time * 1.6f + i * 0.25f) % 1f)
    val ry = sy - offset * h
    val rx = sx + sin(offset * 8f + i * 2f) * w * 0.24f
    val ribbonAlpha = sin(offset * PI.toFloat()).coerceIn(0f, 1f) * 0.9f
    drawLine(
      color = Color(0xFFE0FFFF).copy(alpha = ribbonAlpha),
      start = Offset(rx, ry + 26f * scale),
      end = Offset(rx, ry - 26f * scale),
      strokeWidth = 3f * scale,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
  }

  // Glowing base emitter
  drawOval(
    color = Color(0xFF7DF9FF).copy(alpha = 0.7f),
    topLeft = Offset(sx - w * 0.55f, sy - 7f * scale),
    size = Size(w * 1.1f, 14f * scale),
    blendMode = BlendMode.Screen,
  )
}

private fun DrawScope.drawLotusSpringPad(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val pulse = 0.8f + 0.2f * sin(time * 8f)
  val springLift = if (obs.triggered) 9f * scale else 0f

  // Upward luminous jade-cyan bloom
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFF4BF2C5).copy(alpha = 0.55f * pulse), Color.Transparent),
        center = Offset(sx, sy - h * 0.6f),
        radius = w * 0.9f,
      ),
    radius = w * 0.9f,
    center = Offset(sx, sy - h * 0.6f),
    blendMode = BlendMode.Screen,
  )

  // Three curved glowing lotus petals
  for (offset in listOf(-0.32f, 0f, 0.32f)) {
    val petal = Path().apply {
      moveTo(sx + offset * w * 0.6f, sy)
      quadraticTo(
        sx + offset * w * 1.25f,
        sy - h * 1.15f - springLift,
        sx + offset * w * 0.25f,
        sy - h * 0.85f - springLift,
      )
      quadraticTo(sx, sy - h * 0.3f, sx + offset * w * 0.6f, sy)
      close()
    }
    drawPath(petal, color = Color(0xFF2CEAA3).copy(alpha = 0.9f))
    drawPath(petal, color = Color(0xFFE0FFF8), style = Stroke(width = 1.8f * scale))
  }

  // Rising upward chevron hint
  val chevShift = ((time * 2.4f) % 1f) * 26f * scale
  val cy = sy - h - 8f * scale - chevShift
  val chevAlpha = (1f - ((time * 2.4f) % 1f)) * 0.9f
  val chev = Path().apply {
    moveTo(sx - 12f * scale, cy + 7f * scale)
    lineTo(sx, cy)
    lineTo(sx + 12f * scale, cy + 7f * scale)
  }
  drawPath(
    chev,
    color = Color(0xFFB8FFF0).copy(alpha = chevAlpha),
    style = Stroke(width = 2.6f * scale, cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawSanctuaryGate(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  palette: BlendedPalette,
  scale: Float,
  time: Float,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val pulse = 0.75f + 0.25f * sin(time * 4f)

  // Ambient aura between pillars
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(palette.accentGlow.copy(alpha = 0.35f * pulse), Color.Transparent),
        startY = sy - h,
        endY = sy,
      ),
    topLeft = Offset(sx - w * 0.42f, sy - h),
    size = Size(w * 0.84f, h),
    blendMode = BlendMode.Screen,
  )
  // Twin ceremonial pillars
  val pillarW = 10f * scale
  drawRect(Color(0xFF1A1230), Offset(sx - w * 0.5f, sy - h), Size(pillarW, h))
  drawRect(Color(0xFF1A1230), Offset(sx + w * 0.5f - pillarW, sy - h), Size(pillarW, h))
  // Top torii lintel crossbeams
  drawRoundRect(
    color = Color(0xFF22163D),
    topLeft = Offset(sx - w * 0.68f, sy - h),
    size = Size(w * 1.36f, 14f * scale),
    cornerRadius = CornerRadius(4f * scale),
  )
  drawLine(
    color = palette.rimLight,
    start = Offset(sx - w * 0.68f, sy - h),
    end = Offset(sx + w * 0.68f, sy - h),
    strokeWidth = 3f * scale,
  )
  // Hanging luminous pennant
  drawRect(
    color = palette.accentGlow.copy(alpha = 0.85f),
    topLeft = Offset(sx - 6f * scale, sy - h + 16f * scale),
    size = Size(12f * scale, 34f * scale),
  )
}

private fun DrawScope.drawAmberMonolith(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
  highContrast: Boolean,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val pulse = 0.75f + 0.25f * sin(time * 6.5f)
  val glowColor = if (highContrast) Color(0xFFFFD600) else Color(0xFFFFA726)

  // Intense radiant amber core bloom
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(glowColor.copy(alpha = 0.58f * pulse), Color.Transparent),
        center = Offset(sx, sy - h * 0.52f),
        radius = h * 0.85f,
      ),
    radius = h * 0.85f,
    center = Offset(sx, sy - h * 0.52f),
    blendMode = BlendMode.Screen,
  )

  // Twin dark obsidian outer casing around blazing fracture core
  val leftSlab = Path().apply {
    moveTo(sx - w * 0.52f, sy)
    lineTo(sx - w * 0.34f, sy - h)
    lineTo(sx - w * 0.10f, sy - h * 0.96f)
    lineTo(sx - w * 0.14f, sy)
    close()
  }
  val rightSlab = Path().apply {
    moveTo(sx + w * 0.52f, sy)
    lineTo(sx + w * 0.34f, sy - h)
    lineTo(sx + w * 0.10f, sy - h * 0.96f)
    lineTo(sx + w * 0.14f, sy)
    close()
  }
  drawPath(leftSlab, color = Color(0xFF1E1324))
  drawPath(rightSlab, color = Color(0xFF1E1324))

  // Blazing golden crystal core seam
  drawLine(
    color = Color(0xFFFFF8D6),
    start = Offset(sx, sy - 6f * scale),
    end = Offset(sx, sy - h * 0.95f),
    strokeWidth = (8f + 3f * pulse) * scale,
    cap = StrokeCap.Round,
    blendMode = BlendMode.Screen,
  )
  // Fracture diamonds indicating shatterability
  for (k in 0..2) {
    val cy = sy - h * (0.25f + k * 0.26f)
    val dr = 7f * scale
    val dPath = Path().apply {
      moveTo(sx, cy - dr)
      lineTo(sx + dr * 0.7f, cy)
      lineTo(sx, cy + dr)
      lineTo(sx - dr * 0.7f, cy)
      close()
    }
    drawPath(dPath, color = glowColor)
  }
}

private fun DrawScope.drawVoidOverhang(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
  highContrast: Boolean,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val topY = sy - h * 0.5f
  val bottomY = sy + h * 0.5f
  val edgeColor = if (highContrast) Color(0xFFFF3366) else Color(0xFFFF5C6C)

  // Glowing crimson hazard aura
  drawRoundRect(
    color = edgeColor.copy(alpha = 0.24f),
    topLeft = Offset(sx - 6f * scale, topY - 6f * scale),
    size = Size(w + 12f * scale, h + 12f * scale),
    cornerRadius = CornerRadius(10f * scale),
    blendMode = BlendMode.Screen,
  )

  // Suspended dark crystal bridge
  drawRoundRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF280E26), Color(0xFF120616)),
        startY = topY,
        endY = bottomY,
      ),
    topLeft = Offset(sx, topY),
    size = Size(w, h),
    cornerRadius = CornerRadius(6f * scale),
  )

  // Downward spikes along the underside
  val teeth = (obs.width / 22f).toInt().coerceAtLeast(4)
  val step = w / teeth
  for (i in 0 until teeth) {
    val tx = sx + i * step + step * 0.5f
    val spike = Path().apply {
      moveTo(tx - step * 0.36f, bottomY)
      lineTo(tx, bottomY + 11f * scale)
      lineTo(tx + step * 0.36f, bottomY)
      close()
    }
    drawPath(spike, color = edgeColor)
  }

  // Luminous amber roll-under clearance chevrons below the overhang!
  val pulse = 0.45f + 0.55f * sin(time * 7f)
  val chevY = bottomY + 26f * scale
  drawLine(
    color = ShiftForm.BASTION.primaryColor.copy(alpha = 0.55f * pulse),
    start = Offset(sx + 10f * scale, chevY),
    end = Offset(sx + w - 10f * scale, chevY),
    strokeWidth = 2.4f * scale,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawThornBarrier(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
  highContrast: Boolean,
) {
  val w = obs.width * scale
  val h = obs.height * scale
  val pulse = 0.7f + 0.3f * sin(time * 7.5f)
  val spikeGlow = if (highContrast) Color(0xFFFF2E55) else Color(0xFFFF4D6D)

  // Soft crimson hazard halo
  drawOval(
    brush =
      Brush.radialGradient(
        colors = listOf(spikeGlow.copy(alpha = 0.42f * pulse), Color.Transparent),
        center = Offset(sx + w * 0.5f, sy - h * 0.5f),
        radius = w * 0.72f,
      ),
    topLeft = Offset(sx - w * 0.2f, sy - h * 1.5f),
    size = Size(w * 1.4f, h * 1.9f),
    blendMode = BlendMode.Screen,
  )

  // Dark domed thorn carapace base
  val basePath = Path().apply {
    moveTo(sx, sy)
    lineTo(sx + 8f * scale, sy - h * 0.62f)
    quadraticTo(sx + w * 0.5f, sy - h * 0.82f, sx + w - 8f * scale, sy - h * 0.62f)
    lineTo(sx + w, sy)
    close()
  }
  drawPath(basePath, color = Color(0xFF280B18))

  // Glowing jagged thorn spines along crest
  val count = (obs.width / 18f).toInt().coerceAtLeast(4)
  val step = (w - 16f * scale) / count
  for (i in 0 until count) {
    val bx = sx + 8f * scale + i * step + step * 0.5f
    val tipH = h * (0.95f + if (i % 2 == 0) 0.18f else 0f)
    val spike = Path().apply {
      moveTo(bx - step * 0.42f, sy - h * 0.56f)
      lineTo(bx, sy - tipH)
      lineTo(bx + step * 0.42f, sy - h * 0.56f)
      close()
    }
    drawPath(spike, color = spikeGlow)
    drawCircle(
      color = Color(0xFFFFD6DF),
      radius = 2.2f * scale,
      center = Offset(bx, sy - tipH),
    )
  }
}

private fun DrawScope.drawPrismRing(
  sx: Float,
  sy: Float,
  obs: WorldObstacle,
  scale: Float,
  time: Float,
) {
  val rx = obs.width * 0.5f * scale
  val ry = obs.height * 0.5f * scale
  val alpha = if (obs.triggered) 0.28f else 1f
  val pulse = 0.85f + 0.15f * sin(time * 8f)

  // Outer cyan bloom
  drawOval(
    color = Color(0xFF47E6FF).copy(alpha = 0.34f * alpha),
    topLeft = Offset(sx - rx * 1.45f, sy - ry * 1.18f),
    size = Size(rx * 2.9f, ry * 2.36f),
    style = Stroke(width = 12f * scale),
    blendMode = BlendMode.Screen,
  )
  // Crisp radiant elliptical ring
  drawOval(
    color = Color(0xFFE0FFFF).copy(alpha = 0.95f * alpha),
    topLeft = Offset(sx - rx * pulse, sy - ry * pulse),
    size = Size(rx * 2f * pulse, ry * 2f * pulse),
    style = Stroke(width = 4.2f * scale),
  )
  // Inner spinning prism glint
  if (!obs.triggered) {
    val orbAngle = time * 4.5f
    val ox = sx + cos(orbAngle) * rx * 0.95f
    val oy = sy + sin(orbAngle) * ry * 0.95f
    drawCircle(color = Color.White, radius = 4.5f * scale, center = Offset(ox, oy))
  }
}

private fun DrawScope.drawAstralRibbon(
  engine: GameEngine,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val nodes = engine.scarfNodes
  if (nodes.size < 2) return
  val aspect = engine.activeAspect

  val path = Path()
  path.moveTo(worldToScreenX(nodes[0].x), worldToScreenY(nodes[0].y))
  for (i in 1 until nodes.size) {
    path.lineTo(worldToScreenX(nodes[i].x), worldToScreenY(nodes[i].y))
  }

  // Luminous soft scarf glow
  drawPath(
    path = path,
    brush =
      Brush.horizontalGradient(
        colors = listOf(aspect.ribbonSecondary.copy(alpha = 0.45f), aspect.ribbonPrimary.copy(alpha = 0.7f)),
        startX = worldToScreenX(nodes.last().x),
        endX = worldToScreenX(nodes.first().x),
      ),
    style = Stroke(width = 15f * scale, cap = StrokeCap.Round),
    blendMode = BlendMode.Screen,
  )

  // Tapered vibrant silk ribbon body
  for (i in 0 until nodes.size - 1) {
    val t = 1f - i.toFloat() / nodes.size
    val width = (3.5f + t * 8.5f) * scale
    drawLine(
      color = if (i % 2 == 0) aspect.ribbonPrimary else aspect.ribbonSecondary,
      start = Offset(worldToScreenX(nodes[i].x), worldToScreenY(nodes[i].y)),
      end = Offset(worldToScreenX(nodes[i + 1].x), worldToScreenY(nodes[i + 1].y)),
      strokeWidth = width,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawPlayerCharacter(
  engine: GameEngine,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  // Subtle invulnerability blink after a stumble
  if (engine.invulnTimer > 0f && ((engine.worldTime * 18f).toInt() % 2 == 0)) return

  val px = worldToScreenX(engine.playerX)
  val py = worldToScreenY(engine.playerY)
  val form = engine.currentForm
  val time = engine.worldTime

  // Ambient character luminance aura (supercharged during Radiant Overdrive!)
  val auraColor = if (engine.isOverdriveActive) Color(0xFFFFE599) else form.glowColor
  val auraRadius = (if (engine.isOverdriveActive) 98f else 64f) * scale
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(auraColor.copy(alpha = if (engine.isOverdriveActive) 0.68f else 0.42f), Color.Transparent),
        center = Offset(px, py - form.height * 0.5f * scale),
        radius = auraRadius,
      ),
    radius = auraRadius,
    center = Offset(px, py - form.height * 0.5f * scale),
    blendMode = BlendMode.Screen,
  )
  if (engine.isOverdriveActive) {
    drawCircle(
      color = Color(0xFF56F0FF).copy(alpha = 0.75f),
      radius = (42f + sin(time * 18f) * 4f) * scale,
      center = Offset(px, py - form.height * 0.5f * scale),
      style = Stroke(width = 3.2f * scale),
      blendMode = BlendMode.Screen,
    )
  }

  withTransform({
    scale(
      scaleX = engine.squashX,
      scaleY = engine.squashY,
      pivot = Offset(px, py),
    )
  }) {
    when (form) {
      ShiftForm.STRIDER -> drawStriderLynx(px, py, scale, engine.runAnimPhase, engine.isGrounded, engine.velocityY)
      ShiftForm.ZEPHYR -> drawZephyrMoth(px, py, scale, time)
      ShiftForm.BASTION -> drawBastionOrb(px, py, scale, engine.bastionRollAngle, time)
    }
  }
}

private fun DrawScope.drawStriderLynx(
  px: Float,
  py: Float,
  scale: Float,
  phase: Float,
  grounded: Boolean,
  vy: Float,
) {
  val bodyBounce = if (grounded) sin(phase * 2f) * 3.5f * scale else 0f
  val tilt = if (grounded) sin(phase) * 4f else (vy * 0.025f).coerceIn(-16f, 18f)

  rotate(degrees = tilt, pivot = Offset(px, py - 24f * scale)) {
    val bodyY = py - 26f * scale + bodyBounce

    // Fluffy luminous spirit tail
    val tailWave = sin(phase * 1.8f) * 7f * scale
    val tailPath = Path().apply {
      moveTo(px - 18f * scale, bodyY + 2f * scale)
      quadraticTo(px - 38f * scale, bodyY - 8f * scale + tailWave, px - 52f * scale, bodyY + 4f * scale + tailWave)
      quadraticTo(px - 36f * scale, bodyY + 14f * scale, px - 16f * scale, bodyY + 9f * scale)
      close()
    }
    drawPath(tailPath, color = Color(0xFFEAF6FF))

    // Four articulated bounding legs
    val legSwing = if (grounded) sin(phase) * 16f * scale else 12f * scale
    val backLegSwing = if (grounded) sin(phase + PI.toFloat()) * 16f * scale else -14f * scale
    // Far legs (soft blue-ivory)
    drawLine(
      color = Color(0xFFBBD6F2),
      start = Offset(px - 14f * scale, bodyY + 6f * scale),
      end = Offset(px - 18f * scale + backLegSwing, py - 2f * scale),
      strokeWidth = 5.5f * scale,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFFBBD6F2),
      start = Offset(px + 12f * scale, bodyY + 6f * scale),
      end = Offset(px + 14f * scale + legSwing, py - 2f * scale),
      strokeWidth = 5.5f * scale,
      cap = StrokeCap.Round,
    )

    // Sleek arched torso
    val torso = Path().apply {
      moveTo(px - 22f * scale, bodyY + 6f * scale)
      quadraticTo(px, bodyY - 12f * scale, px + 22f * scale, bodyY - 2f * scale)
      quadraticTo(px + 16f * scale, bodyY + 12f * scale, px - 18f * scale, bodyY + 12f * scale)
      close()
    }
    drawPath(torso, color = Color(0xFFFFFDF8))

    // Near legs (pure luminous ivory)
    drawLine(
      color = Color.White,
      start = Offset(px - 12f * scale, bodyY + 7f * scale),
      end = Offset(px - 14f * scale - legSwing, py - 1f * scale),
      strokeWidth = 6f * scale,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White,
      start = Offset(px + 14f * scale, bodyY + 6f * scale),
      end = Offset(px + 16f * scale - backLegSwing, py - 1f * scale),
      strokeWidth = 6f * scale,
      cap = StrokeCap.Round,
    )

    // Expressive Lynx Head & Pointed Ears
    val headX = px + 21f * scale
    val headY = bodyY - 8f * scale
    drawOval(
      color = Color.White,
      topLeft = Offset(headX - 10f * scale, headY - 9f * scale),
      size = Size(23f * scale, 16f * scale),
    )
    // Pointed celestial ears
    val ear1 = Path().apply {
      moveTo(headX - 4f * scale, headY - 6f * scale)
      lineTo(headX - 9f * scale, headY - 20f * scale)
      lineTo(headX + 3f * scale, headY - 9f * scale)
      close()
    }
    val ear2 = Path().apply {
      moveTo(headX + 2f * scale, headY - 7f * scale)
      lineTo(headX + 4f * scale, headY - 21f * scale)
      lineTo(headX + 10f * scale, headY - 8f * scale)
      close()
    }
    drawPath(ear1, color = Color(0xFFE0ECFF))
    drawPath(ear2, color = Color.White)

    // Radiant golden spirit mark & bright eye
    drawCircle(color = ShiftForm.STRIDER.glowColor, radius = 2.8f * scale, center = Offset(headX + 7f * scale, headY - 1f * scale))
    drawCircle(color = ShiftForm.STRIDER.glowColor.copy(alpha = 0.85f), radius = 3.5f * scale, center = Offset(px + 2f * scale, bodyY + 1f * scale))
  }
}

private fun DrawScope.drawZephyrMoth(
  px: Float,
  py: Float,
  scale: Float,
  time: Float,
) {
  val cy = py - 26f * scale + sin(time * 8f) * 3f * scale
  val flap = sin(time * 22f)
  val wingSpanY = (24f + flap * 14f) * scale

  // Trailing luminous cyan wing-tail filaments
  for (i in -1..1 step 2) {
    val tailPath = Path().apply {
      moveTo(px - 6f * scale, cy + 4f * scale)
      quadraticTo(
        px - 22f * scale,
        cy + (20f + i * 6f) * scale,
        px - 34f * scale,
        cy + (34f + sin(time * 12f + i) * 5f) * scale,
      )
    }
    drawPath(
      path = tailPath,
      color = Color(0xFF7DF9FF).copy(alpha = 0.85f),
      style = Stroke(width = 3.5f * scale, cap = StrokeCap.Round),
      blendMode = BlendMode.Screen,
    )
  }

  // Upper & lower luminous translucent luna-moth wings
  val upperWing = Path().apply {
    moveTo(px + 4f * scale, cy)
    cubicTo(
      px - 10f * scale,
      cy - wingSpanY * 1.25f,
      px - 34f * scale,
      cy - wingSpanY * 0.7f,
      px - 18f * scale,
      cy + 8f * scale,
    )
    close()
  }
  val lowerWing = Path().apply {
    moveTo(px + 6f * scale, cy + 2f * scale)
    cubicTo(
      px - 6f * scale,
      cy + wingSpanY * 0.9f,
      px - 26f * scale,
      cy + wingSpanY * 0.7f,
      px - 12f * scale,
      cy + 14f * scale,
    )
    close()
  }

  drawPath(
    path = upperWing,
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFFE0FFFF), Color(0xFF47E6FF).copy(alpha = 0.85f)),
        center = Offset(px - 8f * scale, cy - 8f * scale),
        radius = 38f * scale,
      ),
  )
  drawPath(upperWing, color = Color.White, style = Stroke(width = 2.2f * scale))
  drawPath(lowerWing, color = Color(0xFF5CE6FF).copy(alpha = 0.78f))
  drawPath(lowerWing, color = Color(0xFFE0FFFF), style = Stroke(width = 1.6f * scale))

  // Glowing moth spirit core body + antennae
  drawOval(
    color = Color.White,
    topLeft = Offset(px - 6f * scale, cy - 8f * scale),
    size = Size(20f * scale, 14f * scale),
  )
  drawLine(
    color = Color(0xFFA8F7FF),
    start = Offset(px + 11f * scale, cy - 5f * scale),
    end = Offset(px + 22f * scale, cy - 15f * scale),
    strokeWidth = 2f * scale,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = Color(0xFFA8F7FF),
    start = Offset(px + 13f * scale, cy - 2f * scale),
    end = Offset(px + 25f * scale, cy - 7f * scale),
    strokeWidth = 2f * scale,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawBastionOrb(
  px: Float,
  py: Float,
  scale: Float,
  rollAngleRad: Float,
  time: Float,
) {
  val r = 18.5f * scale
  val cy = py - r - 1f * scale
  val angleDeg = (rollAngleRad * 180f / PI.toFloat())

  // Molten amber kinetic motion ring
  drawCircle(
    color = ShiftForm.BASTION.glowColor.copy(alpha = 0.45f),
    radius = r * 1.38f,
    center = Offset(px, cy),
    style = Stroke(width = 4f * scale),
    blendMode = BlendMode.Screen,
  )

  // Inner radiant molten core
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFFFFF8D6), Color(0xFFFF9248), Color(0xFF4A1822)),
        center = Offset(px, cy),
        radius = r,
      ),
    radius = r,
    center = Offset(px, cy),
  )

  // Rotating armored crystal pangolin plates
  rotate(degrees = angleDeg, pivot = Offset(px, cy)) {
    val segments = 6
    for (i in 0 until segments) {
      val a0 = (i * 60f) * PI.toFloat() / 180f
      val a1 = ((i * 60f) + 42f) * PI.toFloat() / 180f
      val plate = Path().apply {
        moveTo(px + cos(a0) * r * 0.48f, cy + sin(a0) * r * 0.48f)
        lineTo(px + cos(a0) * r * 1.04f, cy + sin(a0) * r * 1.04f)
        lineTo(px + cos(a1) * r * 1.08f, cy + sin(a1) * r * 1.08f)
        lineTo(px + cos(a1) * r * 0.48f, cy + sin(a1) * r * 0.48f)
        close()
      }
      drawPath(plate, color = Color(0xFF28162B))
      drawPath(plate, color = Color(0xFFFFD166), style = Stroke(width = 1.6f * scale))
    }
  }

  // Hot white spark core
  val corePulse = 0.85f + 0.15f * sin(time * 18f)
  drawCircle(color = Color.White, radius = 5.5f * scale * corePulse, center = Offset(px, cy))
}

private fun DrawScope.drawWorldLabels(
  engine: GameEngine,
  worldToScreenX: (Float) -> Float,
  worldToScreenY: (Float) -> Float,
  scale: Float,
) {
  val nativeCanvas = drawContext.canvas.nativeCanvas

  // Diegetic tutorial prompts
  if (engine.prompts.isNotEmpty()) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      textSize = (14f * scale).coerceIn(22f, 40f)
      isFakeBoldText = true
    }
    for (prompt in engine.prompts) {
      val px = worldToScreenX(prompt.x)
      if (px < -180f || px > size.width + 180f) continue
      val py = worldToScreenY(prompt.y)
      val badgeColor = prompt.formHint?.primaryColor ?: Color(0xFF56F0FF)
      val boxW = 148f * scale.coerceAtLeast(0.85f)
      val boxH = 38f * scale.coerceAtLeast(0.85f)

      drawRoundRect(
        color = Color(0xCC0A1128),
        topLeft = Offset(px - boxW * 0.5f, py - boxH * 0.5f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(10f * scale),
      )
      drawRoundRect(
        color = badgeColor.copy(alpha = 0.9f),
        topLeft = Offset(px - boxW * 0.5f, py - boxH * 0.5f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(10f * scale),
        style = Stroke(width = 2f * scale),
      )
      paint.color = android.graphics.Color.WHITE
      nativeCanvas.drawText(prompt.title, px, py + paint.textSize * 0.34f, paint)
    }
  }

  // Floating kinetic score/clutch callouts
  if (engine.callouts.isNotEmpty()) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      isFakeBoldText = true
    }
    for (c in engine.callouts) {
      val t = (c.age / c.duration).coerceIn(0f, 1f)
      val alpha = ((1f - t) * 255f).toInt().coerceIn(0, 255)
      val cx = worldToScreenX(c.x)
      val cy = worldToScreenY(c.y) - t * 48f * scale
      paint.textSize = (18f * scale).coerceIn(26f, 48f)
      paint.setShadowLayer(12f, 0f, 0f, android.graphics.Color.argb(alpha, 10, 20, 45))
      paint.color =
        android.graphics.Color.argb(
          alpha,
          (c.color.red * 255).toInt(),
          (c.color.green * 255).toInt(),
          (c.color.blue * 255).toInt(),
        )
      nativeCanvas.drawText(c.text, cx, cy, paint)
    }
  }
}
