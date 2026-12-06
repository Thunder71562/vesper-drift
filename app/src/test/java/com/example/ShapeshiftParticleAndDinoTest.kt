package com.example

import com.example.game.engine.GameEngine
import com.example.game.engine.ParticleKind
import com.example.game.model.GameMap
import com.example.game.model.GroundKind
import com.example.game.model.GroundSegment
import com.example.game.model.ShiftForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeshiftParticleAndDinoTest {

  private fun stepFrames(engine: GameEngine, frames: Int, dt: Float = 1f / 60f) {
    repeat(frames) { engine.update(dt) }
  }

  @Test
  fun shapeshiftTriggersLuminousSparksSpeedLinesAndTrailSurge() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.MERIDIAN_EXPANSE, seed = 77L)
    engine.obstacles.clear()
    engine.grounds.clear()
    engine.grounds += GroundSegment(1, -200f, 5000f, 0f, GroundKind.SOLID)

    engine.shiftForm(ShiftForm.ZEPHYR)

    val pe = engine.particleEngine
    assertTrue("Shift surge timer should activate on shapeshift", pe.isShiftSurgeActive)
    assertTrue(
      "Shapeshift should emit directional SPARK_STREAK sparks",
      pe.particles.any { it.kind == ParticleKind.SPARK_STREAK },
    )
    assertTrue(
      "Shapeshift should emit STAR_FLARE form burst particles",
      pe.particles.any { it.kind == ParticleKind.STAR_FLARE },
    )
    assertTrue(
      "Shapeshift should emit slipstream SPEED_LINE particles",
      pe.particles.any { it.kind == ParticleKind.SPEED_LINE },
    )

    // Step forward and confirm multi-point luminous slipstream ribbon populates
    stepFrames(engine, 12)
    assertTrue("Slipstream ribbon should record multiple trail points", pe.trailPoints.size >= 4)
  }

  @Test
  fun dinoTapJumpProducesVariableArcHeightAndCleanLanding() {
    // Full jump (held)
    val fullJump = GameEngine()
    fullJump.startNewRun(map = GameMap.SAKURA_CLOUDFALL, seed = 88L)
    fullJump.obstacles.clear()
    fullJump.grounds.clear()
    fullJump.grounds += GroundSegment(1, -200f, 6000f, 0f, GroundKind.SOLID)

    fullJump.onLeapPressed()
    var fullApexY = 0f
    repeat(75) {
      fullJump.update(1f / 60f)
      if (fullJump.playerY < fullApexY) fullApexY = fullJump.playerY
    }
    fullJump.onLeapReleased()

    // Short hop (early tap release like Chrome Dino)
    val shortHop = GameEngine()
    shortHop.startNewRun(map = GameMap.SAKURA_CLOUDFALL, seed = 88L)
    shortHop.obstacles.clear()
    shortHop.grounds.clear()
    shortHop.grounds += GroundSegment(1, -200f, 6000f, 0f, GroundKind.SOLID)

    shortHop.onLeapPressed()
    stepFrames(shortHop, 4)
    shortHop.onLeapReleased()
    var shortApexY = 0f
    repeat(70) {
      shortHop.update(1f / 60f)
      if (shortHop.playerY < shortApexY) shortApexY = shortHop.playerY
    }

    assertTrue("Full tap jump should clear thorn barriers easily (apex=$fullApexY)", fullApexY < -110f)
    assertTrue(
      "Quick tap release should produce a lower controlled hop ($shortApexY vs $fullApexY)",
      shortApexY > fullApexY + 18f,
    )
    assertTrue("Full jump should land back cleanly on runway", fullJump.isGrounded)
    assertTrue("Short hop should land back cleanly on runway", shortHop.isGrounded)
    assertEquals(0f, shortHop.playerY, 0.5f)
  }

  @Test
  fun airborneBastionShiftFastDropsAndEmitsShapeshiftSparks() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.MERIDIAN_EXPANSE, seed = 99L)
    engine.obstacles.clear()
    engine.grounds.clear()
    engine.grounds += GroundSegment(1, -200f, 5000f, 0f, GroundKind.SOLID)

    engine.onLeapPressed()
    stepFrames(engine, 16)
    assertFalse("Player should be airborne near apex", engine.isGrounded)

    // Swipe down into Bastion mid-air for instant Dino-style fast-drop slam
    engine.shiftForm(ShiftForm.BASTION)
    assertEquals(ShiftForm.BASTION, engine.currentForm)
    assertTrue("Bastion shift should trigger luminous spark surge", engine.particleEngine.isShiftSurgeActive)
    assertTrue(
      "Bastion shift should emit directional sparks",
      engine.particleEngine.particles.any { it.kind == ParticleKind.SPARK_STREAK },
    )

    stepFrames(engine, 18)
    assertTrue("Mid-air Bastion slam should rapidly return player to the runway", engine.isGrounded)
    assertEquals(0f, engine.playerY, 0.5f)
  }
}
