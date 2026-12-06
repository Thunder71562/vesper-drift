package com.example.game

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.HapticsController
import com.example.game.audio.ProceduralAudioEngine
import com.example.game.data.DailyMissionManager
import com.example.game.data.ProgressRepository
import com.example.game.engine.GameEngine
import com.example.game.model.AspectSkin
import com.example.game.model.ComfortSettings
import com.example.game.model.DailyMissionType
import com.example.game.model.GameMap
import com.example.game.model.GamePhase
import com.example.game.model.MasteryId
import com.example.game.model.PlayerProgress
import com.example.game.model.RunSummary
import com.example.game.model.ShiftForm
import com.example.game.model.SoundEvent
import com.example.game.ui.ActiveModal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.max

data class VesperUiState(
  val showSplash: Boolean = true,
  val showStoryPrologue: Boolean = false,
  val phase: GamePhase = GamePhase.TITLE,
  val progress: PlayerProgress = PlayerProgress(),
  val comfort: ComfortSettings = ComfortSettings(),
  val activeModal: ActiveModal = ActiveModal.NONE,
  val lastSummary: RunSummary? = null,
)

class VesperViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ProgressRepository(application)
  val audioEngine = ProceduralAudioEngine()
  private val haptics = HapticsController(application)

  private val _uiState =
    MutableStateFlow(
      VesperUiState(
        showSplash = true,
        showStoryPrologue = !repository.hasSeenStoryIntro(),
        progress = repository.loadProgress(),
        comfort = repository.loadComfortSettings(),
      )
    )
  val uiState: StateFlow<VesperUiState> = _uiState.asStateFlow()

  val engine: GameEngine =
    GameEngine(
      onSound = { event ->
        audioEngine.playEvent(event)
        haptics.onGameEvent(event)
      },
      onRunFinished = { summary -> handleRunFinished(summary) },
      onMasteryUnlockedLive = { mastery -> handleLiveMastery(mastery) },
    )

  init {
    val initial = _uiState.value
    engine.knownProgress = initial.progress
    engine.activeAspect = initial.progress.selectedAspect
    engine.previewMap(initial.progress.selectedMap)
    audioEngine.updateComfortSettings(initial.comfort)
    haptics.enabled = initial.comfort.hapticsEnabled
    audioEngine.start()
  }

  fun dismissSplash() {
    if (_uiState.value.showStoryPrologue) {
      repository.markStoryIntroSeen()
    }
    _uiState.update { it.copy(showSplash = false, showStoryPrologue = false) }
  }

  fun replayStoryIntro() {
    _uiState.update { it.copy(showSplash = true, showStoryPrologue = true, activeModal = ActiveModal.NONE) }
  }

  fun toggleMasterAudio() {
    val cur = _uiState.value.comfort
    updateComfort(cur.copy(masterAudio = !cur.masterAudio))
  }

  fun selectMap(map: GameMap) {
    val updated = _uiState.value.progress.copy(selectedMap = map)
    repository.saveProgress(updated)
    engine.knownProgress = updated
    engine.previewMap(map)
    _uiState.update { it.copy(progress = updated) }
  }

  fun startNewRun() {
    val ensuredMissions = DailyMissionManager.ensureForDate(_uiState.value.progress.dailyMissions)
    val progress = _uiState.value.progress.copy(dailyMissions = ensuredMissions)
    repository.saveProgress(progress)
    engine.knownProgress = progress
    engine.activeAspect = progress.selectedAspect
    engine.startNewRun(map = progress.selectedMap)
    _uiState.update {
      it.copy(
        phase = GamePhase.PLAYING,
        progress = progress,
        activeModal = ActiveModal.NONE,
        lastSummary = null,
      )
    }
  }

  fun pauseGame() {
    engine.pauseGame()
    _uiState.update { it.copy(phase = engine.phase) }
  }

  fun resumeGame() {
    engine.resumeGame()
    _uiState.update { it.copy(phase = engine.phase, activeModal = ActiveModal.NONE) }
  }

  fun returnToTitle() {
    engine.returnToTitle()
    _uiState.update {
      it.copy(
        phase = GamePhase.TITLE,
        activeModal = ActiveModal.NONE,
        lastSummary = null,
      )
    }
  }

  fun onLeapDown() = engine.onLeapPressed()

  fun onLeapUp() = engine.onLeapReleased()

  fun onShiftForm(form: ShiftForm) = engine.shiftForm(form)

  fun onTriggerOverdrive() {
    engine.triggerOverdrive()
  }

  fun onSwipeVisual(sx: Float, sy: Float, ex: Float, ey: Float, color: Color, label: String) {
    engine.registerSwipeTrail(sx, sy, ex, ey, color, label)
  }

  fun openModal(modal: ActiveModal) {
    val ensuredMissions = DailyMissionManager.ensureForDate(_uiState.value.progress.dailyMissions)
    val updatedProgress = _uiState.value.progress.copy(dailyMissions = ensuredMissions)
    _uiState.update { it.copy(activeModal = modal, progress = updatedProgress) }
  }

  fun closeModal() {
    _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
  }

  fun selectAspect(aspect: AspectSkin) {
    val cur = _uiState.value.progress
    if (!cur.isAspectUnlocked(aspect)) return
    val updated = cur.copy(selectedAspect = aspect)
    repository.saveProgress(updated)
    engine.knownProgress = updated
    engine.activeAspect = aspect
    _uiState.update { it.copy(progress = updated) }
  }

  fun purchaseAspect(aspect: AspectSkin) {
    val cur = _uiState.value.progress
    if (cur.isAspectUnlocked(aspect) || cur.astralShards < aspect.shardCost) return
    val updated =
      cur.copy(
        astralShards = cur.astralShards - aspect.shardCost,
        purchasedAspects = cur.purchasedAspects + aspect,
        selectedAspect = aspect,
      )
    repository.saveProgress(updated)
    engine.knownProgress = updated
    engine.activeAspect = aspect
    audioEngine.playEvent(SoundEvent.SparkRestored)
    haptics.onGameEvent(SoundEvent.SparkRestored)
    _uiState.update { it.copy(progress = updated) }
  }

  fun claimMission(type: DailyMissionType) {
    val cur = _uiState.value.progress
    val (nextMissions, awarded) = DailyMissionManager.claimMission(cur.dailyMissions, type)
    if (awarded <= 0) return
    val updated = cur.copy(astralShards = cur.astralShards + awarded, dailyMissions = nextMissions)
    repository.saveProgress(updated)
    engine.knownProgress = updated
    audioEngine.playEvent(SoundEvent.PrismRing)
    haptics.onGameEvent(SoundEvent.Clutch)
    _uiState.update { it.copy(progress = updated) }
  }

  fun claimDailyBonus() {
    val cur = _uiState.value.progress
    val (nextMissions, awarded) = DailyMissionManager.claimDailyBonus(cur.dailyMissions)
    if (awarded <= 0) return
    val updated = cur.copy(astralShards = cur.astralShards + awarded, dailyMissions = nextMissions)
    repository.saveProgress(updated)
    engine.knownProgress = updated
    audioEngine.playEvent(SoundEvent.OverdriveStart)
    haptics.onGameEvent(SoundEvent.OverdriveStart)
    _uiState.update { it.copy(progress = updated) }
  }

  fun claimAllMissions() {
    val cur = _uiState.value.progress
    val (nextMissions, awarded) = DailyMissionManager.claimAllAvailable(cur.dailyMissions)
    if (awarded <= 0) return
    val updated = cur.copy(astralShards = cur.astralShards + awarded, dailyMissions = nextMissions)
    repository.saveProgress(updated)
    engine.knownProgress = updated
    audioEngine.playEvent(SoundEvent.OverdriveStart)
    haptics.onGameEvent(SoundEvent.OverdriveStart)
    _uiState.update { it.copy(progress = updated) }
  }

  fun updateComfort(settings: ComfortSettings) {
    repository.saveComfortSettings(settings)
    audioEngine.updateComfortSettings(settings)
    haptics.enabled = settings.hapticsEnabled
    _uiState.update { it.copy(comfort = settings) }
  }

  fun tickSimulation(dt: Float) {
    engine.update(dt)
    audioEngine.updateMusicalContext(
      biome = engine.currentBiome,
      flowMultiplier = engine.flowMultiplier,
      speedMps = engine.speedMps,
      activeRun = engine.phase == GamePhase.PLAYING,
      gliding = engine.phase == GamePhase.PLAYING && engine.currentForm == ShiftForm.ZEPHYR && !engine.isGrounded,
    )
    if (engine.phase != _uiState.value.phase) {
      _uiState.update { it.copy(phase = engine.phase, lastSummary = engine.lastRunSummary) }
    }
  }

  fun onAppPaused() {
    if (engine.phase == GamePhase.PLAYING) pauseGame()
    audioEngine.stop()
  }

  fun onAppResumed() {
    audioEngine.start()
  }

  private fun handleLiveMastery(mastery: MasteryId) {
    val cur = _uiState.value.progress
    if (mastery !in cur.unlockedMasteries) {
      val updated = cur.copy(unlockedMasteries = cur.unlockedMasteries + mastery)
      repository.saveProgress(updated)
      engine.knownProgress = updated
      _uiState.update { it.copy(progress = updated) }
    }
  }

  private fun handleRunFinished(summary: RunSummary) {
    val cur = _uiState.value.progress
    val updatedMissions = DailyMissionManager.applyRunSummary(cur.dailyMissions, summary)
    val updated =
      cur.copy(
        bestMeters = max(cur.bestMeters, summary.meters),
        bestScore = max(cur.bestScore, summary.score),
        totalRuns = cur.totalRuns + 1,
        totalShatters = cur.totalShatters + summary.shatters,
        unlockedMasteries = cur.unlockedMasteries + summary.newlyUnlockedMasteries,
        dailyMissions = updatedMissions,
      )
    repository.saveProgress(updated)
    engine.knownProgress = updated
    _uiState.update {
      it.copy(
        phase = GamePhase.RUN_OVER,
        progress = updated,
        lastSummary = summary,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.stop()
  }
}
