package com.example

import com.example.game.data.DailyMissionManager
import com.example.game.engine.GameEngine
import com.example.game.model.AspectSkin
import com.example.game.model.Biome
import com.example.game.model.DailyMission
import com.example.game.model.DailyMissionState
import com.example.game.model.DailyMissionType
import com.example.game.model.GameMap
import com.example.game.model.PlayerProgress
import com.example.game.model.RunSummary
import com.example.game.model.ShiftForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyMissionTest {

  @Test
  fun generatesDeterministicThreeMissionsIncludingCoreFeat() {
    val dayA = DailyMissionManager.generateForDate("2026-12-06")
    val dayARepeat = DailyMissionManager.generateForDate("2026-12-06")

    assertEquals(3, dayA.missions.size)
    assertEquals(dayA, dayARepeat)
    assertEquals(3, dayA.missions.map { it.type }.toSet().size)
    assertTrue(
      "Daily set must include shapeshifting or distance mission",
      dayA.missions.any {
        it.type == DailyMissionType.SHAPESHIFT_COUNT || it.type == DailyMissionType.TRAVEL_DISTANCE
      },
    )
  }

  @Test
  fun runSummaryProgressesMissionsAndClaimsExactShardsAndBonus() {
    val state =
      DailyMissionState(
        dateKey = "2026-12-06",
        missions =
          listOf(
            DailyMission(DailyMissionType.SHAPESHIFT_COUNT, target = 5),
            DailyMission(DailyMissionType.TRAVEL_DISTANCE, target = 200),
            DailyMission(DailyMissionType.SHATTER_MONOLITHS, target = 2),
          ),
      )

    val summary =
      RunSummary(
        map = GameMap.MERIDIAN_EXPANSE,
        meters = 260,
        score = 5400,
        elapsedSeconds = 24f,
        peakSpeedMps = 19.5f,
        shatters = 2,
        ringsThreaded = 3,
        clutchShifts = 1,
        motesCollected = 20,
        shiftCount = 7,
        springPadsUsed = 1,
        overdriveCount = 1,
        maxFlowMultiplier = 4,
        reachedBiome = Biome.AMBER_REEDLANDS,
        isNewBestMeters = true,
        isNewBestScore = true,
        newlyUnlockedMasteries = emptyList(),
        endReason = "Sparks Depleted",
      )

    val updated = DailyMissionManager.applyRunSummary(state, summary)
    assertTrue(updated.allCompleted)
    assertTrue(updated.canClaimBonus)
    assertEquals(4, updated.claimableCount)

    // Claim single mission and ensure double-claim returns 0
    val (afterFirstClaim, firstAward) =
      DailyMissionManager.claimMission(updated, DailyMissionType.SHAPESHIFT_COUNT)
    assertEquals(DailyMissionType.SHAPESHIFT_COUNT.rewardShards, firstAward)
    val (_, duplicateAward) =
      DailyMissionManager.claimMission(afterFirstClaim, DailyMissionType.SHAPESHIFT_COUNT)
    assertEquals(0, duplicateAward)

    // Claim remaining missions + daily chest bonus
    val (afterClaimAll, remainingAward) = DailyMissionManager.claimAllAvailable(afterFirstClaim)
    val expectedRemaining =
      DailyMissionType.TRAVEL_DISTANCE.rewardShards +
        DailyMissionType.SHATTER_MONOLITHS.rewardShards +
        DailyMissionManager.DAILY_BONUS_SHARDS
    assertEquals(expectedRemaining, remainingAward)
    assertEquals(0, afterClaimAll.claimableCount)
    assertTrue(afterClaimAll.bonusClaimed)
  }

  @Test
  fun engineTracksShiftCountAccuratelyInStride() {
    val engine = GameEngine()
    engine.startNewRun(map = GameMap.MERIDIAN_EXPANSE, seed = 42L)
    assertEquals(0, engine.shiftCount)

    engine.shiftForm(ShiftForm.ZEPHYR)
    engine.shiftForm(ShiftForm.ZEPHYR) // redundant shift should not double-count
    engine.shiftForm(ShiftForm.BASTION)
    engine.shiftForm(ShiftForm.STRIDER)

    assertEquals(3, engine.shiftCount)
  }

  @Test
  fun astralShardCosmeticsUnlockWhenPurchased() {
    val initial = PlayerProgress(astralShards = 200)
    assertFalse(initial.isAspectUnlocked(AspectSkin.CELESTIAL_EMBER))
    assertFalse(initial.isAspectUnlocked(AspectSkin.ECLIPSE_JADE))

    val purchased =
      initial.copy(
        astralShards = initial.astralShards - AspectSkin.CELESTIAL_EMBER.shardCost,
        purchasedAspects = initial.purchasedAspects + AspectSkin.CELESTIAL_EMBER,
      )
    assertTrue(purchased.isAspectUnlocked(AspectSkin.CELESTIAL_EMBER))
    assertEquals(60, purchased.astralShards)
  }
}
