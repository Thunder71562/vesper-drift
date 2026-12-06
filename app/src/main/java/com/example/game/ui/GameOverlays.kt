package com.example.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.DailyMissionManager
import com.example.game.model.AspectSkin
import com.example.game.model.ComfortSettings
import com.example.game.model.DailyMissionType
import com.example.game.model.GameMap
import com.example.game.model.MasteryId
import com.example.game.model.PlayerProgress
import com.example.game.model.RunSummary
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MistLavender
import com.example.ui.theme.SolarGold
import java.util.Locale

enum class ActiveModal {
  NONE,
  MISSIONS,
  ASPECTS,
  MASTERY,
  COMFORT,
}

@Composable
fun AstralShardPill(shards: Int, modifier: Modifier = Modifier) {
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Color(0xCC091026))
        .border(1.dp, SolarGold.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
        .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Diamond,
      contentDescription = "Astral Shards",
      tint = SolarGold,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = "$shards",
      style = MaterialTheme.typography.labelLarge,
      color = SolarGold,
    )
  }
}

@Composable
fun TitleScreenOverlay(
  progress: PlayerProgress,
  comfort: ComfortSettings,
  onPlay: () -> Unit,
  onSelectMap: (GameMap) -> Unit,
  onOpenMissions: () -> Unit,
  onOpenAspects: () -> Unit,
  onOpenMastery: () -> Unit,
  onOpenComfort: () -> Unit,
  onToggleAudio: () -> Unit,
  onReplayStory: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "arcadeMenuMotion")
  val playPulse by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.045f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(900, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "playPulse",
  )
  val titleFloat by infiniteTransition.animateFloat(
    initialValue = -3f,
    targetValue = 3f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(1800, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "titleFloat",
  )
  val glowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.55f,
    targetValue = 0.95f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(1200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "glowAlpha",
  )

  val canAffordNewAspect =
    AspectSkin.entries.any { !progress.isAspectUnlocked(it) && progress.astralShards >= it.shardCost }

  Box(
    modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp, vertical = 10.dp),
  ) {
    // TOP ARCADE STATUS BAR (Studio Credit + Story Replay + Audio Mute + Astral Shards Wallet)
    Row(
      modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier =
          Modifier.clip(RoundedCornerShape(12.dp))
            .background(Color(0x99080E22))
            .border(1.dp, Color(0x4456F0FF), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
      ) {
        Text(
          text = "STARFORGE INTERACTIVE STUDIOS",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold),
          color = LuminousCyan,
        )
        Text(
          text = "CREATED BY RAJAT BISWAS",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.8.sp),
          color = SolarGold.copy(alpha = 0.92f),
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Replay Prologue Story Button
        Row(
          modifier =
            Modifier.height(40.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0xCC091026))
              .border(1.dp, LuminousCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
              .clickable(onClick = onReplayStory)
              .padding(horizontal = 11.dp)
              .testTag("replay_story_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = "Replay Story Prologue",
            tint = LuminousCyan,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "STORY",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
        }

        // Quick Audio Mute Toggle
        IconButton(
          onClick = onToggleAudio,
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(Color(0xCC091026))
              .border(1.dp, Color(0x55FFFFFF), CircleShape)
              .testTag("quick_audio_toggle"),
        ) {
          Icon(
            imageVector = if (comfort.masterAudio) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = if (comfort.masterAudio) "Mute Audio" else "Unmute Audio",
            tint = if (comfort.masterAudio) LuminousCyan else Color(0xFFFF7A8A),
            modifier = Modifier.size(19.dp),
          )
        }

        // Clickable Astral Shards Currency Pill -> Opens Aspects Shop
        AstralShardPill(
          shards = progress.astralShards,
          modifier =
            Modifier.height(40.dp)
              .clickable(onClick = onOpenAspects)
              .testTag("title_shards_pill"),
        )
      }
    }

    // CENTER JETPACK JOYRIDE-STYLE INTERACTIVE LAUNCH DECK (keeps live runner visible below!)
    Row(
      modifier =
        Modifier.align(Alignment.Center)
          .widthIn(max = 790.dp)
          .fillMaxWidth()
          .padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Left: Floating Animated Title Crest + Pulsing LAUNCH RUN Mega CTA
      Column(
        modifier =
          Modifier.weight(1.12f)
            .clip(RoundedCornerShape(20.dp))
            .background(
              Brush.verticalGradient(
                listOf(Color(0xBA0B132B), Color(0xCC070C1D)),
              )
            )
            .border(1.4.dp, LuminousCyan.copy(alpha = 0.45f + glowAlpha * 0.25f), RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.graphicsLayer { translationY = titleFloat },
        ) {
          Text(
            text = "VESPER DRIFT",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 31.sp, letterSpacing = 4.5.sp),
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.2.sp),
            color = LuminousCyan,
            textAlign = TextAlign.Center,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Spring-animated pulsing LAUNCH RUN mega-CTA button
        val playInteraction = remember { MutableInteractionSource() }
        val playPressed by playInteraction.collectIsPressedAsState()
        val playPressScale by animateFloatAsState(
          targetValue = if (playPressed) 0.93f else playPulse,
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
          label = "playPressScale",
        )

        Box(
          modifier =
            Modifier.fillMaxWidth(0.90f)
              .height(50.dp)
              .graphicsLayer {
                scaleX = playPressScale
                scaleY = playPressScale
              }
              .clip(RoundedCornerShape(14.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(SolarGold, Color(0xFFFFA62B), SolarGold),
                )
              )
              .border(2.dp, Color.White.copy(alpha = glowAlpha), RoundedCornerShape(14.dp))
              .clickable(
                interactionSource = playInteraction,
                indication = null,
                onClick = onPlay,
              )
              .testTag("play_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = Color(0xFF090E1E),
              modifier = Modifier.size(26.dp),
            )
            Text(
              text = "LAUNCH RUN",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 2.8.sp),
              color = Color(0xFF090E1E),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Crisp Chrome Dino + Shapeshift Control Pill
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(Color(0x5556F0FF))
              .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
          Text(
            text = "TAP TO JUMP  •  SWIPE ↓ BASTION • → ZEPHYR • ← STRIDER",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
          )
        }

        if (progress.bestMeters > 0) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "BEST ${progress.bestMeters}m",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = SolarGold,
            )
            Text(
              text = "HIGH ${progress.bestScore}",
              style = MaterialTheme.typography.labelMedium,
              color = LuminousCyan,
            )
            Text(
              text = "RUNS ${progress.totalRuns}",
              style = MaterialTheme.typography.labelMedium,
              color = MistLavender,
            )
          }
        }
      }

      // Right: Interactive Realm Selector + Live Daily Mission Preview Strip
      Column(
        modifier =
          Modifier.weight(0.95f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xB8080E22))
            .border(1.2.dp, Color(0x55FFD166), RoundedCornerShape(20.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Map, contentDescription = null, tint = SolarGold, modifier = Modifier.size(15.dp))
            Text(
              text = "SELECT REALM",
              style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.8.sp),
              color = Color.White,
            )
          }
          Text(
            text = progress.selectedAspect.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = progress.selectedAspect.auraTint,
          )
        }

        GameMap.entries.forEach { map ->
          val selected = progress.selectedMap == map
          val mapInteraction = remember { MutableInteractionSource() }
          val mapPressed by mapInteraction.collectIsPressedAsState()
          val mapScale by animateFloatAsState(
            targetValue = if (mapPressed) 0.96f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "mapScale_${map.id}",
          )

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .graphicsLayer {
                  scaleX = mapScale
                  scaleY = mapScale
                }
                .clip(RoundedCornerShape(11.dp))
                .background(
                  if (selected) Brush.horizontalGradient(listOf(map.badgeColor.copy(alpha = 0.30f), map.secondaryColor.copy(alpha = 0.16f)))
                  else Brush.horizontalGradient(listOf(Color(0x660B1228), Color(0x660B1228)))
                )
                .border(
                  width = if (selected) 1.6.dp else 1.dp,
                  color = if (selected) map.badgeColor else Color(0x33FFFFFF),
                  shape = RoundedCornerShape(11.dp),
                )
                .clickable(
                  interactionSource = mapInteraction,
                  indication = null,
                  onClick = { onSelectMap(map) },
                )
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("map_${map.id}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = map.displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp),
                color = if (selected) Color.White else MistLavender,
              )
              Text(
                text = map.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) map.badgeColor else MistLavender.copy(alpha = 0.72f),
                maxLines = 1,
              )
            }
            if (selected) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected",
                tint = map.badgeColor,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        // Live Daily Missions Mini-Tracker Card (Jetpack Joyride style!)
        val completedMissions = progress.dailyMissions.missions.count { it.isCompleted }
        val claimable = progress.dailyMissions.claimableCount
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(if (claimable > 0) Color(0x33FFD166) else Color(0x66101936))
              .border(
                width = 1.dp,
                color = if (claimable > 0) SolarGold else Color(0x4456F0FF),
                shape = RoundedCornerShape(10.dp),
              )
              .clickable(onClick = onOpenMissions)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              imageVector = Icons.Rounded.TaskAlt,
              contentDescription = null,
              tint = if (claimable > 0) SolarGold else LuminousCyan,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                if (claimable > 0) "$claimable REWARD${if (claimable > 1) "S" else ""} READY!"
                else "DAILY FEATS ($completedMissions/3)",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (claimable > 0) SolarGold else Color.White,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            progress.dailyMissions.missions.forEach { m ->
              Box(
                modifier =
                  Modifier.size(8.dp)
                    .clip(CircleShape)
                    .background(if (m.isCompleted) SolarGold else Color(0x44FFFFFF))
              )
            }
          }
        }
      }
    }

    // BOTTOM INTERACTIVE ARCADE DOCK (Springy Jetpack Joyride Tiles with Icons & Badges)
    Row(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .widthIn(max = 760.dp)
          .fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
      TitleDockButton(
        text = "MISSIONS",
        icon = Icons.Rounded.TaskAlt,
        badgeText = if (progress.dailyMissions.claimableCount > 0) "${progress.dailyMissions.claimableCount}" else null,
        highlightBorder = progress.dailyMissions.claimableCount > 0,
        onClick = onOpenMissions,
        modifier = Modifier.weight(1f).testTag("missions_button"),
      )
      TitleDockButton(
        text = "SHOP",
        icon = Icons.Rounded.AutoAwesome,
        badgeText = if (canAffordNewAspect) "NEW" else null,
        highlightBorder = canAffordNewAspect,
        onClick = onOpenAspects,
        modifier = Modifier.weight(1f).testTag("aspects_button"),
      )
      TitleDockButton(
        text = "MASTERY (${progress.unlockedMasteries.size}/${MasteryId.entries.size})",
        icon = Icons.Rounded.EmojiEvents,
        onClick = onOpenMastery,
        modifier = Modifier.weight(1.1f).testTag("mastery_button"),
      )
      TitleDockButton(
        text = "SETTINGS",
        icon = Icons.Rounded.Tune,
        onClick = onOpenComfort,
        modifier = Modifier.weight(0.9f).testTag("comfort_button"),
      )
    }
  }
}

@Composable
private fun TitleDockButton(
  text: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  highlightBorder: Boolean = false,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.93f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "dockScale_$text",
  )

  Box(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(RoundedCornerShape(12.dp))
        .background(
          if (highlightBorder) Brush.verticalGradient(listOf(Color(0xDD262044), Color(0xDD131029)))
          else Brush.verticalGradient(listOf(Color(0xCC111C3B), Color(0xCC091026)))
        )
        .border(
          width = if (highlightBorder) 1.6.dp else 1.dp,
          color = if (highlightBorder) SolarGold else Color(0x6656F0FF),
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(
          interactionSource = interaction,
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (highlightBorder) SolarGold else LuminousCyan,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (highlightBorder) SolarGold else Color.White,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
      if (badgeText != null) {
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(9.dp))
              .background(SolarGold)
              .padding(horizontal = 5.dp, vertical = 1.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
            color = Color(0xFF0A0F20),
          )
        }
      }
    }
  }
}

@Composable
fun PauseOverlay(
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onComfort: () -> Unit,
  onTitle: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0xAA040814)).safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 380.dp)
          .fillMaxWidth(0.65f)
          .clip(RoundedCornerShape(18.dp))
          .background(DeepIndigoSurface)
          .border(1.dp, LuminousCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
          .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "PAUSED",
        style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 4.sp),
        color = Color.White,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onResume,
          modifier = Modifier.weight(1f).height(48.dp).testTag("resume_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = Color(0xFF070C1B)),
        ) {
          Text("RESUME", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onRestart,
          modifier = Modifier.weight(1f).height(48.dp).testTag("pause_restart_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("RESTART", color = SolarGold, style = MaterialTheme.typography.labelLarge)
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = onComfort,
          modifier = Modifier.weight(1f).height(48.dp).testTag("pause_comfort_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("COMFORT", color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onTitle,
          modifier = Modifier.weight(1f).height(48.dp).testTag("pause_title_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("TITLE", color = MistLavender, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun RunSummaryOverlay(
  summary: RunSummary,
  progress: PlayerProgress,
  onRunAgain: () -> Unit,
  onOpenMissions: () -> Unit,
  onTitle: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0xB8050816)).safeDrawingPadding().padding(14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 700.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(DeepIndigoSurface)
          .border(1.5.dp, SolarGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
          .padding(horizontal = 18.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left Column: Distance, Realm & Claimable Missions Callout
        Column(
          modifier = Modifier.weight(0.92f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = summary.map.displayName,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
            color = summary.map.badgeColor,
          )
          Text(
            text = summary.endReason.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFF7A8A),
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${summary.meters} m",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
            color = Color.White,
          )
          if (summary.isNewBestMeters) {
            Text(text = "NEW PERSONAL RECORD!", style = MaterialTheme.typography.labelLarge, color = SolarGold)
          }

          if (progress.dailyMissions.claimableCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = onOpenMissions,
              modifier = Modifier.fillMaxWidth().height(42.dp).testTag("summary_claim_missions_button"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = Color(0xFF070C1B)),
            ) {
              Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "CLAIM ${progress.dailyMissions.claimableCount} REWARD${if (progress.dailyMissions.claimableCount > 1) "S" else ""}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              )
            }
          } else if (summary.newlyUnlockedMasteries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "MASTERY: ${summary.newlyUnlockedMasteries.joinToString(" • ") { it.title }}",
              style = MaterialTheme.typography.labelSmall,
              color = SolarGold,
              textAlign = TextAlign.Center,
            )
          }
        }

        // Right Column: Metrics Grid + Actions
        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatTile("SCORE", "${summary.score}", Modifier.weight(1f))
            StatTile("SHIFTS", "${summary.shiftCount}", Modifier.weight(1f))
            StatTile("PEAK SPEED", String.format(Locale.US, "%.1f m/s", summary.peakSpeedMps), Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatTile("SHATTERS", "${summary.shatters}", Modifier.weight(1f))
            StatTile("RINGS", "${summary.ringsThreaded}", Modifier.weight(1f))
            StatTile("MAX FLOW", "x${summary.maxFlowMultiplier}", Modifier.weight(1f))
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onTitle,
              modifier = Modifier.weight(0.75f).height(46.dp).testTag("summary_title_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("TITLE", color = MistLavender, style = MaterialTheme.typography.labelLarge)
            }
            Button(
              onClick = onRunAgain,
              modifier = Modifier.weight(1.25f).height(46.dp).testTag("run_again_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = Color(0xFF0A0F20)),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("RUN AGAIN", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "BEST ${progress.bestMeters} m  •  SHARDS ${progress.astralShards}  •  STARFORGE INTERACTIVE STUDIOS  •  RAJAT BISWAS",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = MistLavender.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(Color(0x88090F22))
        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
        .padding(vertical = 6.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MistLavender)
    Spacer(modifier = Modifier.height(2.dp))
    Text(text = value, style = MaterialTheme.typography.labelLarge, color = Color.White)
  }
}

@Composable
fun ModalPanelOverlay(
  modal: ActiveModal,
  progress: PlayerProgress,
  comfort: ComfortSettings,
  onSelectAspect: (AspectSkin) -> Unit,
  onPurchaseAspect: (AspectSkin) -> Unit,
  onClaimMission: (DailyMissionType) -> Unit,
  onClaimDailyBonus: () -> Unit,
  onClaimAllMissions: () -> Unit,
  onUpdateComfort: (ComfortSettings) -> Unit,
  onClose: () -> Unit,
) {
  if (modal == ActiveModal.NONE) return

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xC0040814))
        .safeDrawingPadding()
        .padding(14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxWidth()
          .fillMaxHeight(0.90f)
          .clip(RoundedCornerShape(20.dp))
          .background(DeepIndigoSurface)
          .border(1.5.dp, LuminousCyan.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
          .padding(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text =
              when (modal) {
                ActiveModal.MISSIONS -> "DAILY MISSIONS"
                ActiveModal.ASPECTS -> "ASTRAL ASPECTS"
                ActiveModal.MASTERY -> "MASTERY CODEX"
                ActiveModal.COMFORT -> "COMFORT, AUDIO & HAPTICS"
                ActiveModal.NONE -> ""
              },
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          if (modal == ActiveModal.MISSIONS || modal == ActiveModal.ASPECTS) {
            AstralShardPill(shards = progress.astralShards)
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(48.dp).testTag("close_modal_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      when (modal) {
        ActiveModal.MISSIONS -> {
          val state = progress.dailyMissions
          Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "DAILY CYCLE: ${state.dateKey}  •  COMPLETE FEATS TO EARN ASTRAL SHARDS",
              style = MaterialTheme.typography.labelSmall,
              color = MistLavender,
            )
            if (state.claimableCount > 1) {
              Button(
                onClick = onClaimAllMissions,
                modifier = Modifier.height(36.dp).testTag("claim_all_missions_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = Color(0xFF0A0F20)),
              ) {
                Text("CLAIM ALL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
              }
            }
          }

          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(state.missions) { mission ->
              val frac = (mission.progress.toFloat() / mission.target.coerceAtLeast(1)).coerceIn(0f, 1f)
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (mission.canClaim) Color(0x33FFD166) else Color(0x77090F22))
                    .border(
                      1.2.dp,
                      if (mission.canClaim) SolarGold else if (mission.claimed) Color(0x4456F0FF) else Color(0x33FFFFFF),
                      RoundedCornerShape(14.dp),
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                      imageVector = if (mission.isCompleted) Icons.Rounded.TaskAlt else Icons.Rounded.AutoAwesome,
                      contentDescription = null,
                      tint = if (mission.isCompleted) SolarGold else LuminousCyan,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(mission.type.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                  Text(mission.description, style = MaterialTheme.typography.labelSmall, color = MistLavender)
                  Spacer(modifier = Modifier.height(6.dp))
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                      modifier =
                        Modifier.weight(1f)
                          .height(6.dp)
                          .clip(RoundedCornerShape(3.dp))
                          .background(Color(0x33FFFFFF))
                    ) {
                      Box(
                        modifier =
                          Modifier.fillMaxWidth(frac)
                            .height(6.dp)
                            .background(Brush.horizontalGradient(listOf(LuminousCyan, SolarGold)))
                      )
                    }
                    Text(
                      text = "${mission.progress}/${mission.target}",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                    )
                  }
                }

                Spacer(modifier = Modifier.width(12.dp))

                when {
                  mission.canClaim -> {
                    Button(
                      onClick = { onClaimMission(mission.type) },
                      modifier = Modifier.height(44.dp).testTag("claim_${mission.type.name.lowercase()}"),
                      shape = RoundedCornerShape(10.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = Color(0xFF0A0F20)),
                    ) {
                      Text("+${mission.type.rewardShards}", style = MaterialTheme.typography.labelLarge)
                      Spacer(modifier = Modifier.width(3.dp))
                      Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                  }
                  mission.claimed -> {
                    Text(
                      text = "CLAIMED",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = LuminousCyan,
                    )
                  }
                  else -> {
                    AstralShardPill(shards = mission.type.rewardShards)
                  }
                }
              }
            }

            // Daily Completion Chest Bonus (+100 Astral Shards!)
            item {
              val completedCount = state.missions.count { it.isCompleted }
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (state.canClaimBonus) Brush.horizontalGradient(listOf(Color(0x44FFD166), Color(0x4456F0FF)))
                      else Brush.horizontalGradient(listOf(Color(0x66121A36), Color(0x66121A36)))
                    )
                    .border(
                      1.5.dp,
                      if (state.canClaimBonus) SolarGold else LuminousCyan.copy(alpha = 0.4f),
                      RoundedCornerShape(14.dp),
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = SolarGold,
                    modifier = Modifier.size(26.dp),
                  )
                  Column {
                    Text("DAILY CHEST BONUS ($completedCount/3)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                      "Complete all 3 daily missions for +${DailyMissionManager.DAILY_BONUS_SHARDS} Astral Shards",
                      style = MaterialTheme.typography.labelSmall,
                      color = SolarGold,
                    )
                  }
                }
                when {
                  state.canClaimBonus -> {
                    Button(
                      onClick = onClaimDailyBonus,
                      modifier = Modifier.height(44.dp).testTag("claim_daily_bonus_button"),
                      shape = RoundedCornerShape(10.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = Color(0xFF0A0F20)),
                    ) {
                      Text("CLAIM +${DailyMissionManager.DAILY_BONUS_SHARDS}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                  }
                  state.bonusClaimed -> {
                    Text("CLAIMED", style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                  }
                  else -> {
                    AstralShardPill(shards = DailyMissionManager.DAILY_BONUS_SHARDS)
                  }
                }
              }
            }
          }
        }

        ActiveModal.ASPECTS -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(AspectSkin.entries) { aspect ->
              val unlocked = progress.isAspectUnlocked(aspect)
              val selected = progress.selectedAspect == aspect
              val canAfford = !unlocked && progress.astralShards >= aspect.shardCost
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Color(0x3356F0FF) else Color(0x77090F22))
                    .border(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) LuminousCyan else if (canAfford) SolarGold.copy(alpha = 0.65f) else Color(0x33FFFFFF),
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable(enabled = unlocked) { onSelectAspect(aspect) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(aspect.ribbonPrimary, aspect.ribbonSecondary)))
                        .border(1.5.dp, Color.White, CircleShape)
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(aspect.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                      text =
                        when {
                          unlocked -> "Astral Ribbon & Aura Unlocked"
                          aspect.requiredMasteries >= 99 -> "Exclusive Cosmetic • Unlock with Astral Shards"
                          else -> "Unlock with ${aspect.requiredMasteries} Masteries or ${aspect.shardCost} Shards"
                        },
                      style = MaterialTheme.typography.labelSmall,
                      color = if (unlocked) LuminousCyan else MistLavender,
                    )
                  }
                }

                if (unlocked) {
                  Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (selected) SolarGold else LuminousCyan,
                  )
                } else {
                  Button(
                    onClick = { onPurchaseAspect(aspect) },
                    enabled = canAfford,
                    modifier = Modifier.height(42.dp).testTag("buy_aspect_${aspect.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = SolarGold,
                        contentColor = Color(0xFF0A0F20),
                        disabledContainerColor = Color(0x33FFFFFF),
                        disabledContentColor = MistLavender,
                      ),
                  ) {
                    Text("${aspect.shardCost}", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(14.dp))
                  }
                }
              }
            }
          }
        }

        ActiveModal.MASTERY -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(MasteryId.entries) { mastery ->
              val unlocked = mastery in progress.unlockedMasteries
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (unlocked) Color(0x33FFD166) else Color(0x77090F22))
                    .border(
                      1.dp,
                      if (unlocked) SolarGold.copy(alpha = 0.7f) else Color(0x33FFFFFF),
                      RoundedCornerShape(12.dp),
                    )
                    .padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = if (unlocked) SolarGold else MistLavender.copy(alpha = 0.5f),
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = mastery.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) Color.White else MistLavender,
                  )
                  Text(
                    text = mastery.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) SolarGold else MistLavender.copy(alpha = 0.75f),
                  )
                }
              }
            }
          }
        }

        ActiveModal.COMFORT -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            item {
              ComfortToggleRow("Master Audio", comfort.masterAudio) {
                onUpdateComfort(comfort.copy(masterAudio = it))
              }
              ComfortToggleRow("Soothing Ambient BGM", comfort.musicEnabled) {
                onUpdateComfort(comfort.copy(musicEnabled = it))
              }
              ComfortToggleRow("Sound Effects", comfort.sfxEnabled) {
                onUpdateComfort(comfort.copy(sfxEnabled = it))
              }
              ComfortToggleRow("Tactile Haptic Feedback", comfort.hapticsEnabled) {
                onUpdateComfort(comfort.copy(hapticsEnabled = it))
              }
              ComfortToggleRow("On-Screen Touch Pads (Swipes Always Active)", comfort.showOnScreenPads) {
                onUpdateComfort(comfort.copy(showOnScreenPads = it))
              }
              ComfortToggleRow("Reduced Screen Shake", comfort.reducedShake) {
                onUpdateComfort(comfort.copy(reducedShake = it))
              }
              ComfortToggleRow("Reduced Light Flashes", comfort.reducedFlash) {
                onUpdateComfort(comfort.copy(reducedFlash = it))
              }
              ComfortToggleRow("Left-Handed Touch Layout", comfort.leftHandedControls) {
                onUpdateComfort(comfort.copy(leftHandedControls = it))
              }
              ComfortToggleRow("High-Contrast Telegraphs", comfort.highContrastTelegraphs) {
                onUpdateComfort(comfort.copy(highContrastTelegraphs = it))
              }
            }
          }
        }

        ActiveModal.NONE -> {}
      }
    }
  }
}

@Composable
private fun ComfortToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF081024), checkedTrackColor = LuminousCyan),
    )
  }
}

@Composable
fun ExitConfirmationOverlay(
  onStay: () -> Unit,
  onConfirmExit: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xC8040814))
        .clickable(onClick = onStay)
        .safeDrawingPadding()
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 400.dp)
          .fillMaxWidth(0.75f)
          .clip(RoundedCornerShape(20.dp))
          .background(DeepIndigoSurface)
          .border(1.5.dp, SolarGold.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
          .clickable(enabled = false, onClick = {})
          .padding(horizontal = 22.dp, vertical = 20.dp)
          .testTag("exit_confirmation_dialog"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(CircleShape)
            .background(Color(0x28FF5E6C))
            .border(1.dp, Color(0x99FF5E6C), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
          contentDescription = stringResource(R.string.action_exit_confirm),
          tint = Color(0xFFFF7A8A),
          modifier = Modifier.size(24.dp),
        )
      }

      Text(
        text = stringResource(R.string.exit_dialog_title),
        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 1.8.sp),
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.exit_dialog_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MistLavender,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onStay,
          modifier = Modifier.weight(1f).height(48.dp).testTag("exit_stay_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = stringResource(R.string.action_exit_stay),
            color = LuminousCyan,
            style = MaterialTheme.typography.labelLarge,
          )
        }
        Button(
          onClick = onConfirmExit,
          modifier = Modifier.weight(1f).height(48.dp).testTag("exit_confirm_button"),
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFFE63946),
              contentColor = Color.White,
            ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_exit_confirm),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}
