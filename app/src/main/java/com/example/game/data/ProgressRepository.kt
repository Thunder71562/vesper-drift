package com.example.game.data

import android.content.Context
import com.example.game.model.AspectSkin
import com.example.game.model.ComfortSettings
import com.example.game.model.DailyMission
import com.example.game.model.DailyMissionState
import com.example.game.model.DailyMissionType
import com.example.game.model.GameMap
import com.example.game.model.MasteryId
import com.example.game.model.PlayerProgress

class ProgressRepository(context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadProgress(): PlayerProgress {
    val unlockedNames = prefs.getStringSet(KEY_MASTERIES, emptySet()).orEmpty()
    val unlocked = unlockedNames.mapNotNull { name ->
      MasteryId.entries.firstOrNull { it.name == name }
    }.toSet()

    val purchasedIds = prefs.getStringSet(KEY_PURCHASED_ASPECTS, emptySet()).orEmpty()
    val purchased = purchasedIds.mapNotNull { id ->
      AspectSkin.entries.firstOrNull { it.id == id }
    }.toSet()

    val aspectId = prefs.getString(KEY_ASPECT, AspectSkin.CRIMSON_SILK.id)
    val selected = AspectSkin.entries.firstOrNull { it.id == aspectId } ?: AspectSkin.CRIMSON_SILK
    val mapId = prefs.getString(KEY_MAP, GameMap.MERIDIAN_EXPANSE.id)
    val selectedMap = GameMap.entries.firstOrNull { it.id == mapId } ?: GameMap.MERIDIAN_EXPANSE

    val savedMissions = decodeDailyMissions(
      dateKey = prefs.getString(KEY_DAILY_DATE, "").orEmpty(),
      raw = prefs.getString(KEY_DAILY_DATA, "").orEmpty(),
      bonusClaimed = prefs.getBoolean(KEY_DAILY_BONUS, false),
    )
    val currentMissions = DailyMissionManager.ensureForDate(savedMissions)

    val temp = PlayerProgress(
      bestMeters = prefs.getInt(KEY_BEST_METERS, 0),
      bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
      totalRuns = prefs.getInt(KEY_TOTAL_RUNS, 0),
      totalShatters = prefs.getInt(KEY_TOTAL_SHATTERS, 0),
      astralShards = prefs.getInt(KEY_ASTRAL_SHARDS, 0),
      unlockedMasteries = unlocked,
      purchasedAspects = purchased,
      selectedAspect = selected,
      selectedMap = selectedMap,
      dailyMissions = currentMissions,
    )
    val validAspect = if (temp.isAspectUnlocked(selected)) selected else AspectSkin.CRIMSON_SILK
    return temp.copy(selectedAspect = validAspect)
  }

  fun saveProgress(progress: PlayerProgress) {
    prefs.edit()
      .putInt(KEY_BEST_METERS, progress.bestMeters)
      .putInt(KEY_BEST_SCORE, progress.bestScore)
      .putInt(KEY_TOTAL_RUNS, progress.totalRuns)
      .putInt(KEY_TOTAL_SHATTERS, progress.totalShatters)
      .putInt(KEY_ASTRAL_SHARDS, progress.astralShards)
      .putStringSet(KEY_MASTERIES, progress.unlockedMasteries.map { it.name }.toSet())
      .putStringSet(KEY_PURCHASED_ASPECTS, progress.purchasedAspects.map { it.id }.toSet())
      .putString(KEY_ASPECT, progress.selectedAspect.id)
      .putString(KEY_MAP, progress.selectedMap.id)
      .putString(KEY_DAILY_DATE, progress.dailyMissions.dateKey)
      .putString(KEY_DAILY_DATA, encodeDailyMissions(progress.dailyMissions.missions))
      .putBoolean(KEY_DAILY_BONUS, progress.dailyMissions.bonusClaimed)
      .apply()
  }

  fun loadComfortSettings(): ComfortSettings =
    ComfortSettings(
      masterAudio = prefs.getBoolean(KEY_MASTER_AUDIO, true),
      musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, true),
      sfxEnabled = prefs.getBoolean(KEY_SFX_ENABLED, true),
      hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
      showOnScreenPads = prefs.getBoolean(KEY_SHOW_PADS, true),
      reducedShake = prefs.getBoolean(KEY_REDUCED_SHAKE, false),
      reducedFlash = prefs.getBoolean(KEY_REDUCED_FLASH, false),
      leftHandedControls = prefs.getBoolean(KEY_LEFT_HANDED, false),
      highContrastTelegraphs = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
    )

  fun saveComfortSettings(settings: ComfortSettings) {
    prefs.edit()
      .putBoolean(KEY_MASTER_AUDIO, settings.masterAudio)
      .putBoolean(KEY_MUSIC_ENABLED, settings.musicEnabled)
      .putBoolean(KEY_SFX_ENABLED, settings.sfxEnabled)
      .putBoolean(KEY_HAPTICS_ENABLED, settings.hapticsEnabled)
      .putBoolean(KEY_SHOW_PADS, settings.showOnScreenPads)
      .putBoolean(KEY_REDUCED_SHAKE, settings.reducedShake)
      .putBoolean(KEY_REDUCED_FLASH, settings.reducedFlash)
      .putBoolean(KEY_LEFT_HANDED, settings.leftHandedControls)
      .putBoolean(KEY_HIGH_CONTRAST, settings.highContrastTelegraphs)
      .apply()
  }

  fun hasSeenStoryIntro(): Boolean = prefs.getBoolean(KEY_STORY_SEEN, false)

  fun markStoryIntroSeen() {
    prefs.edit().putBoolean(KEY_STORY_SEEN, true).apply()
  }

  private fun encodeDailyMissions(missions: List<DailyMission>): String =
    missions.joinToString(";") { m -> "${m.type.name}|${m.target}|${m.progress}|${if (m.claimed) 1 else 0}" }

  private fun decodeDailyMissions(
    dateKey: String,
    raw: String,
    bonusClaimed: Boolean,
  ): DailyMissionState {
    if (dateKey.isBlank() || raw.isBlank()) return DailyMissionState()
    val parsed =
      raw.split(";").mapNotNull { entry ->
        val parts = entry.split("|")
        if (parts.size != 4) return@mapNotNull null
        val type = DailyMissionType.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
        val target = parts[1].toIntOrNull() ?: return@mapNotNull null
        val progress = parts[2].toIntOrNull() ?: 0
        val claimed = parts[3] == "1"
        DailyMission(type = type, target = target, progress = progress, claimed = claimed)
      }
    return DailyMissionState(dateKey = dateKey, missions = parsed, bonusClaimed = bonusClaimed)
  }

  companion object {
    private const val PREFS_NAME = "vesper_drift_progress_v2"
    private const val KEY_BEST_METERS = "best_meters"
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_TOTAL_RUNS = "total_runs"
    private const val KEY_TOTAL_SHATTERS = "total_shatters"
    private const val KEY_ASTRAL_SHARDS = "astral_shards"
    private const val KEY_MASTERIES = "unlocked_masteries"
    private const val KEY_PURCHASED_ASPECTS = "purchased_aspects"
    private const val KEY_ASPECT = "selected_aspect"
    private const val KEY_MAP = "selected_map"
    private const val KEY_DAILY_DATE = "daily_date"
    private const val KEY_DAILY_DATA = "daily_data"
    private const val KEY_DAILY_BONUS = "daily_bonus"
    private const val KEY_MASTER_AUDIO = "master_audio"
    private const val KEY_MUSIC_ENABLED = "music_enabled"
    private const val KEY_SFX_ENABLED = "sfx_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_SHOW_PADS = "show_pads"
    private const val KEY_REDUCED_SHAKE = "reduced_shake"
    private const val KEY_REDUCED_FLASH = "reduced_flash"
    private const val KEY_LEFT_HANDED = "left_handed"
    private const val KEY_HIGH_CONTRAST = "high_contrast"
    private const val KEY_STORY_SEEN = "story_intro_seen"
  }
}
