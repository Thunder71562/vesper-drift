package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.model.ComfortSettings
import com.example.game.model.PlayerProgress
import com.example.game.model.ShiftForm
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.SolarGold
import java.util.Locale
import kotlin.math.abs

private enum class SwipeDir {
  UP,
  DOWN,
  LEFT,
  RIGHT,
}

@Composable
fun GameHudAndControls(
  engine: GameEngine,
  frameTick: Long,
  progress: PlayerProgress,
  comfort: ComfortSettings,
  onLeapDown: () -> Unit,
  onLeapUp: () -> Unit,
  onShiftForm: (ShiftForm) -> Unit,
  onTriggerOverdrive: () -> Unit,
  onSwipeVisual: (Float, Float, Float, Float, Color, String) -> Unit,
  onPauseClick: () -> Unit,
) {
  @Suppress("UNUSED_EXPRESSION")
  frameTick

  val density = LocalDensity.current
  val initialSwipePx = with(density) { 20.dp.toPx() }
  val chainSwipePx = with(density) { 36.dp.toPx() }
  val lastTapTimeHolder = remember { longArrayOf(0L) }

  Box(modifier = Modifier.fillMaxSize()) {
    // CHROME DINO TAP-TO-JUMP + TACTICAL SWIPE-TO-SHAPESHIFT LAYER:
    // Tap anywhere -> snappy Chrome Dino jump!
    // Swipe ↓ Bastion (fast-drop / roll / shatter), → Zephyr (glide), ← Strider (sprint), ↑ Jump!
    Box(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(initialSwipePx, chainSwipePx) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              var anchor = down.position
              val pointerId = down.id
              var anySwipeFired = false
              var lastDir: SwipeDir? = null
              var leapActive = false

              val nowMs = System.currentTimeMillis()
              if (nowMs - lastTapTimeHolder[0] < 280L && engine.isOverdriveReady) {
                onTriggerOverdrive()
                anySwipeFired = true
                lastTapTimeHolder[0] = 0L
              } else {
                lastTapTimeHolder[0] = nowMs
              }

              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) {
                  if (!anySwipeFired && !leapActive) {
                    onLeapDown()
                    leapActive = true
                  }
                  if (leapActive) onLeapUp()
                  break
                }

                val dx = change.position.x - anchor.x
                val dy = change.position.y - anchor.y
                val absX = abs(dx)
                val absY = abs(dy)
                val threshold = if (anySwipeFired) chainSwipePx else initialSwipePx

                if (absX >= threshold || absY >= threshold) {
                  val dir =
                    if (absY >= absX) {
                      if (dy < 0f) SwipeDir.UP else SwipeDir.DOWN
                    } else {
                      if (dx > 0f) SwipeDir.RIGHT else SwipeDir.LEFT
                    }

                  if (!anySwipeFired || dir != lastDir) {
                    anySwipeFired = true
                    lastDir = dir
                    when (dir) {
                      SwipeDir.UP -> {
                        onLeapDown()
                        leapActive = true
                        onSwipeVisual(anchor.x, anchor.y, change.position.x, change.position.y, SolarGold, "↑ JUMP")
                      }
                      SwipeDir.DOWN -> {
                        onShiftForm(ShiftForm.BASTION)
                        onSwipeVisual(
                          anchor.x,
                          anchor.y,
                          change.position.x,
                          change.position.y,
                          ShiftForm.BASTION.primaryColor,
                          "↓ BASTION",
                        )
                      }
                      SwipeDir.RIGHT -> {
                        onShiftForm(ShiftForm.ZEPHYR)
                        onSwipeVisual(
                          anchor.x,
                          anchor.y,
                          change.position.x,
                          change.position.y,
                          ShiftForm.ZEPHYR.primaryColor,
                          "→ ZEPHYR",
                        )
                      }
                      SwipeDir.LEFT -> {
                        onShiftForm(ShiftForm.STRIDER)
                        onSwipeVisual(
                          anchor.x,
                          anchor.y,
                          change.position.x,
                          change.position.y,
                          ShiftForm.STRIDER.primaryColor,
                          "← STRIDER",
                        )
                      }
                    }
                    anchor = change.position
                  }
                }
              }
            }
          }
          .testTag("swipe_gesture_canvas"),
    )

    // TOP LANDSCAPE HUD BAR
    Column(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .fillMaxWidth()
          .safeDrawingPadding()
          .padding(horizontal = 14.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        // Left: Sparks + Flow Multiplier + Overdrive Charge
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .background(Color(0xAA080E22))
                .border(1.dp, Color(0x4456F0FF), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              for (i in 0 until GameEngine.MAX_SPARKS) {
                val lit = i < engine.sparks
                Box(
                  modifier =
                    Modifier.size(10.dp)
                      .clip(CircleShape)
                      .background(if (lit) SolarGold else Color(0x33FFFFFF))
                      .border(1.dp, if (lit) Color.White else Color(0x55FFFFFF), CircleShape)
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${engine.score} PTS",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
              modifier =
                Modifier.width(126.dp)
                  .height(5.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .background(Color(0x33FFFFFF))
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth(
                      if (engine.flowMultiplier >= GameEngine.MAX_FLOW_MULTIPLIER) 1f
                      else engine.flowMeter.coerceIn(0f, 1f)
                    )
                    .height(5.dp)
                    .background(Brush.horizontalGradient(listOf(LuminousCyan, SolarGold)))
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text =
                if (engine.isOverdriveActive) "RADIANT OVERDRIVE!"
                else if (engine.flowMultiplier >= 3) "SOLAR SURGE x${engine.flowMultiplier}"
                else "FLOW x${engine.flowMultiplier}",
              style = MaterialTheme.typography.labelSmall,
              color = if (engine.isOverdriveActive || engine.flowMultiplier >= 3) SolarGold else LuminousCyan,
            )
          }

          OverdriveHudBadge(
            charge = engine.overdriveCharge,
            isActive = engine.isOverdriveActive,
            activeProgress = (engine.overdriveTimer / GameEngine.OVERDRIVE_DURATION).coerceIn(0f, 1f),
            isReady = engine.isOverdriveReady,
            onTrigger = onTriggerOverdrive,
          )
        }

        // Center: Active Form Indicator Strip
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(12.dp))
              .background(Color(0xAA080E22))
              .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
              .padding(horizontal = 8.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FormBadgePill(form = ShiftForm.STRIDER, active = engine.currentForm == ShiftForm.STRIDER)
          FormBadgePill(form = ShiftForm.ZEPHYR, active = engine.currentForm == ShiftForm.ZEPHYR)
          FormBadgePill(form = ShiftForm.BASTION, active = engine.currentForm == ShiftForm.BASTION)
        }

        // Right: Distance + Speed + Pause
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .background(Color(0xAA080E22))
                .border(1.dp, Color(0x4456F0FF), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.End,
          ) {
            Text(
              text = "${engine.meters.toInt()} m",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              text = String.format(Locale.US, "%.1f m/s", engine.speedMps),
              style = MaterialTheme.typography.labelSmall,
              color = LuminousCyan,
            )
            if (engine.meters.toInt() > progress.bestMeters && progress.bestMeters > 0) {
              Text(
                text = "NEW BEST",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = SolarGold,
              )
            }
          }

          IconButton(
            onClick = onPauseClick,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(Color(0xAA080E22))
                .border(1.dp, Color(0x55FFFFFF), CircleShape)
                .testTag("pause_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.action_pause),
              tint = Color.White,
            )
          }
        }
      }

      AnimatedVisibility(
        visible = engine.bannerTimer > 0f,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Column(
          modifier =
            Modifier.padding(top = 6.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xBB080E22))
              .border(1.dp, SolarGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
              .padding(horizontal = 20.dp, vertical = 5.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = engine.bannerTitle,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 15.sp, letterSpacing = 2.5.sp),
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = engine.bannerSubtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SolarGold,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    // Subtle Chrome Dino Tap-Jump + Swipe Legend Strip at Bottom Center
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .safeDrawingPadding()
          .padding(bottom = 8.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color(0x88080E22))
          .border(1.dp, Color(0x3356F0FF), RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 3.dp),
    ) {
      Text(
        text = "TAP TO JUMP  •  SWIPE ↓ BASTION  •  → ZEPHYR  •  ← STRIDER",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
        color = Color.White.copy(alpha = 0.78f),
      )
    }

    // BOTTOM COMPACT LANDSCAPE TOUCH PADS (0ms direct JUMP + instant Shift pads)
    if (comfort.showOnScreenPads) {
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        val leapBlock: @Composable () -> Unit = {
          LeapTouchPad(
            activeForm = engine.currentForm,
            onDown = onLeapDown,
            onUp = onLeapUp,
          )
        }
        val shiftBlock: @Composable () -> Unit = {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
          ) {
            FormTouchPad(
              form = ShiftForm.STRIDER,
              icon = Icons.Rounded.Bolt,
              selected = engine.currentForm == ShiftForm.STRIDER,
              onPress = { onShiftForm(ShiftForm.STRIDER) },
            )
            FormTouchPad(
              form = ShiftForm.ZEPHYR,
              icon = Icons.Rounded.FlutterDash,
              selected = engine.currentForm == ShiftForm.ZEPHYR,
              onPress = { onShiftForm(ShiftForm.ZEPHYR) },
            )
            FormTouchPad(
              form = ShiftForm.BASTION,
              icon = Icons.Rounded.Shield,
              selected = engine.currentForm == ShiftForm.BASTION,
              onPress = { onShiftForm(ShiftForm.BASTION) },
            )
          }
        }

        if (comfort.leftHandedControls) {
          shiftBlock()
          leapBlock()
        } else {
          leapBlock()
          shiftBlock()
        }
      }
    }
  }
}

@Composable
private fun OverdriveHudBadge(
  charge: Float,
  isActive: Boolean,
  activeProgress: Float,
  isReady: Boolean,
  onTrigger: () -> Unit,
) {
  val fill = if (isActive) activeProgress else charge.coerceIn(0f, 1f)
  val borderColor =
    when {
      isActive -> SolarGold
      isReady -> Color.White
      else -> Color(0x44FFD166)
    }
  val bg =
    when {
      isReady -> Brush.horizontalGradient(listOf(SolarGold, Color(0xFFFF9F1C)))
      isActive -> Brush.horizontalGradient(listOf(Color(0xCCFFD166), Color(0xCC56F0FF)))
      else -> Brush.horizontalGradient(listOf(Color(0xAA080E22), Color(0xAA101933)))
    }

  Column(
    modifier =
      Modifier.height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(bg)
        .border(if (isReady || isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
        .clickable(enabled = isReady, onClick = onTrigger)
        .padding(horizontal = 10.dp, vertical = 5.dp)
        .testTag("overdrive_button"),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = "Radiant Overdrive",
        tint = if (isReady || isActive) Color(0xFF0A0F22) else SolarGold,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = if (isReady) "OVERDRIVE!" else if (isActive) "RADIANT" else "RADIANCE",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (isReady || isActive) Color(0xFF0A0F22) else Color.White,
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Box(
      modifier =
        Modifier.width(74.dp)
          .height(4.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(if (isReady || isActive) Color(0x44000000) else Color(0x33FFFFFF))
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(fill)
            .height(4.dp)
            .background(if (isReady || isActive) Color.White else SolarGold)
      )
    }
  }
}

@Composable
private fun FormBadgePill(form: ShiftForm, active: Boolean) {
  val icon = when (form) {
    ShiftForm.STRIDER -> Icons.Rounded.Bolt
    ShiftForm.ZEPHYR -> Icons.Rounded.FlutterDash
    ShiftForm.BASTION -> Icons.Rounded.Shield
  }
  Box(
    modifier =
      Modifier.size(28.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(if (active) form.primaryColor else Color(0x22FFFFFF))
        .border(
          width = if (active) 1.5.dp else 1.dp,
          color = if (active) Color.White else form.primaryColor.copy(alpha = 0.4f),
          shape = RoundedCornerShape(8.dp),
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = form.displayName,
      tint = if (active) Color(0xFF0A1024) else form.primaryColor.copy(alpha = 0.85f),
      modifier = Modifier.size(17.dp),
    )
  }
}

@Composable
private fun LeapTouchPad(
  activeForm: ShiftForm,
  onDown: () -> Unit,
  onUp: () -> Unit,
) {
  val label = if (activeForm == ShiftForm.ZEPHYR) "FLAP" else "JUMP"
  Box(
    modifier =
      Modifier.size(width = 92.dp, height = 64.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(Brush.verticalGradient(listOf(Color(0xB3182752), Color(0xCC0B132B))))
        .border(1.8.dp, LuminousCyan.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
        .pointerInput(Unit) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            onDown()
            waitForUpOrCancellation()
            onUp()
          }
        }
        .testTag("leap_control_pad"),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowUp,
        contentDescription = stringResource(R.string.action_leap),
        tint = LuminousCyan,
        modifier = Modifier.size(24.dp),
      )
      Text(text = label, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
  }
}

@Composable
private fun FormTouchPad(
  form: ShiftForm,
  icon: ImageVector,
  selected: Boolean,
  onPress: () -> Unit,
) {
  val bg =
    if (selected) {
      Brush.verticalGradient(listOf(form.primaryColor.copy(alpha = 0.90f), form.glowColor.copy(alpha = 0.76f)))
    } else {
      Brush.verticalGradient(listOf(Color(0xB3141E3E), Color(0xCC090F24)))
    }
  val contentTint = if (selected) Color(0xFF090E1E) else form.primaryColor

  Box(
    modifier =
      Modifier.size(width = 66.dp, height = 64.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(bg)
        .border(
          width = if (selected) 2.dp else 1.3.dp,
          color = if (selected) Color.White else form.primaryColor.copy(alpha = 0.7f),
          shape = RoundedCornerShape(16.dp),
        )
        .pointerInput(form) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            onPress()
            waitForUpOrCancellation()
          }
        }
        .testTag("shift_${form.name.lowercase()}_pad"),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
      Icon(imageVector = icon, contentDescription = form.displayName, tint = contentTint, modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = form.displayName.take(7),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
        color = contentTint,
      )
    }
  }
}
