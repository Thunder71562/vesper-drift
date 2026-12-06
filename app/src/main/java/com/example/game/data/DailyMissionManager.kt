package com.example.game.data

import com.example.game.model.DailyMission
import com.example.game.model.DailyMissionState
import com.example.game.model.DailyMissionType
import com.example.game.model.RunSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.random.Random

/**
 * Deterministic daily mission generator, progress tracker, and Astral Shard reward manager.
 * Guarantees 3 varied missions per calendar day (always including a shapeshifting or distance feat)
 * plus a +100 Astral Shard bonus chest upon completing all 3.
 */
object DailyMissionManager {
  const val DAILY_BONUS_SHARDS = 100

  fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun ensureForDate(state: DailyMissionState, dateKey: String = todayKey()): DailyMissionState {
    if (state.dateKey == dateKey && state.missions.size == 3) return state
    return generateForDate(dateKey)
  }

  fun generateForDate(dateKey: String): DailyMissionState {
    val seed = dateKey.hashCode().toLong() * 31L + 7919L
    val rng = Random(seed)

    // Always include one core signature mission (Shapeshift Count or Travel Distance) + 2 varied skill feats
    val corePool = listOf(DailyMissionType.SHAPESHIFT_COUNT, DailyMissionType.TRAVEL_DISTANCE)
    val firstCore = corePool[rng.nextInt(corePool.size)]
    val remainingPool = DailyMissionType.entries.filter { it != firstCore }.shuffled(rng)
    val chosen = listOf(firstCore, remainingPool[0], remainingPool[1])

    val missions = chosen.map { type ->
      DailyMission(
        type = type,
        target = type.defaultTarget,
        progress = 0,
        claimed = false,
      )
    }
    return DailyMissionState(
      dateKey = dateKey,
      missions = missions,
      bonusClaimed = false,
    )
  }

  fun applyRunSummary(state: DailyMissionState, summary: RunSummary): DailyMissionState {
    val ensured = ensureForDate(state, state.dateKey.ifBlank { todayKey() })
    val updated = ensured.missions.map { mission ->
      val delta =
        when (mission.type) {
          DailyMissionType.SHAPESHIFT_COUNT -> summary.shiftCount
          DailyMissionType.TRAVEL_DISTANCE -> summary.meters
          DailyMissionType.SHATTER_MONOLITHS -> summary.shatters
          DailyMissionType.THREAD_RINGS -> summary.ringsThreaded
          DailyMissionType.COLLECT_MOTES -> summary.motesCollected
          DailyMissionType.CLUTCH_SHIFTS -> summary.clutchShifts
          DailyMissionType.LOTUS_VAULTS -> summary.springPadsUsed
          DailyMissionType.TRIGGER_OVERDRIVE -> summary.overdriveCount
        }
      mission.copy(progress = min(mission.target, mission.progress + delta.coerceAtLeast(0)))
    }
    return ensured.copy(missions = updated)
  }

  fun claimMission(
    state: DailyMissionState,
    type: DailyMissionType,
  ): Pair<DailyMissionState, Int> {
    var awarded = 0
    val updated = state.missions.map { mission ->
      if (mission.type == type && mission.canClaim) {
        awarded = mission.type.rewardShards
        mission.copy(claimed = true)
      } else {
        mission
      }
    }
    return state.copy(missions = updated) to awarded
  }

  fun claimDailyBonus(state: DailyMissionState): Pair<DailyMissionState, Int> {
    if (!state.canClaimBonus) return state to 0
    return state.copy(bonusClaimed = true) to DAILY_BONUS_SHARDS
  }

  fun claimAllAvailable(state: DailyMissionState): Pair<DailyMissionState, Int> {
    var totalAwarded = 0
    val updated = state.missions.map { mission ->
      if (mission.canClaim) {
        totalAwarded += mission.type.rewardShards
        mission.copy(claimed = true)
      } else {
        mission
      }
    }
    var nextState = state.copy(missions = updated)
    if (nextState.canClaimBonus) {
      totalAwarded += DAILY_BONUS_SHARDS
      nextState = nextState.copy(bonusClaimed = true)
    }
    return nextState to totalAwarded
  }
}
