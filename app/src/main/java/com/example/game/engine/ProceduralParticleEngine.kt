package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.ShiftForm
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind {
  ORB_GLOW,
  SPARK_STREAK,
  STAR_FLARE,
  SPEED_LINE,
  JET_THRUST,
  CRYSTAL_SHARD,
}

data class LuminousParticle(
  val kind: ParticleKind,
  var x: Float,
  var y: Float,
  var prevX: Float,
  var prevY: Float,
  var vx: Float,
  var vy: Float,
  var radius: Float,
  val color: Color,
  val coreColor: Color = Color.White,
  var age: Float = 0f,
  val lifetime: Float = 0.55f,
  val gravity: Float = 0f,
  val drag: Float = 0.985f,
  var rotation: Float = 0f,
  val vRot: Float = 0f,
  val streakScale: Float = 1.0f,
  val flickerPhase: Float = 0f,
)

data class TrailPoint(
  val x: Float,
  val y: Float,
  val primaryColor: Color,
  val secondaryColor: Color,
  val width: Float,
  var age: Float = 0f,
  val lifetime: Float = 0.34f,
  val intensity: Float = 1f,
)

/**
 * Procedural luminous particle & slipstream trail engine.
 * Generates velocity-stretched sparks, twinkling star flares, slipstream speed lines,
 * astral jetpack thruster plumes, and glowing ribbon trails on every shapeshift.
 */
class ProceduralParticleEngine(seed: Long = 1337L) {
  private val rng = Random(seed)

  val particles = mutableListOf<LuminousParticle>()
  val trailPoints = mutableListOf<TrailPoint>()

  var shiftSurgeTimer: Float = 0f
    private set
  var shiftSurgePrimary: Color = ShiftForm.STRIDER.primaryColor
    private set
  var shiftSurgeSecondary: Color = ShiftForm.STRIDER.glowColor
    private set

  private var trailEmitAccumulator: Float = 0f
  private var surgeSparkAccumulator: Float = 0f
  private var jetThrustAccumulator: Float = 0f
  private var speedLineAccumulator: Float = 0f

  val isShiftSurgeActive: Boolean
    get() = shiftSurgeTimer > 0f

  fun reset() {
    particles.clear()
    trailPoints.clear()
    shiftSurgeTimer = 0f
    trailEmitAccumulator = 0f
    surgeSparkAccumulator = 0f
    jetThrustAccumulator = 0f
    speedLineAccumulator = 0f
  }

  /**
   * Fires a multi-layered procedural luminous spark & slipstream trail burst
   * tailored to the exact shapeshift transition to amplify speed and impact.
   */
  fun onShapeshift(
    x: Float,
    y: Float,
    prevForm: ShiftForm,
    targetForm: ShiftForm,
    velocityX: Float,
    velocityY: Float,
    aspectAuraTint: Color,
  ) {
    val centerY = y - targetForm.height * 0.5f
    shiftSurgeTimer = SHIFT_SURGE_DURATION
    shiftSurgePrimary = targetForm.primaryColor
    shiftSurgeSecondary = targetForm.glowColor

    // Anchor a bright peak trail point right at the morph impact site
    pushTrailPoint(
      x = x,
      y = centerY,
      primary = Color.White,
      secondary = targetForm.glowColor,
      width = 24f,
      lifetime = 0.44f,
      intensity = 1.45f,
    )

    // 1. Directional high-velocity luminous spark needles blending prevForm -> targetForm
    val sparkCount = 24
    for (i in 0 until sparkCount) {
      val spreadAngle = (i.toFloat() / sparkCount) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.25f
      val speed = 180f + rng.nextFloat() * 340f
      // Bias sparks slightly rearward to convey forward velocity & sonic-boom shear
      val vx = cos(spreadAngle) * speed - velocityX * (0.28f + rng.nextFloat() * 0.24f)
      val vy = sin(spreadAngle) * speed + velocityY * 0.12f
      val sparkColor =
        when (i % 4) {
          0 -> targetForm.primaryColor
          1 -> targetForm.glowColor
          2 -> prevForm.glowColor
          else -> aspectAuraTint
        }
      addParticle(
        LuminousParticle(
          kind = ParticleKind.SPARK_STREAK,
          x = x + (rng.nextFloat() - 0.5f) * 18f,
          y = centerY + (rng.nextFloat() - 0.5f) * 18f,
          prevX = x,
          prevY = centerY,
          vx = vx,
          vy = vy,
          radius = 2.6f + rng.nextFloat() * 2.8f,
          color = sparkColor,
          coreColor = Color.White,
          lifetime = 0.34f + rng.nextFloat() * 0.28f,
          gravity = 140f,
          drag = 0.94f,
          streakScale = 1.35f + rng.nextFloat() * 0.6f,
        )
      )
    }

    // 2. Form-signature geometric flare burst
    when (targetForm) {
      ShiftForm.ZEPHYR -> {
        // Twin luminous crescent wing-vortex star flares
        for (i in 0 until 12) {
          val side = if (i % 2 == 0) -1f else 1f
          val t = (i / 2) / 5f
          val angle = side * (0.45f + t * 1.15f)
          val speed = 150f + t * 190f
          addParticle(
            LuminousParticle(
              kind = ParticleKind.STAR_FLARE,
              x = x - 8f,
              y = centerY + side * 8f,
              prevX = x - 8f,
              prevY = centerY,
              vx = -cos(angle) * speed - velocityX * 0.35f,
              vy = sin(angle) * speed - 45f,
              radius = 5.5f + rng.nextFloat() * 4.5f,
              color = targetForm.primaryColor,
              coreColor = Color.White,
              lifetime = 0.45f + rng.nextFloat() * 0.28f,
              gravity = -35f,
              drag = 0.95f,
              flickerPhase = rng.nextFloat() * 6.28f,
            )
          )
        }
      }
      ShiftForm.BASTION -> {
        // Heavy kinetic molten ember cone + ground-impact radial sparks
        for (i in 0 until 12) {
          val a = (i.toFloat() / 12f) * (2f * PI.toFloat())
          val mag = 240f + rng.nextFloat() * 200f
          addParticle(
            LuminousParticle(
              kind = ParticleKind.STAR_FLARE,
              x = x,
              y = centerY,
              prevX = x,
              prevY = centerY,
              vx = cos(a) * mag - velocityX * 0.18f,
              vy = sin(a) * mag + 80f,
              radius = 5.0f + rng.nextFloat() * 4.0f,
              color = if (i % 2 == 0) targetForm.primaryColor else Color(0xFFFFD166),
              coreColor = Color(0xFFFFF8DC),
              lifetime = 0.36f + rng.nextFloat() * 0.25f,
              gravity = 460f,
              drag = 0.93f,
              flickerPhase = rng.nextFloat() * 6.28f,
            )
          )
        }
      }
      ShiftForm.STRIDER -> {
        // Sleek golden-white chevron windbreak sparks
        for (i in 0 until 10) {
          val spreadY = (i - 4.5f) * 28f
          addParticle(
            LuminousParticle(
              kind = ParticleKind.STAR_FLARE,
              x = x + 6f,
              y = centerY + (rng.nextFloat() - 0.5f) * 14f,
              prevX = x + 6f,
              prevY = centerY,
              vx = -velocityX * (0.55f + rng.nextFloat() * 0.35f),
              vy = spreadY,
              radius = 4.8f + rng.nextFloat() * 3.8f,
              color = targetForm.primaryColor,
              coreColor = Color.White,
              lifetime = 0.38f + rng.nextFloat() * 0.22f,
              gravity = 20f,
              drag = 0.96f,
              flickerPhase = rng.nextFloat() * 6.28f,
            )
          )
        }
      }
    }

    // 3. Slipstream speed lines shooting backward to sell raw shift velocity & impact
    for (i in 0 until 9) {
      val offsetY = (rng.nextFloat() - 0.5f) * 140f
      val offsetX = -30f + rng.nextFloat() * 90f
      addParticle(
        LuminousParticle(
          kind = ParticleKind.SPEED_LINE,
          x = x + offsetX,
          y = centerY + offsetY,
          prevX = x + offsetX + 20f,
          prevY = centerY + offsetY,
          vx = -(velocityX * 1.15f + 260f + rng.nextFloat() * 240f),
          vy = (rng.nextFloat() - 0.5f) * 16f,
          radius = 1.8f + rng.nextFloat() * 2.2f,
          color = if (i % 2 == 0) targetForm.primaryColor else Color.White,
          coreColor = Color.White,
          lifetime = 0.22f + rng.nextFloat() * 0.16f,
          gravity = 0f,
          drag = 0.99f,
          streakScale = 2.4f + rng.nextFloat() * 1.3f,
        )
      )
    }
  }

  /**
   * Emits continuous Jetpack Joyride-style luminous astral thruster sparks while holding to ascend.
   */
  fun emitJetThrust(
    dt: Float,
    x: Float,
    y: Float,
    form: ShiftForm,
    velocityX: Float,
    isOverdrive: Boolean,
  ) {
    jetThrustAccumulator += dt
    val interval = if (isOverdrive) 0.012f else 0.017f
    while (jetThrustAccumulator >= interval) {
      jetThrustAccumulator -= interval
      val nozzleX = x - 10f + (rng.nextFloat() - 0.5f) * 10f
      val nozzleY = y - 10f + (rng.nextFloat() - 0.5f) * 6f
      val primary =
        when {
          isOverdrive -> Color(0xFFFFE599)
          form == ShiftForm.ZEPHYR -> Color(0xFF7DF9FF)
          else -> Color(0xFFFFC857)
        }
      val secondary =
        when {
          isOverdrive -> Color(0xFF56F0FF)
          form == ShiftForm.ZEPHYR -> Color(0xFF47E6FF)
          else -> Color(0xFFFF7A45)
        }
      val isHotCore = rng.nextFloat() < 0.45f
      addParticle(
        LuminousParticle(
          kind = ParticleKind.JET_THRUST,
          x = nozzleX,
          y = nozzleY,
          prevX = nozzleX,
          prevY = nozzleY,
          vx = -velocityX * (0.42f + rng.nextFloat() * 0.25f) + (rng.nextFloat() - 0.5f) * 55f,
          vy = 260f + rng.nextFloat() * 240f,
          radius = if (isHotCore) 3.6f + rng.nextFloat() * 2.4f else 2.4f + rng.nextFloat() * 2.4f,
          color = if (isHotCore) primary else secondary,
          coreColor = Color.White,
          lifetime = 0.18f + rng.nextFloat() * 0.18f,
          gravity = 240f,
          drag = 0.94f,
          streakScale = 1.25f,
        )
      )
    }
  }

  /**
   * Emits continuous slipstream ribbon points, post-shift trailing sparks, and high-speed wind streaks.
   */
  fun emitAmbientMotion(
    dt: Float,
    x: Float,
    y: Float,
    form: ShiftForm,
    velocityX: Float,
    velocityY: Float,
    flowMultiplier: Int,
    isOverdrive: Boolean,
    isThrusting: Boolean,
    aspectAuraTint: Color,
  ) {
    val centerY = y - form.height * 0.5f

    // 1. Luminous slipstream ribbon trail behind player
    trailEmitAccumulator += dt
    val trailInterval = if (shiftSurgeTimer > 0f || isOverdrive) 0.014f else 0.022f
    if (trailEmitAccumulator >= trailInterval) {
      trailEmitAccumulator = 0f
      val surgeFrac = (shiftSurgeTimer / SHIFT_SURGE_DURATION).coerceIn(0f, 1f)
      val basePrimary =
        when {
          isOverdrive -> Color(0xFFFFE599)
          surgeFrac > 0.05f -> shiftSurgePrimary
          else -> form.primaryColor
        }
      val baseSecondary =
        when {
          isOverdrive -> Color(0xFF56F0FF)
          surgeFrac > 0.05f -> shiftSurgeSecondary
          else -> form.glowColor
        }
      val width =
        (9f + flowMultiplier * 1.4f + surgeFrac * 12f + if (isOverdrive) 6f else 0f + if (isThrusting) 3f else 0f)
      pushTrailPoint(
        x = x - 8f,
        y = centerY,
        primary = basePrimary,
        secondary = baseSecondary,
        width = width,
        lifetime = if (surgeFrac > 0f || isOverdrive) 0.36f else 0.25f,
        intensity = 0.65f + surgeFrac * 0.65f + (flowMultiplier - 1) * 0.08f + if (isOverdrive) 0.35f else 0f,
      )
    }

    // 2. Post-shift luminous spark shed along the slipstream
    if (shiftSurgeTimer > 0f) {
      surgeSparkAccumulator += dt
      while (surgeSparkAccumulator >= 0.022f) {
        surgeSparkAccumulator -= 0.022f
        val sparkY = centerY + (rng.nextFloat() - 0.5f) * form.height * 0.85f
        addParticle(
          LuminousParticle(
            kind = if (rng.nextFloat() < 0.72f) ParticleKind.SPARK_STREAK else ParticleKind.STAR_FLARE,
            x = x - 12f + rng.nextFloat() * 12f,
            y = sparkY,
            prevX = x - 6f,
            prevY = sparkY,
            vx = -velocityX * (0.38f + rng.nextFloat() * 0.35f),
            vy = (rng.nextFloat() - 0.5f) * 90f - velocityY * 0.1f,
            radius = 2.4f + rng.nextFloat() * 2.4f,
            color = if (rng.nextFloat() < 0.55f) shiftSurgePrimary else shiftSurgeSecondary,
            coreColor = Color.White,
            lifetime = 0.26f + rng.nextFloat() * 0.22f,
            gravity = 45f,
            drag = 0.95f,
            streakScale = 1.25f,
            flickerPhase = rng.nextFloat() * 6.28f,
          )
        )
      }
    }

    // 3. Ambient speed-scaled embers & high-speed wind lines
    if (rng.nextFloat() < dt * (18f + flowMultiplier * 6f)) {
      val color = when {
        isOverdrive -> Color(0xFFFFE599)
        form == ShiftForm.STRIDER -> aspectAuraTint
        form == ShiftForm.ZEPHYR -> ShiftForm.ZEPHYR.glowColor
        else -> ShiftForm.BASTION.primaryColor
      }
      val px = x - 18f + rng.nextFloat() * 14f
      val py = y - 10f - rng.nextFloat() * (form.height * 0.75f)
      addParticle(
        LuminousParticle(
          kind = ParticleKind.ORB_GLOW,
          x = px,
          y = py,
          prevX = px,
          prevY = py,
          vx = -velocityX * 0.25f - rng.nextFloat() * 40f,
          vy = (rng.nextFloat() - 0.5f) * 55f,
          radius = 2.2f + rng.nextFloat() * 2.6f,
          color = color,
          lifetime = 0.36f + rng.nextFloat() * 0.24f,
        )
      )
    }

    if (flowMultiplier >= 2 || isOverdrive || shiftSurgeTimer > 0f) {
      speedLineAccumulator += dt
      val rate = if (isOverdrive || shiftSurgeTimer > 0f) 0.055f else 0.11f
      if (speedLineAccumulator >= rate) {
        speedLineAccumulator = 0f
        val sy = centerY + (rng.nextFloat() - 0.5f) * 260f
        val sx = x + 180f + rng.nextFloat() * 220f
        addParticle(
          LuminousParticle(
            kind = ParticleKind.SPEED_LINE,
            x = sx,
            y = sy,
            prevX = sx + 25f,
            prevY = sy,
            vx = -(velocityX * 1.25f + 220f),
            vy = 0f,
            radius = 1.5f + rng.nextFloat() * 1.4f,
            color = if (isOverdrive) Color(0xFFFFE599) else form.glowColor,
            coreColor = Color.White,
            lifetime = 0.24f + rng.nextFloat() * 0.14f,
            drag = 0.995f,
            streakScale = 2.2f,
          )
        )
      }
    }
  }

  fun emitBurst(
    x: Float,
    y: Float,
    color: Color,
    count: Int,
    speed: Float,
    sparkRatio: Float = 0.45f,
  ) {
    for (i in 0 until count) {
      val angle = rng.nextFloat() * (2f * PI.toFloat())
      val mag = speed * (0.4f + rng.nextFloat() * 0.78f)
      val isSpark = rng.nextFloat() < sparkRatio
      addParticle(
        LuminousParticle(
          kind = if (isSpark) ParticleKind.SPARK_STREAK else ParticleKind.ORB_GLOW,
          x = x,
          y = y,
          prevX = x,
          prevY = y,
          vx = cos(angle) * mag,
          vy = sin(angle) * mag,
          radius = 2.4f + rng.nextFloat() * 3.2f,
          color = color,
          coreColor = Color.White,
          lifetime = 0.32f + rng.nextFloat() * 0.34f,
          gravity = 165f,
          drag = 0.95f,
          streakScale = 1.15f,
        )
      )
    }
  }

  fun emitCrystalShatter(x: Float, y: Float, velocityX: Float) {
    val palette = listOf(Color(0xFFFFF4C1), Color(0xFFFFB74D), Color(0xFFFF6E40), Color(0xFF7DF9FF))
    for (i in 0 until 26) {
      val angle = -PI.toFloat() * 0.55f + rng.nextFloat() * PI.toFloat() * 1.1f
      val mag = 190f + rng.nextFloat() * 340f
      val px = x + (rng.nextFloat() - 0.5f) * 28f
      val py = y + (rng.nextFloat() - 0.5f) * 65f
      addParticle(
        LuminousParticle(
          kind = if (i < 18) ParticleKind.CRYSTAL_SHARD else ParticleKind.SPARK_STREAK,
          x = px,
          y = py,
          prevX = px,
          prevY = py,
          vx = abs(cos(angle)) * mag + velocityX * 0.35f,
          vy = sin(angle) * mag - 80f,
          radius = if (i < 18) 5f + rng.nextFloat() * 6f else 3f + rng.nextFloat() * 2.5f,
          color = palette[i % palette.size],
          coreColor = Color.White,
          lifetime = 0.52f + rng.nextFloat() * 0.45f,
          gravity = 780f,
          drag = 0.985f,
          rotation = rng.nextFloat() * 360f,
          vRot = (rng.nextFloat() - 0.5f) * 520f,
          streakScale = 1.4f,
        )
      )
    }
  }

  fun update(dt: Float) {
    if (shiftSurgeTimer > 0f) {
      shiftSurgeTimer = max(0f, shiftSurgeTimer - dt)
    }

    val dragStep = dt * 60f
    val pIter = particles.iterator()
    while (pIter.hasNext()) {
      val p = pIter.next()
      p.age += dt
      if (p.age >= p.lifetime) {
        pIter.remove()
      } else {
        p.prevX = p.x
        p.prevY = p.y
        if (p.drag < 0.999f) {
          val damping = 1f - (1f - p.drag) * min(2.5f, dragStep)
          p.vx *= damping
          p.vy *= damping
        }
        p.vy += p.gravity * dt
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.rotation += p.vRot * dt
      }
    }

    val tIter = trailPoints.iterator()
    while (tIter.hasNext()) {
      val tp = tIter.next()
      tp.age += dt
      if (tp.age >= tp.lifetime) {
        tIter.remove()
      }
    }
  }

  private fun addParticle(p: LuminousParticle) {
    if (particles.size >= MAX_PARTICLES) {
      particles.removeAt(0)
    }
    particles += p
  }

  private fun pushTrailPoint(
    x: Float,
    y: Float,
    primary: Color,
    secondary: Color,
    width: Float,
    lifetime: Float,
    intensity: Float,
  ) {
    if (trailPoints.size >= MAX_TRAIL_POINTS) {
      trailPoints.removeAt(0)
    }
    trailPoints += TrailPoint(x, y, primary, secondary, width, age = 0f, lifetime = lifetime, intensity = intensity)
  }

  companion object {
    const val SHIFT_SURGE_DURATION = 0.65f
    const val MAX_PARTICLES = 260
    const val MAX_TRAIL_POINTS = 34
  }
}
