package com.example.game.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.VesperViewModel
import com.example.game.model.GamePhase
import com.example.game.model.ShiftForm
import com.example.game.render.GameCanvas

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun VesperDriftApp(viewModel: VesperViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var frameTick by remember { mutableLongStateOf(0L) }
  var showExitDialog by remember { mutableStateOf(false) }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nowNanos ->
        if (lastNanos != 0L) {
          val dt = (nowNanos - lastNanos) / 1_000_000_000f
          viewModel.tickSimulation(dt)
          frameTick++
        }
        lastNanos = nowNanos
      }
    }
  }

  LaunchedEffect(uiState.showSplash, uiState.phase) {
    try {
      focusRequester.requestFocus()
    } catch (_: Throwable) {
    }
  }

  BackHandler(enabled = true) {
    when {
      showExitDialog -> showExitDialog = false
      uiState.showSplash -> viewModel.dismissSplash()
      uiState.activeModal != ActiveModal.NONE -> viewModel.closeModal()
      uiState.phase == GamePhase.PLAYING -> {
        viewModel.pauseGame()
        showExitDialog = true
      }
      else -> showExitDialog = true
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .focusRequester(focusRequester)
        .focusable()
        .onPreviewKeyEvent { event ->
          if (uiState.showSplash) {
            if (event.type == KeyEventType.KeyDown) {
              viewModel.dismissSplash()
              return@onPreviewKeyEvent true
            }
            return@onPreviewKeyEvent false
          }

          if (event.type == KeyEventType.KeyDown) {
            when (event.key) {
              Key.Spacebar, Key.W, Key.DirectionUp -> {
                when (uiState.phase) {
                  GamePhase.TITLE, GamePhase.RUN_OVER -> viewModel.startNewRun()
                  GamePhase.PLAYING -> viewModel.onLeapDown()
                  GamePhase.PAUSED -> viewModel.resumeGame()
                }
                true
              }
              Key.One, Key.A, Key.DirectionLeft -> {
                viewModel.onShiftForm(ShiftForm.STRIDER)
                true
              }
              Key.Two, Key.E, Key.ShiftLeft, Key.ShiftRight -> {
                viewModel.onShiftForm(ShiftForm.ZEPHYR)
                true
              }
              Key.Three, Key.S, Key.D, Key.DirectionDown -> {
                viewModel.onShiftForm(ShiftForm.BASTION)
                true
              }
              Key.F, Key.Q -> {
                viewModel.onTriggerOverdrive()
                true
              }
              Key.P, Key.Escape -> {
                if (uiState.phase == GamePhase.PLAYING) viewModel.pauseGame()
                else if (uiState.phase == GamePhase.PAUSED) viewModel.resumeGame()
                true
              }
              Key.R -> {
                if (uiState.phase == GamePhase.PLAYING || uiState.phase == GamePhase.PAUSED || uiState.phase == GamePhase.RUN_OVER) {
                  viewModel.startNewRun()
                  true
                } else {
                  false
                }
              }
              else -> false
            }
          } else if (event.type == KeyEventType.KeyUp) {
            when (event.key) {
              Key.Spacebar, Key.W, Key.DirectionUp -> {
                viewModel.onLeapUp()
                true
              }
              else -> false
            }
          } else {
            false
          }
        }
  ) {
    GameCanvas(
      engine = viewModel.engine,
      frameTick = frameTick,
      comfort = uiState.comfort,
    )

    when (uiState.phase) {
      GamePhase.TITLE -> {
        TitleScreenOverlay(
          progress = uiState.progress,
          comfort = uiState.comfort,
          onPlay = viewModel::startNewRun,
          onSelectMap = viewModel::selectMap,
          onOpenMissions = { viewModel.openModal(ActiveModal.MISSIONS) },
          onOpenAspects = { viewModel.openModal(ActiveModal.ASPECTS) },
          onOpenMastery = { viewModel.openModal(ActiveModal.MASTERY) },
          onOpenComfort = { viewModel.openModal(ActiveModal.COMFORT) },
          onToggleAudio = viewModel::toggleMasterAudio,
          onReplayStory = viewModel::replayStoryIntro,
        )
      }
      GamePhase.PLAYING -> {
        GameHudAndControls(
          engine = viewModel.engine,
          frameTick = frameTick,
          progress = uiState.progress,
          comfort = uiState.comfort,
          onLeapDown = viewModel::onLeapDown,
          onLeapUp = viewModel::onLeapUp,
          onShiftForm = viewModel::onShiftForm,
          onTriggerOverdrive = viewModel::onTriggerOverdrive,
          onSwipeVisual = viewModel::onSwipeVisual,
          onPauseClick = viewModel::pauseGame,
        )
      }
      GamePhase.PAUSED -> {
        GameHudAndControls(
          engine = viewModel.engine,
          frameTick = frameTick,
          progress = uiState.progress,
          comfort = uiState.comfort,
          onLeapDown = {},
          onLeapUp = {},
          onShiftForm = {},
          onTriggerOverdrive = {},
          onSwipeVisual = { _, _, _, _, _, _ -> },
          onPauseClick = viewModel::resumeGame,
        )
        PauseOverlay(
          onResume = viewModel::resumeGame,
          onRestart = viewModel::startNewRun,
          onComfort = { viewModel.openModal(ActiveModal.COMFORT) },
          onTitle = viewModel::returnToTitle,
        )
      }
      GamePhase.RUN_OVER -> {
        uiState.lastSummary?.let { summary ->
          RunSummaryOverlay(
            summary = summary,
            progress = uiState.progress,
            onRunAgain = viewModel::startNewRun,
            onOpenMissions = { viewModel.openModal(ActiveModal.MISSIONS) },
            onTitle = viewModel::returnToTitle,
          )
        }
      }
    }

    ModalPanelOverlay(
      modal = uiState.activeModal,
      progress = uiState.progress,
      comfort = uiState.comfort,
      onSelectAspect = viewModel::selectAspect,
      onPurchaseAspect = viewModel::purchaseAspect,
      onClaimMission = viewModel::claimMission,
      onClaimDailyBonus = viewModel::claimDailyBonus,
      onClaimAllMissions = viewModel::claimAllMissions,
      onUpdateComfort = viewModel::updateComfort,
      onClose = viewModel::closeModal,
    )

    if (showExitDialog) {
      ExitConfirmationOverlay(
        onStay = { showExitDialog = false },
        onConfirmExit = {
          showExitDialog = false
          viewModel.onAppPaused()
          context.findActivity()?.finish()
        },
      )
    }

    if (uiState.showSplash) {
      StarforgeIntroSplash(
        includeStoryPrologue = uiState.showStoryPrologue,
        onFinished = viewModel::dismissSplash,
      )
    }
  }
}
