package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ShiftForm
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% Procedural Multi-Act Studio Welcome Flash + Animated Storytelling Prologue:
 * Act 0: STARFORGE INTERACTIVE STUDIOS presents — Created by RAJAT BISWAS
 * Act 1: The Eclipse of the Meridian (Umbra Tide consumes the twilight shrines)
 * Act 2: Awaken the Shift (Lumen rockets across the sky, morphing through Strider -> Zephyr -> Bastion)
 * Act 3: Warp Ignition into Vesper Drift live Title Screen
 */
@Composable
fun StarforgeIntroSplash(
  includeStoryPrologue: Boolean = true,
  onFinished: () -> Unit,
) {
  // Normalized timeline:
  // First-time open (includeStoryPrologue = true): [0..1) Studio, [1..2) Eclipse Story, [2..3) Shift Story, [3..4] Ignition
  // Returning open (includeStoryPrologue = false): [0..1] Starforge Interactive Studios welcome flash only
  val timeline = remember { Animatable(0f) }
  val exitAlpha = remember { Animatable(1f) }
  var isFinishing by remember { mutableIntStateOf(0) }
  val scope = rememberCoroutineScope()

  fun finishNow() {
    if (isFinishing != 0) return
    isFinishing = 1
    scope.launch {
      exitAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
      onFinished()
    }
  }

  LaunchedEffect(includeStoryPrologue) {
    timeline.animateTo(1f, tween(2200, easing = LinearEasing))
    if (includeStoryPrologue) {
      timeline.animateTo(2f, tween(2900, easing = LinearEasing))
      timeline.animateTo(3f, tween(3100, easing = LinearEasing))
      timeline.animateTo(4f, tween(1100, easing = FastOutSlowInEasing))
    }
    finishNow()
  }

  val pos = timeline.value
  val maxAct = if (includeStoryPrologue) 3 else 0
  val act = pos.toInt().coerceIn(0, maxAct)
  val localT = (pos - act).coerceIn(0f, 1f)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MidnightAbyss)
        .graphicsLayer { alpha = exitAlpha.value }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {
            if (includeStoryPrologue && act < 3) {
              scope.launch {
                timeline.snapTo((act + 1).toFloat())
                when (act + 1) {
                  1 -> {
                    timeline.animateTo(2f, tween(2900, easing = LinearEasing))
                    timeline.animateTo(3f, tween(3100, easing = LinearEasing))
                    timeline.animateTo(4f, tween(1100, easing = FastOutSlowInEasing))
                    finishNow()
                  }
                  2 -> {
                    timeline.animateTo(3f, tween(3100, easing = LinearEasing))
                    timeline.animateTo(4f, tween(1100, easing = FastOutSlowInEasing))
                    finishNow()
                  }
                  else -> {
                    timeline.animateTo(4f, tween(900, easing = FastOutSlowInEasing))
                    finishNow()
                  }
                }
              }
            } else {
              finishNow()
            }
          },
        )
        .testTag("starforge_splash"),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      when (act) {
        0 -> drawStudioForgeAct(localT)
        1 -> drawEclipseStoryAct(localT)
        2 -> drawShapeshiftStoryAct(localT)
        else -> drawWarpIgnitionAct(localT)
      }
    }

    // Cinematic Story Letterbox & Narrative Captions
    Column(
      modifier =
        Modifier.fillMaxSize()
          .safeDrawingPadding()
          .padding(horizontal = 28.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Bar: Chapter Indicator + Crisp SKIP Button
      Row(
        modifier = Modifier.fillMaxSize().weight(0.2f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(top = 8.dp),
        ) {
          if (includeStoryPrologue) {
            for (i in 0..3) {
              Box(
                modifier =
                  Modifier.height(6.dp)
                    .width(if (i == act) 22.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                      when {
                        i == act -> SolarGold
                        i < act -> LuminousCyan
                        else -> Color(0x44FFFFFF)
                      }
                    )
              )
            }
          }
        }

        Row(
          modifier =
            Modifier.height(44.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(Color(0x990A1026))
              .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(22.dp))
              .clickable { finishNow() }
              .padding(horizontal = 14.dp)
              .testTag("skip_intro_button"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "SKIP",
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = Color.White,
          )
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Skip Intro",
            tint = SolarGold,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Bottom Caption Deck per Story Act
      Box(
        modifier = Modifier.weight(0.8f),
        contentAlignment = Alignment.BottomCenter,
      ) {
        when (act) {
          0 -> {
            val titleAlpha = ((localT - 0.14f) / 0.25f).coerceIn(0f, 1f)
            val creatorAlpha = ((localT - 0.42f) / 0.25f).coerceIn(0f, 1f)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(bottom = 8.dp),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha },
              ) {
                Text(
                  text = "STARFORGE",
                  style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp, letterSpacing = 8.sp),
                  color = Color.White,
                )
                Text(
                  text = "INTERACTIVE STUDIOS",
                  style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 5.sp),
                  color = LuminousCyan,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "PRESENTS",
                  style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 4.sp),
                  color = SolarGold,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "CREATED BY RAJAT BISWAS",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp, fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.95f * creatorAlpha),
              )
            }
          }

          1 -> {
            val fadeIn = (localT * 3.5f).coerceIn(0f, 1f)
            val fadeOut = ((1f - localT) * 4.5f).coerceIn(0f, 1f)
            StoryCaptionCard(
              chapter = "PROLOGUE I  •  THE ECLIPSE",
              headline = "THE UMBRA TIDE SHATTERED THE MERIDIAN",
              body = "As darkness swallowed the ancient shrines, a lone celestial spirit refused to fade.",
              accent = Color(0xFFFF6B8B),
              alpha = minOf(fadeIn, fadeOut),
            )
          }

          2 -> {
            val fadeIn = (localT * 3.5f).coerceIn(0f, 1f)
            val fadeOut = ((1f - localT) * 4.5f).coerceIn(0f, 1f)
            val activePhaseLabel =
              when {
                localT < 0.34f -> "STRIDER  •  TAP TO LEAP BARRIERS"
                localT < 0.68f -> "ZEPHYR  •  GLIDE ACROSS WIDE POOLS"
                else -> "BASTION  •  ROLL & SHATTER MONOLITHS"
              }
            val accent =
              when {
                localT < 0.34f -> ShiftForm.STRIDER.primaryColor
                localT < 0.68f -> ShiftForm.ZEPHYR.primaryColor
                else -> ShiftForm.BASTION.primaryColor
              }
            StoryCaptionCard(
              chapter = "PROLOGUE II  •  $activePhaseLabel",
              headline = "THREE FORMS. ONE UNSTOPPABLE MOMENTUM.",
              body = "Tap to leap obstacles. Shift into Zephyr or Bastion right when the path demands it.",
              accent = accent,
              alpha = minOf(fadeIn, fadeOut),
            )
          }

          else -> {
            val flashAlpha = (1f - localT * 0.4f).coerceIn(0f, 1f)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(bottom = 24.dp).graphicsLayer { alpha = flashAlpha },
            ) {
              Text(
                text = "VESPER DRIFT",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp, letterSpacing = 7.sp),
                color = Color.White,
              )
              Text(
                text = "OUTRUN THE DARKNESS",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 4.sp),
                color = SolarGold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StoryCaptionCard(
  chapter: String,
  headline: String,
  body: String,
  accent: Color,
  alpha: Float,
) {
  Column(
    modifier =
      Modifier.graphicsLayer { this.alpha = alpha }
        .clip(RoundedCornerShape(16.dp))
        .background(Color(0xB8070C1E))
        .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
        .padding(horizontal = 22.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = chapter,
      style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp, fontWeight = FontWeight.Bold),
      color = accent,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = headline,
      style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
      color = Color.White,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MistLavender,
      textAlign = TextAlign.Center,
    )
  }
}

// --- ACT 0: STARFORGE INTERACTIVE STUDIOS FORGE EMBLEM ---
private fun DrawScope.drawStudioForgeAct(t: Float) {
  val cx = size.width * 0.5f
  val cy = size.height * 0.34f
  val baseR = minOf(size.width, size.height) * 0.16f
  val emblemScale = (0.72f + 0.28f * (t * 2.4f).coerceIn(0f, 1f))
  val flashIntensity = if (t < 0.22f) (t / 0.22f) else ((0.55f - t) / 0.33f).coerceIn(0f, 1f)

  drawRect(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFF1A2552), Color(0xFF0A0F24), MidnightAbyss),
        center = Offset(cx, cy),
        radius = maxOf(size.width, size.height) * 0.72f,
      )
  )

  for (i in 0 until 36) {
    val angle = (i * 10f) * PI.toFloat() / 180f + t * 0.8f
    val dist = baseR * (2.7f - t * 1.55f) + (i % 4) * 18f
    val sx = cx + cos(angle) * dist
    val sy = cy + sin(angle) * dist
    val sparkAlpha = ((1f - t * 0.6f) * 0.88f).coerceIn(0f, 1f)
    drawCircle(
      color = if (i % 2 == 0) SolarGold.copy(alpha = sparkAlpha) else LuminousCyan.copy(alpha = sparkAlpha),
      radius = if (i % 3 == 0) 3.6f else 2.1f,
      center = Offset(sx, sy),
      blendMode = BlendMode.Screen,
    )
  }

  val waveRadius = baseR * (0.4f + t * 3.3f)
  val waveAlpha = (1f - t).coerceIn(0f, 1f) * 0.78f
  drawCircle(
    color = LuminousCyan.copy(alpha = waveAlpha),
    radius = waveRadius,
    center = Offset(cx, cy),
    style = Stroke(width = 5f * (1f - t * 0.7f)),
    blendMode = BlendMode.Screen,
  )

  val r = baseR * emblemScale
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(SolarGold.copy(alpha = 0.58f * (0.5f + flashIntensity * 0.5f)), Color.Transparent),
        center = Offset(cx, cy),
        radius = r * 2.25f,
      ),
    radius = r * 2.25f,
    center = Offset(cx, cy),
    blendMode = BlendMode.Screen,
  )
  drawCircle(
    color = LuminousCyan.copy(alpha = 0.88f),
    radius = r * 0.92f,
    center = Offset(cx, cy),
    style = Stroke(width = 3.5f),
  )

  val star = Path().apply {
    moveTo(cx, cy - r * 1.15f)
    lineTo(cx + r * 0.28f, cy - r * 0.28f)
    lineTo(cx + r * 1.15f, cy)
    lineTo(cx + r * 0.28f, cy + r * 0.28f)
    lineTo(cx, cy + r * 1.15f)
    lineTo(cx - r * 0.28f, cy + r * 0.28f)
    lineTo(cx - r * 1.15f, cy)
    lineTo(cx - r * 0.28f, cy - r * 0.28f)
    close()
  }
  drawPath(star, brush = Brush.linearGradient(colors = listOf(Color.White, SolarGold, LuminousCyan)))

  val sweepX = size.width * (-0.3f + t * 1.6f)
  drawLine(
    color = Color.White.copy(alpha = flashIntensity * 0.35f),
    start = Offset(sweepX - 180f, 0f),
    end = Offset(sweepX + 180f, size.height),
    strokeWidth = 90f,
    cap = StrokeCap.Round,
    blendMode = BlendMode.Screen,
  )
}

// --- ACT 1: THE ECLIPSE OF THE MERIDIAN ---
private fun DrawScope.drawEclipseStoryAct(t: Float) {
  val w = size.width
  val h = size.height
  val moonX = w * 0.68f
  val moonY = h * 0.30f
  val moonR = minOf(w, h) * 0.14f

  // Deepening twilight-to-eclipse sky
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF0A081E), Color(0xFF2B133D), Color(0xFF6B224B)),
      )
  )

  // Twinkling stars
  for (i in 0 until 45) {
    val sx = ((i * 173.7f) % 1f) * w
    val sy = ((i * 97.3f) % 0.55f) * h
    val a = (0.35f + 0.55f * sin(t * 9f + i)).coerceIn(0.1f, 0.9f)
    drawCircle(Color.White.copy(alpha = a), radius = if (i % 4 == 0) 2.5f else 1.5f, center = Offset(sx, sy))
  }

  // Radiant Meridian Moon being eclipsed by a dark shadow disc!
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(SolarGold.copy(alpha = 0.55f), Color(0xFFFF5C6C).copy(alpha = 0.2f), Color.Transparent),
        center = Offset(moonX, moonY),
        radius = moonR * 2.6f,
      ),
    radius = moonR * 2.6f,
    center = Offset(moonX, moonY),
    blendMode = BlendMode.Screen,
  )
  drawCircle(color = Color(0xFFFFF4C8), radius = moonR, center = Offset(moonX, moonY))
  // Advancing eclipse shadow
  val shadowOffset = moonR * (1.8f - t * 1.45f)
  drawCircle(color = Color(0xFF120822), radius = moonR * 0.96f, center = Offset(moonX - shadowOffset, moonY))

  // Distant mountain & shrine silhouette ridge
  val groundY = h * 0.66f
  val mountain = Path().apply {
    moveTo(0f, h)
    lineTo(0f, groundY)
    lineTo(w * 0.18f, groundY - h * 0.12f)
    lineTo(w * 0.36f, groundY - h * 0.03f)
    lineTo(w * 0.56f, groundY - h * 0.16f)
    lineTo(w * 0.78f, groundY - h * 0.05f)
    lineTo(w, groundY - h * 0.11f)
    lineTo(w, h)
    close()
  }
  drawPath(mountain, color = Color(0xFF150B29))

  // Surging Umbra Tide crashing in from the left!
  val tideFrontX = w * (0.08f + t * 0.44f)
  val tidePath = Path().apply {
    moveTo(0f, 0f)
    lineTo(tideFrontX, 0f)
    for (s in 0..10) {
      val py = h * (s / 10f)
      val wave = sin(s * 1.3f + t * 14f) * 26f
      lineTo(tideFrontX + wave, py)
    }
    lineTo(0f, h)
    close()
  }
  drawPath(
    path = tidePath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color(0xF0080312), Color(0xCC240B3B), Color(0x88FF3366)),
        startX = 0f,
        endX = tideFrontX + 32f,
      ),
  )

  // Glowing lone golden spark standing defiantly on the right horizon
  val sparkX = w * 0.72f
  val sparkY = groundY - 12f
  val pulse = 0.85f + 0.3f * sin(t * 16f)
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.White, SolarGold.copy(alpha = 0.85f), LuminousCyan.copy(alpha = 0.35f), Color.Transparent),
        center = Offset(sparkX, sparkY),
        radius = 65f * pulse,
      ),
    radius = 65f * pulse,
    center = Offset(sparkX, sparkY),
    blendMode = BlendMode.Screen,
  )
  drawCircle(color = Color.White, radius = 9f * pulse, center = Offset(sparkX, sparkY))

  // Drifting crimson embers
  for (i in 0 until 24) {
    val ex = ((tideFrontX * 0.5f + i * 37f + t * 240f) % w)
    val ey = groundY - ((i * 53f + t * 180f) % (h * 0.55f))
    drawCircle(
      color = if (i % 3 == 0) SolarGold.copy(alpha = 0.75f) else Color(0xFFFF5C6C).copy(alpha = 0.7f),
      radius = 2.6f,
      center = Offset(ex, ey),
      blendMode = BlendMode.Screen,
    )
  }
}

// --- ACT 2: THREE FORMS, LUMINOUS SPARKS & JETPACK ASCENT ---
private fun DrawScope.drawShapeshiftStoryAct(t: Float) {
  val w = size.width
  val h = size.height

  // Starlit high-velocity horizon backdrop
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF061028), Color(0xFF102A54), Color(0xFF281948)),
      )
  )

  // Streaming speed lines rushing left
  val activeColor =
    when {
      t < 0.34f -> ShiftForm.STRIDER.primaryColor
      t < 0.68f -> ShiftForm.ZEPHYR.primaryColor
      else -> ShiftForm.BASTION.primaryColor
    }
  for (i in 0 until 22) {
    val ly = h * (0.10f + ((i * 0.137f) % 0.62f))
    val lx = w - (((t * 2.6f + i * 0.19f) % 1.3f) * w)
    val len = 85f + (i % 4) * 38f
    drawLine(
      brush = Brush.horizontalGradient(listOf(Color.Transparent, activeColor.copy(alpha = 0.6f), Color.White)),
      start = Offset(lx - len, ly),
      end = Offset(lx, ly),
      strokeWidth = if (i % 3 == 0) 3.5f else 2f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
  }

  // Glowing horizon runway
  val groundY = h * 0.62f
  drawRect(Color(0xFF090E22), topLeft = Offset(0f, groundY), size = Size(w, h - groundY))
  drawLine(
    color = activeColor.copy(alpha = 0.85f),
    start = Offset(0f, groundY),
    end = Offset(w, groundY),
    strokeWidth = 4f,
    blendMode = BlendMode.Screen,
  )

  // Hero trajectory across the 3 form transformations
  val heroX = w * (0.14f + t * 0.72f)
  val heroY =
    when {
      t < 0.34f -> groundY - 26f - sin((t / 0.34f) * PI.toFloat()) * 42f
      t < 0.68f -> {
        val u = (t - 0.34f) / 0.34f
        groundY - 26f - sin(u * PI.toFloat()) * (h * 0.28f)
      }
      else -> groundY - 22f
    }

  // Multi-layered luminous slipstream ribbon trailing behind hero
  val trailPath = Path()
  val trailSteps = 18
  for (k in 0..trailSteps) {
    val pt = (t - k * 0.015f).coerceAtLeast(0f)
    val px = w * (0.14f + pt * 0.72f)
    val py =
      when {
        pt < 0.34f -> groundY - 26f - sin((pt / 0.34f) * PI.toFloat()) * 42f
        pt < 0.68f -> groundY - 26f - sin(((pt - 0.34f) / 0.34f) * PI.toFloat()) * (h * 0.28f)
        else -> groundY - 22f
      }
    if (k == 0) trailPath.moveTo(px, py) else trailPath.lineTo(px, py)
  }
  drawPath(
    path = trailPath,
    color = activeColor.copy(alpha = 0.42f),
    style = Stroke(width = 24f, cap = StrokeCap.Round),
    blendMode = BlendMode.Screen,
  )
  drawPath(
    path = trailPath,
    color = Color.White.copy(alpha = 0.88f),
    style = Stroke(width = 7f, cap = StrokeCap.Round),
    blendMode = BlendMode.Screen,
  )

  // Luminous cyan gliding wind-rings during Zephyr Glide (t in 0.34..0.68)
  if (t in 0.34f..0.68f) {
    for (s in 0 until 6) {
      val spread = (s - 2.5f) * 14f
      val drift = ((t * 10f + s * 0.31f) % 1f) * 70f
      drawLine(
        color = LuminousCyan.copy(alpha = (1f - drift / 70f) * 0.85f),
        start = Offset(heroX - 24f - drift, heroY + spread),
        end = Offset(heroX - 6f - drift * 0.6f, heroY + spread),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round,
        blendMode = BlendMode.Screen,
      )
    }
  }

  // Morph burst shockwaves at transition beats (0.34 and 0.68)
  for (beat in listOf(0.34f, 0.68f)) {
    val dtBeat = t - beat
    if (dtBeat in 0f..0.24f) {
      val bt = dtBeat / 0.24f
      val bx = w * (0.14f + beat * 0.72f)
      val by = groundY - 26f
      val ringColor = if (beat < 0.5f) ShiftForm.ZEPHYR.primaryColor else ShiftForm.BASTION.primaryColor
      drawCircle(
        color = ringColor.copy(alpha = (1f - bt) * 0.95f),
        radius = 18f + bt * 150f,
        center = Offset(bx, by),
        style = Stroke(width = 7f * (1f - bt)),
        blendMode = BlendMode.Screen,
      )
      for (sp in 0 until 16) {
        val a = (sp * 22.5f) * PI.toFloat() / 180f
        val d1 = 16f + bt * 125f
        val d2 = 6f + bt * 85f
        drawLine(
          color = Color.White.copy(alpha = 1f - bt),
          start = Offset(bx + cos(a) * d2, by + sin(a) * d2),
          end = Offset(bx + cos(a) * d1, by + sin(a) * d1),
          strokeWidth = 3.5f * (1f - bt * 0.5f),
          cap = StrokeCap.Round,
          blendMode = BlendMode.Screen,
        )
      }
    }
  }

  // Radiant hero core orb + aura
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.White, activeColor.copy(alpha = 0.8f), Color.Transparent),
        center = Offset(heroX, heroY),
        radius = 58f,
      ),
    radius = 58f,
    center = Offset(heroX, heroY),
    blendMode = BlendMode.Screen,
  )
  drawCircle(color = Color.White, radius = 15f, center = Offset(heroX, heroY))
}

// --- ACT 3: WARP IGNITION INTO TITLE ---
private fun DrawScope.drawWarpIgnitionAct(t: Float) {
  val cx = size.width * 0.5f
  val cy = size.height * 0.44f
  val maxR = maxOf(size.width, size.height) * 0.8f

  drawRect(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFF1F3670), Color(0xFF0A1026), MidnightAbyss),
        center = Offset(cx, cy),
        radius = maxR,
      )
  )

  // Hyper-luminous radial warp streaks
  for (i in 0 until 42) {
    val a = (i * (360f / 42f)) * PI.toFloat() / 180f
    val inner = maxR * (0.08f + t * 0.45f)
    val outer = maxR * (0.28f + t * 0.95f)
    val c = if (i % 2 == 0) LuminousCyan else SolarGold
    drawLine(
      color = c.copy(alpha = (1f - t * 0.55f) * 0.85f),
      start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
      end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
      strokeWidth = 3.5f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
  }

  // Central supernova bloom
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.85f), SolarGold.copy(alpha = 0.5f), Color.Transparent),
        center = Offset(cx, cy),
        radius = minOf(size.width, size.height) * (0.18f + t * 0.55f),
      ),
    radius = minOf(size.width, size.height) * (0.18f + t * 0.55f),
    center = Offset(cx, cy),
    blendMode = BlendMode.Screen,
  )
}
