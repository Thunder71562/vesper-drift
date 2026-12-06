package com.example

import com.example.game.engine.GameEngine
import com.example.game.model.Biome
import com.example.game.model.GameMap
import com.example.game.model.GamePhase
import com.example.game.model.GroundKind
import com.example.game.model.GroundSegment
import com.example.game.model.ObstacleKind
import com.example.game.model.ShiftForm
import com.example.game.model.WorldObstacle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

  private fun stepFrames(engine: GameEngine, frames: Int, dt: Float = 1f / 60f) {
    repeat(frames) { engine.update(dt) }
  }

  @Test
  fun striderLeapAndLandWorksSmoothly() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.MERIDIAN_EXPANSE, seed = 1234L)
    assertEquals(GamePhase.PLAYING, engine.phase)
    assertTrue(engine.isGrounded)

    engine.onLeapPressed()
    stepFrames(engine, 10)
    assertFalse("Player should be airborne after leap", engine.isGrounded)
    assertTrue("Player Y should be negative (upward)", engine.playerY < -40f)

    stepFrames(engine, 55)
    assertTrue("Player should land back on runway", engine.isGrounded)
    assertEquals(0f, engine.playerY, 0.5f)
  }

  @Test
  fun zephyrGlideReducesFallRateComparedToStrider() {
    val striderEngine = GameEngine()
    striderEngine.startNewRun(seed = 1234L)
    striderEngine.onLeapPressed()
    stepFrames(striderEngine, 26)
    val yAfterStriderFall = run {
      stepFrames(striderEngine, 20)
      striderEngine.playerY
    }

    val zephyrEngine = GameEngine()
    zephyrEngine.startNewRun(seed = 1234L)
    zephyrEngine.onLeapPressed()
    stepFrames(zephyrEngine, 26)
    zephyrEngine.shiftForm(ShiftForm.ZEPHYR)
    stepFrames(zephyrEngine, 20)

    assertTrue(
      "Zephyr glide (${zephyrEngine.playerY}) should stay higher than Strider ($yAfterStriderFall)",
      zephyrEngine.playerY < yAfterStriderFall - 20f,
    )
  }

  @Test
  fun bastionShattersAmberMonolithAndChargesOverdrive() {
    val engine = GameEngine()
    engine.startNewRun(seed = 1234L)
    engine.obstacles.clear()
    engine.grounds.clear()
    engine.grounds += GroundSegment(1, -200f, 3000f, 0f, GroundKind.SOLID)
    engine.obstacles +=
      WorldObstacle(
        id = 999,
        kind = ObstacleKind.AMBER_MONOLITH,
        x = 220f,
        y = 0f,
        width = 48f,
        height = 112f,
      )

    engine.shiftForm(ShiftForm.BASTION)
    stepFrames(engine, 60)

    assertEquals("Monolith should be shattered by Bastion", 1, engine.shatters)
    assertEquals("Sparks should remain untouched on clean shatter", GameEngine.MAX_SPARKS, engine.sparks)
    assertTrue("Overdrive gauge should gain charge on shatter", engine.overdriveCharge > 0.15f)
    assertTrue("Score should include shatter reward", engine.score >= 750)
  }

  @Test
  fun lotusSpringPadLaunchesRunnerSkyward() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.SAKURA_CLOUDFALL, seed = 1234L)
    assertEquals(Biome.BLOSSOM_DAWN, engine.currentBiome)
    engine.obstacles.clear()
    engine.grounds.clear()
    engine.grounds += GroundSegment(1, -200f, 3000f, 0f, GroundKind.SOLID)
    engine.obstacles +=
      WorldObstacle(
        id = 555,
        kind = ObstacleKind.LOTUS_SPRING_PAD,
        x = 180f,
        y = 0f,
        width = 68f,
        height = 24f,
      )

    stepFrames(engine, 40)
    assertFalse("Lotus Spring Pad should launch player airborne", engine.isGrounded)
    assertTrue("Player should launch high into the sky (y=${engine.playerY})", engine.playerY < -90f)
  }

  @Test
  fun bastionRollsSafelyUnderVoidOverhang() {
    val engine = GameEngine()
    engine.startNewRun(seed = 1234L)
    engine.obstacles.clear()
    engine.grounds.clear()
    engine.grounds += GroundSegment(1, -200f, 3000f, 0f, GroundKind.SOLID)
    engine.obstacles +=
      WorldObstacle(
        id = 777,
        kind = ObstacleKind.VOID_OVERHANG,
        x = 180f,
        y = -76f,
        width = 160f,
        height = 46f,
      )

    engine.shiftForm(ShiftForm.BASTION)
    stepFrames(engine, 75)

    assertEquals("Bastion should pass cleanly under overhang with 0 stumbles", 0, engine.stumbles)
    assertEquals(GameEngine.MAX_SPARKS, engine.sparks)
  }

  @Test
  fun automatedShapeshiftingPlaytestOnSakuraCloudfall() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.SAKURA_CLOUDFALL, seed = 999L)

    repeat(2400) {
      if (engine.phase != GamePhase.PLAYING) return@repeat

      if (engine.isOverdriveReady) {
        engine.triggerOverdrive()
      }

      val px = engine.playerX
      val upcomingObs =
        engine.obstacles.firstOrNull { !it.shattered && it.x + it.width > px - 10f && it.x - px < 190f }
      val upcomingGapOrBrine =
        engine.grounds.firstOrNull {
          it.kind != GroundKind.SOLID && it.endX > px && it.startX - px < 110f
        }

      when {
        upcomingObs != null &&
          (upcomingObs.kind == ObstacleKind.AMBER_MONOLITH ||
            upcomingObs.kind == ObstacleKind.VOID_OVERHANG) -> {
          engine.shiftForm(ShiftForm.BASTION)
        }
        upcomingObs != null && upcomingObs.kind == ObstacleKind.UPDRAFT_GEYSER -> {
          engine.shiftForm(ShiftForm.ZEPHYR)
        }
        upcomingGapOrBrine != null -> {
          if (engine.isGrounded && upcomingGapOrBrine.startX - px < 80f) {
            engine.shiftForm(ShiftForm.STRIDER)
            engine.onLeapPressed()
          } else if (!engine.isGrounded && engine.velocityY > 0f) {
            engine.shiftForm(ShiftForm.ZEPHYR)
          }
        }
        upcomingObs != null && upcomingObs.kind == ObstacleKind.THORN_BARRIER -> {
          if (engine.isGrounded && upcomingObs.x - px < 110f) {
            engine.shiftForm(ShiftForm.STRIDER)
            engine.onLeapPressed()
          }
        }
        engine.isGrounded && engine.currentForm != ShiftForm.STRIDER -> {
          engine.shiftForm(ShiftForm.STRIDER)
        }
      }

      engine.update(1f / 60f)
    }

    assertTrue("Playtest bot on Sakura Cloudfall should traverse smoothly past 250m (got ${engine.meters}m)", engine.meters > 250f)
    assertTrue("Upcoming ground segments should stay populated", engine.grounds.isNotEmpty())
  }
}
