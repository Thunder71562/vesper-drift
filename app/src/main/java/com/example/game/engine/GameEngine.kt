package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.AfterimageGhost
import com.example.game.model.AspectSkin
import com.example.game.model.Biome
import com.example.game.model.FloatingCallout
import com.example.game.model.GameMap
import com.example.game.model.GamePhase
import com.example.game.model.GroundKind
import com.example.game.model.GroundSegment
import com.example.game.model.LuminaMote
import com.example.game.model.MasteryId
import com.example.game.model.ObstacleKind
import com.example.game.model.Particle
import com.example.game.model.PlayerProgress
import com.example.game.model.RunSummary
import com.example.game.model.ScarfNode
import com.example.game.model.ShiftForm
import com.example.game.model.ShockwaveRing
import com.example.game.model.ShootingStar
import com.example.game.model.SoundEvent
import com.example.game.model.SwipeTrail
import com.example.game.model.UpperPlatform
import com.example.game.model.WorldObstacle
import com.example.game.model.WorldPrompt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
  private val onSound: (SoundEvent) -> Unit = {},
  private val onRunFinished: (RunSummary) -> Unit = {},
  private val onMasteryUnlockedLive: (MasteryId) -> Unit = {},
) {
  private val levelGenerator = LevelGenerator()
  private val rng = Random(42L)

  var phase: GamePhase = GamePhase.TITLE
    private set

  var activeMap: GameMap = GameMap.MERIDIAN_EXPANSE
    private set

  // Player kinematics
  var playerX: Float = 0f
    private set
  var playerY: Float = 0f
    private set
  var velocityX: Float = BASE_SPEED
    private set
  var velocityY: Float = 0f
    private set
  var currentForm: ShiftForm = ShiftForm.STRIDER
    private set
  var isGrounded: Boolean = true
    private set
  var runAnimPhase: Float = 0f
    private set
  var bastionRollAngle: Float = 0f
    private set
  var squashX: Float = 1f
    private set
  var squashY: Float = 1f
    private set

  // Dedicated procedural luminous particle & slipstream trail engine
  val particleEngine = ProceduralParticleEngine()

  // Input polish timers
  private var coyoteTimer: Float = 0f
  private var jumpBufferTimer: Float = 0f
  private var jumpHeld: Boolean = false
  private var zephyrFlapAvailable: Boolean = true
  private var bastionSlamming: Boolean = false
  private var timeSinceLastShift: Float = 99f

  // Momentum, Flow, Radiant Overdrive & Survival
  var speedBoost: Float = 0f
    private set
  var flowMeter: Float = 0f
    private set
  var flowMultiplier: Int = 1
    private set
  var overdriveCharge: Float = 0f // 0..1
    private set
  var overdriveTimer: Float = 0f // >0 when active
    private set
  var overdriveCount: Int = 0
    private set
  var sparks: Int = MAX_SPARKS
    private set
  var invulnTimer: Float = 0f
    private set
  var umbraThreat: Float = 0.08f
    private set
  private var flowEventsTowardSpark: Int = 0

  val isOverdriveActive: Boolean
    get() = overdriveTimer > 0f

  val isOverdriveReady: Boolean
    get() = overdriveCharge >= 0.999f && overdriveTimer <= 0f

  // Scoring & stats
  var score: Int = 0
    private set
  var elapsedSeconds: Float = 0f
    private set
  var worldTime: Float = 0f
    private set
  var peakSpeedMps: Float = 0f
    private set
  var shatters: Int = 0
    private set
  var ringsThreaded: Int = 0
    private set
  var clutchShifts: Int = 0
    private set
  var motesCollected: Int = 0
    private set
  var shiftCount: Int = 0
    private set
  var springPadsUsed: Int = 0
    private set
  var stumbles: Int = 0
    private set
  var maxFlowMultiplier: Int = 1
    private set
  private var moteComboCount: Int = 0
  private var moteComboTimer: Float = 0f
  private val notifiedDailyMissions = HashSet<com.example.game.model.DailyMissionType>()

  // Biome & banners
  var currentBiome: Biome = Biome.AMBER_REEDLANDS
    private set
  var previousBiome: Biome = Biome.AMBER_REEDLANDS
    private set
  var biomeBlend: Float = 1f
    private set
  var bannerTitle: String = Biome.AMBER_REEDLANDS.title
    private set
  var bannerSubtitle: String = Biome.AMBER_REEDLANDS.subtitle
    private set
  var bannerTimer: Float = 0f
    private set

  // Camera & Juice
  var cameraY: Float = 0f
    private set
  var shakeIntensity: Float = 0f
    private set
  var screenFlashAlpha: Float = 0f
    private set
  var screenFlashColor: Color = Color.White
    private set
  private var hitStopTimer: Float = 0f
  private var afterimageCooldown: Float = 0f
  private var meteorCooldown: Float = 2.4f

  // Selected visual aspect & progress
  var activeAspect: AspectSkin = AspectSkin.CRIMSON_SILK
  var knownProgress: PlayerProgress = PlayerProgress()
  private val runUnlockedMasteries = LinkedHashSet<MasteryId>()

  // World entities
  val grounds = mutableListOf<GroundSegment>()
  val platforms = mutableListOf<UpperPlatform>()
  val obstacles = mutableListOf<WorldObstacle>()
  val motes = mutableListOf<LuminaMote>()
  val prompts = mutableListOf<WorldPrompt>()
  val callouts = mutableListOf<FloatingCallout>()
  val particles = mutableListOf<Particle>()
  val shockwaves = mutableListOf<ShockwaveRing>()
  val afterimages = mutableListOf<AfterimageGhost>()
  val swipeTrails = mutableListOf<SwipeTrail>()
  val shootingStars = mutableListOf<ShootingStar>()
  val scarfNodes = MutableList(SCARF_SEGMENTS) { ScarfNode(-it * 8f, -34f) }

  var lastRunSummary: RunSummary? = null
    private set

  init {
    setupTitlePreview(GameMap.MERIDIAN_EXPANSE)
  }

  val meters: Float
    get() = max(0f, playerX / LevelGenerator.UNITS_PER_METER)

  val speedMps: Float
    get() = velocityX / LevelGenerator.UNITS_PER_METER

  fun previewMap(map: GameMap) {
    if (phase == GamePhase.TITLE && activeMap != map) {
      setupTitlePreview(map)
    } else {
      activeMap = map
    }
  }

  fun setupTitlePreview(map: GameMap = activeMap) {
    activeMap = map
    phase = GamePhase.TITLE
    resetWorldState(map = map, seed = 104729L, showHints = false)
    velocityX = 290f
  }

  fun startNewRun(map: GameMap = activeMap, seed: Long = System.currentTimeMillis()) {
    activeMap = map
    resetWorldState(map = map, seed = seed, showHints = knownProgress.bestMeters < 260)
    phase = GamePhase.PLAYING
    val startBiome = Biome.forMapAndMeters(map, 0f)
    bannerTitle = startBiome.title
    bannerSubtitle = startBiome.subtitle
    bannerTimer = 2.8f
    spawnShockwave(playerX, playerY - 26f, activeAspect.auraTint, 110f)
    onSound(SoundEvent.Shift(ShiftForm.STRIDER))
  }

  fun pauseGame() {
    if (phase == GamePhase.PLAYING) phase = GamePhase.PAUSED
  }

  fun resumeGame() {
    if (phase == GamePhase.PAUSED) phase = GamePhase.PLAYING
  }

  fun returnToTitle() {
    setupTitlePreview(activeMap)
  }

  fun registerSwipeTrail(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    color: Color,
    label: String = "",
  ) {
    if (swipeTrails.size > 6) swipeTrails.removeAt(0)
    swipeTrails += SwipeTrail(startX, startY, endX, endY, color, label = label)
  }

  private fun resetWorldState(map: GameMap, seed: Long, showHints: Boolean) {
    levelGenerator.reset(map = map, seed = seed)
    grounds.clear()
    platforms.clear()
    obstacles.clear()
    motes.clear()
    prompts.clear()
    callouts.clear()
    particles.clear()
    particleEngine.reset()
    shockwaves.clear()
    afterimages.clear()
    swipeTrails.clear()
    shootingStars.clear()
    runUnlockedMasteries.clear()

    playerX = 0f
    playerY = 0f
    velocityX = BASE_SPEED
    velocityY = 0f
    currentForm = ShiftForm.STRIDER
    isGrounded = true
    runAnimPhase = 0f
    bastionRollAngle = 0f
    squashX = 1f
    squashY = 1f
    coyoteTimer = COYOTE_TIME
    jumpBufferTimer = 0f
    jumpHeld = false
    zephyrFlapAvailable = true
    bastionSlamming = false
    timeSinceLastShift = 99f

    speedBoost = 0f
    flowMeter = 0f
    flowMultiplier = 1
    overdriveCharge = 0f
    overdriveTimer = 0f
    overdriveCount = 0
    sparks = MAX_SPARKS
    invulnTimer = 0f
    umbraThreat = 0.08f
    flowEventsTowardSpark = 0

    score = 0
    elapsedSeconds = 0f
    peakSpeedMps = BASE_SPEED / LevelGenerator.UNITS_PER_METER
    shatters = 0
    ringsThreaded = 0
    clutchShifts = 0
    motesCollected = 0
    shiftCount = 0
    springPadsUsed = 0
    stumbles = 0
    maxFlowMultiplier = 1
    moteComboCount = 0
    moteComboTimer = 0f
    notifiedDailyMissions.clear()

    val initialBiome = Biome.forMapAndMeters(map, 0f)
    currentBiome = initialBiome
    previousBiome = initialBiome
    biomeBlend = 1f
    bannerTimer = 0f
    cameraY = 0f
    shakeIntensity = 0f
    screenFlashAlpha = 0f
    hitStopTimer = 0f
    afterimageCooldown = 0f
    lastRunSummary = null

    for (i in scarfNodes.indices) {
      scarfNodes[i].x = -i * 9f
      scarfNodes[i].y = -34f
    }

    levelGenerator.populateInitialTrack(grounds, platforms, obstacles, motes, prompts, showHints)
    if (!showHints) prompts.clear()
  }

  // --- PLAYER INPUT ACTIONS (Chrome Dino Tap-to-Jump + Tactical Shapeshifting) ---

  fun onLeapPressed() {
    if (phase != GamePhase.PLAYING) return
    jumpHeld = true

    if (currentForm == ShiftForm.BASTION) {
      shiftForm(ShiftForm.STRIDER, quiet = true)
    }

    if (currentForm == ShiftForm.ZEPHYR && !isGrounded) {
      if (zephyrFlapAvailable) {
        velocityY = ZEPHYR_FLAP_VELOCITY
        zephyrFlapAvailable = false
        squashX = 0.85f
        squashY = 1.2f
        spawnBurst(playerX, playerY - 22f, ShiftForm.ZEPHYR.glowColor, 10, 140f)
        onSound(SoundEvent.Leap)
      }
      return
    }

    jumpBufferTimer = JUMP_BUFFER_TIME
    tryExecuteBufferedJump()
  }

  fun onLeapReleased() {
    jumpHeld = false
    if (phase != GamePhase.PLAYING) return
    if (velocityY < -220f && currentForm != ShiftForm.ZEPHYR) {
      velocityY *= 0.56f
    }
  }

  fun triggerOverdrive(): Boolean {
    if (phase != GamePhase.PLAYING || !isOverdriveReady) return false
    overdriveCharge = 0f
    overdriveTimer = OVERDRIVE_DURATION
    overdriveCount++
    speedBoost = max(speedBoost, 195f)
    umbraThreat = 0.04f
    shakeIntensity = max(shakeIntensity, 12f)
    triggerFlash(Color(0xFFFFE599), 0.30f)
    spawnShockwave(playerX, playerY - 26f, Color(0xFFFFD166), 210f)
    spawnShockwave(playerX, playerY - 26f, Color(0xFF56F0FF), 160f)
    spawnBurst(playerX, playerY - 26f, Color(0xFFFFE599), 26, 280f)
    addCallout(playerX, playerY - 96f, "RADIANT OVERDRIVE!", Color(0xFFFFE599))
    onSound(SoundEvent.OverdriveStart)
    return true
  }

  fun shiftForm(target: ShiftForm, quiet: Boolean = false) {
    if (phase != GamePhase.PLAYING) return
    if (currentForm == target) {
      if (target == ShiftForm.ZEPHYR && !isGrounded && zephyrFlapAvailable) {
        velocityY = min(velocityY, ZEPHYR_FLAP_VELOCITY * 0.88f)
        zephyrFlapAvailable = false
        spawnBurst(playerX, playerY - 20f, target.glowColor, 8, 120f)
        onSound(SoundEvent.Leap)
      }
      return
    }

    val prevForm = currentForm
    currentForm = target
    shiftCount++
    timeSinceLastShift = 0f

    // Crisp velocity & impact feedback on every successful shapeshift
    squashX = 1.32f
    squashY = 0.74f
    speedBoost = min(260f, max(speedBoost, 52f))
    shakeIntensity = max(shakeIntensity, 4.5f)
    triggerFlash(target.glowColor, 0.11f)

    // Trigger full procedural luminous sparks, star flares, speed lines & slipstream trail surge
    particleEngine.onShapeshift(
      x = playerX,
      y = playerY,
      prevForm = prevForm,
      targetForm = target,
      velocityX = velocityX,
      velocityY = velocityY,
      aspectAuraTint = activeAspect.auraTint,
    )

    // Dual-layer morph shockwave rings + echo afterimage
    spawnShockwave(playerX, playerY - target.height * 0.5f, target.glowColor, 96f)
    spawnShockwave(playerX, playerY - target.height * 0.5f, Color.White, 58f)
    afterimages += AfterimageGhost(playerX, playerY, prevForm, prevForm.glowColor, age = 0f)

    when (target) {
      ShiftForm.ZEPHYR -> {
        bastionSlamming = false
        if (!isGrounded && velocityY > 55f) {
          velocityY = 55f
        } else if (isGrounded) {
          velocityY = -365f
          isGrounded = false
          coyoteTimer = 0f
        }
      }
      ShiftForm.BASTION -> {
        if (!isGrounded) {
          bastionSlamming = true
          velocityY = max(velocityY, BASTION_SLAM_VELOCITY)
        }
      }
      ShiftForm.STRIDER -> {
        bastionSlamming = false
        if (!isGrounded && velocityY > 0f && prevForm == ShiftForm.ZEPHYR) {
          velocityY = max(velocityY, 160f)
        }
      }
    }

    if (!quiet) {
      onSound(SoundEvent.Shift(target))
    }
  }

  private fun tryExecuteBufferedJump() {
    if (jumpBufferTimer > 0f && (isGrounded || coyoteTimer > 0f)) {
      velocityY = STRIDER_JUMP_VELOCITY
      isGrounded = false
      coyoteTimer = 0f
      jumpBufferTimer = 0f
      zephyrFlapAvailable = true
      bastionSlamming = false
      squashX = 0.78f
      squashY = 1.28f
      spawnBurst(playerX, playerY, ShiftForm.STRIDER.glowColor, 9, 150f)
      onSound(SoundEvent.Leap)
    }
  }

  // --- SIMULATION TICK ---

  fun update(rawDt: Float) {
    val dt = rawDt.coerceIn(0f, 0.05f)
    if (dt <= 0f) return
    worldTime += dt

    updateShootingStars(dt)

    if (phase == GamePhase.PAUSED) return

    if (phase == GamePhase.TITLE) {
      updateTitleAttract(dt)
      return
    }

    if (phase == GamePhase.RUN_OVER) {
      updateVisualEffects(dt)
      return
    }

    if (hitStopTimer > 0f) {
      hitStopTimer -= dt
      updateVisualEffects(dt * 0.35f)
      return
    }

    elapsedSeconds += dt
    timeSinceLastShift += dt
    if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
    if (bannerTimer > 0f) bannerTimer = max(0f, bannerTimer - dt)
    if (overdriveTimer > 0f) {
      overdriveTimer = max(0f, overdriveTimer - dt)
      umbraThreat = max(0.04f, umbraThreat - dt * 0.25f)
    }
    if (moteComboTimer > 0f) {
      moteComboTimer -= dt
      if (moteComboTimer <= 0f) moteComboCount = 0
    }

    val targetBiome = Biome.forMapAndMeters(activeMap, meters)
    if (targetBiome != currentBiome) {
      previousBiome = currentBiome
      currentBiome = targetBiome
      biomeBlend = 0f
      bannerTitle = targetBiome.title
      bannerSubtitle = targetBiome.subtitle
      bannerTimer = 3.2f
    }
    if (biomeBlend < 1f) {
      biomeBlend = min(1f, biomeBlend + dt * 0.65f)
    }

    val progressionSpeed = min(MAX_BASE_SPEED, BASE_SPEED + meters * 0.22f)
    val flowSpeedBonus = (flowMultiplier - 1) * 24f
    val overdriveBonus = if (isOverdriveActive) 115f else 0f
    val formBonus = if (currentForm == ShiftForm.STRIDER && isGrounded) 16f else 0f
    val targetSpeed = progressionSpeed + flowSpeedBonus + overdriveBonus + formBonus + speedBoost
    velocityX += (targetSpeed - velocityX) * min(1f, dt * 6.5f)
    speedBoost = max(0f, speedBoost - dt * 115f)
    peakSpeedMps = max(peakSpeedMps, speedMps)

    val prevX = playerX
    val prevY = playerY
    playerX += velocityX * dt
    val overdriveScoreMult = if (isOverdriveActive) 2 else 1
    score += ((playerX - prevX) * 0.14f * flowMultiplier * overdriveScoreMult).toInt()

    if (jumpBufferTimer > 0f) jumpBufferTimer = max(0f, jumpBufferTimer - dt)
    if (isGrounded) {
      coyoteTimer = COYOTE_TIME
    } else if (coyoteTimer > 0f) {
      coyoteTimer = max(0f, coyoteTimer - dt)
    }
    tryExecuteBufferedJump()

    val gravity = when {
      currentForm == ShiftForm.ZEPHYR && velocityY >= -40f -> GRAVITY * 0.24f
      currentForm == ShiftForm.BASTION && bastionSlamming -> GRAVITY * 2.25f
      else -> GRAVITY
    }
    velocityY += gravity * dt
    if (currentForm == ShiftForm.ZEPHYR && velocityY > ZEPHYR_MAX_FALL) {
      velocityY = ZEPHYR_MAX_FALL
    }
    playerY += velocityY * dt

    resolveTerrainLanding(prevY)

    if (playerY > CHASM_FAIL_Y) {
      if (isOverdriveActive) {
        // Radiant Overdrive rescues you from a chasm drop once with an astral lift!
        playerY = -40f
        velocityY = -620f
        spawnShockwave(playerX, 0f, Color(0xFFFFE599), 150f)
        onSound(SoundEvent.SpringPad)
      } else {
        finishRun("Claimed by the Abyss")
        return
      }
    }

    resolveObstacles(dt)
    if (phase != GamePhase.PLAYING) return
    resolveMotes(dt)

    val umbraDrift = when {
      isOverdriveActive -> -0.18f
      flowMultiplier >= 3 -> -0.055f
      flowMultiplier == 2 -> -0.025f
      speedBoost > 40f -> -0.04f
      else -> 0.008f
    }
    umbraThreat = (umbraThreat + umbraDrift * dt).coerceIn(0.04f, 1f)
    if (umbraThreat >= 0.99f) {
      finishRun("Overtaken by the Umbra Tide")
      return
    }

    if (flowMultiplier > 1 && !isOverdriveActive) {
      flowMeter -= dt * (0.045f + (flowMultiplier - 1) * 0.015f)
      if (flowMeter < 0f) {
        flowMultiplier = max(1, flowMultiplier - 1)
        flowMeter = if (flowMultiplier > 1) 0.72f else 0f
      }
    }

    runAnimPhase += dt * (velocityX * 0.032f)
    if (currentForm == ShiftForm.BASTION) {
      bastionRollAngle += dt * (velocityX * 0.042f)
    }
    squashX += (1f - squashX) * min(1f, dt * 13f)
    squashY += (1f - squashY) * min(1f, dt * 13f)

    val desiredCamY = (playerY * 0.36f).coerceIn(-120f, 48f)
    cameraY += (desiredCamY - cameraY) * min(1f, dt * 5.8f)

    emitAmbientMotionTrails(dt)
    updateScarfPhysics(dt)
    updateVisualEffects(dt)

    checkLiveMasteries()
    checkLiveDailyMissions()

    levelGenerator.ensureGeneratedAhead(
      playerX = playerX,
      grounds = grounds,
      platforms = platforms,
      obstacles = obstacles,
      motes = motes,
      prompts = prompts,
      showHints = knownProgress.bestMeters < 260,
    )
    pruneBehindCamera()
  }

  private fun updateTitleAttract(dt: Float) {
    playerX += velocityX * dt
    playerY = 0f
    isGrounded = true
    runAnimPhase += dt * (velocityX * 0.028f)
    particleEngine.emitAmbientMotion(
      dt = dt,
      x = playerX,
      y = playerY,
      form = currentForm,
      velocityX = velocityX,
      velocityY = 0f,
      flowMultiplier = 2,
      isOverdrive = false,
      isThrusting = false,
      aspectAuraTint = activeAspect.auraTint,
    )
    updateScarfPhysics(dt)
    updateVisualEffects(dt)

    if (grounds.lastOrNull()?.endX ?: 0f < playerX + 1600f) {
      val start = grounds.lastOrNull()?.endX ?: -400f
      grounds += GroundSegment(
        id = start.toInt(),
        startX = start,
        endX = start + 1200f,
        groundY = 0f,
        kind = GroundKind.SOLID,
      )
    }
    grounds.removeAll { it.endX < playerX - 900f }
  }

  private fun updateShootingStars(dt: Float) {
    meteorCooldown -= dt
    if (meteorCooldown <= 0f && shootingStars.size < 3) {
      meteorCooldown = 2.5f + rng.nextFloat() * 4.0f
      shootingStars += ShootingStar(
        xNorm = 0.25f + rng.nextFloat() * 0.7f,
        yNorm = 0.04f + rng.nextFloat() * 0.28f,
        vxNorm = -(0.28f + rng.nextFloat() * 0.22f),
        vyNorm = 0.12f + rng.nextFloat() * 0.14f,
      )
    }
    val iter = shootingStars.iterator()
    while (iter.hasNext()) {
      val s = iter.next()
      s.age += dt
      s.xNorm += s.vxNorm * dt
      s.yNorm += s.vyNorm * dt
      if (s.age >= s.duration) iter.remove()
    }
  }

  private fun resolveTerrainLanding(prevY: Float) {
    var landed = false
    val halfW = currentForm.halfWidth * 0.68f

    if (velocityY >= 0f) {
      for (plat in platforms) {
        if (playerX + halfW >= plat.startX && playerX - halfW <= plat.endX) {
          if (prevY <= plat.y + 12f && playerY >= plat.y) {
            playerY = plat.y
            onLanded()
            landed = true
            break
          }
        }
      }
    }

    if (!landed) {
      val seg = findGroundAt(playerX)
      if (seg != null) {
        when (seg.kind) {
          GroundKind.SOLID -> {
            if (velocityY >= 0f && prevY <= seg.groundY + 24f && playerY >= seg.groundY) {
              playerY = seg.groundY
              onLanded()
              landed = true
            }
          }
          GroundKind.BRINE_POOL -> {
            val waterY = seg.groundY + 14f
            if (playerY >= waterY) {
              playerY = waterY - 6f
              velocityY = -510f
              isGrounded = false
              zephyrFlapAvailable = true
              spawnBurst(playerX, waterY, Color(0xFF47F3D8), 16, 210f)
              if (!isOverdriveActive) {
                triggerStumble("BRINE BURN!")
              }
            }
          }
          GroundKind.CHASM -> {}
        }
      }
    }

    if (!landed) isGrounded = false
  }

  private fun onLanded() {
    val wasAirborne = !isGrounded
    isGrounded = true
    zephyrFlapAvailable = true
    if (wasAirborne) {
      if (bastionSlamming && currentForm == ShiftForm.BASTION) {
        speedBoost = min(220f, speedBoost + 95f)
        shakeIntensity = max(shakeIntensity, 9f)
        spawnShockwave(playerX, playerY - 6f, ShiftForm.BASTION.glowColor, 105f)
        spawnBurst(playerX, playerY, ShiftForm.BASTION.primaryColor, 16, 230f)
        addCallout(playerX, playerY - 72f, "SLAM BOOST!", ShiftForm.BASTION.primaryColor)
        onSound(SoundEvent.Shift(ShiftForm.BASTION))
      } else {
        squashX = 1.18f
        squashY = 0.84f
        spawnBurst(playerX, playerY, currentBiome.rimLight, 6, 95f)
      }
    }
    bastionSlamming = false
    velocityY = 0f
  }

  private fun resolveObstacles(dt: Float) {
    val pLeft = playerX - currentForm.halfWidth * 0.75f
    val pRight = playerX + currentForm.halfWidth * 0.75f
    val pTop = playerY - currentForm.height + 6f
    val pBottom = playerY - 2f

    for (obs in obstacles) {
      if (obs.shattered) continue

      when (obs.kind) {
        ObstacleKind.LOTUS_SPRING_PAD -> {
          val oLeft = obs.x - obs.width * 0.55f
          val oRight = obs.x + obs.width * 0.55f
          val oTop = obs.y - obs.height - 10f
          if (!obs.triggered && pRight > oLeft && pLeft < oRight && pBottom >= oTop && pTop < obs.y + 8f) {
            obs.triggered = true
            springPadsUsed++
            velocityY = LOTUS_SPRING_VELOCITY
            isGrounded = false
            zephyrFlapAvailable = true
            bastionSlamming = false
            squashX = 0.72f
            squashY = 1.34f
            speedBoost = min(270f, speedBoost + 75f)
            addFlow(0.24f)
            chargeOverdrive(0.10f)
            val pts = 220 * flowMultiplier
            score += pts
            spawnShockwave(obs.x, obs.y - 10f, Color(0xFF4BF2C5), 115f)
            spawnBurst(obs.x, obs.y - 10f, Color(0xFFB8FFF0), 18, 220f)
            addCallout(obs.x, obs.y - 68f, "LOTUS VAULT +$pts", Color(0xFF4BF2C5))
            onSound(SoundEvent.SpringPad)
          }
        }

        ObstacleKind.UPDRAFT_GEYSER -> {
          val oLeft = obs.x - obs.width * 0.5f
          val oRight = obs.x + obs.width * 0.5f
          val oTop = obs.y - obs.height
          if (pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < obs.y) {
            if (currentForm == ShiftForm.ZEPHYR || isOverdriveActive) {
              velocityY = min(velocityY, -540f) - 420f * dt
              velocityY = max(velocityY, -680f)
              isGrounded = false
              zephyrFlapAvailable = true
              if (!obs.triggered) {
                obs.triggered = true
                val clutch = timeSinceLastShift <= CLUTCH_WINDOW
                if (clutch) awardClutch("CLUTCH SOAR!")
                addFlow(0.28f)
                chargeOverdrive(0.10f)
                speedBoost = min(240f, speedBoost + 65f)
                spawnShockwave(playerX, playerY - 24f, ShiftForm.ZEPHYR.glowColor, 90f)
                onSound(SoundEvent.Updraft)
              }
            } else if (!obs.triggered) {
              velocityY = min(velocityY, -300f)
              isGrounded = false
            }
          }
        }

        ObstacleKind.PRISM_RING -> {
          if (obs.triggered) continue
          val oLeft = obs.x - obs.width * 0.85f
          val oRight = obs.x + obs.width * 0.85f
          val oTop = obs.y - obs.height * 0.58f
          val oBottom = obs.y + obs.height * 0.58f
          if (pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < oBottom) {
            obs.triggered = true
            ringsThreaded++
            zephyrFlapAvailable = true
            val pts = 400 * flowMultiplier
            score += pts
            speedBoost = min(280f, speedBoost + 135f)
            umbraThreat = max(0.04f, umbraThreat - 0.14f)
            addFlow(0.45f)
            chargeOverdrive(0.18f)
            registerFlowEvent()
            triggerFlash(ShiftForm.ZEPHYR.glowColor, 0.22f)
            spawnShockwave(obs.x, obs.y, Color(0xFF7DF9FF), 135f)
            spawnBurst(obs.x, obs.y, Color(0xFFA8F7FF), 20, 260f)
            addCallout(obs.x, obs.y - 46f, "PRISM +$pts", Color(0xFF7DF9FF))
            onSound(SoundEvent.PrismRing)
          }
        }

        ObstacleKind.SANCTUARY_GATE -> {
          if (obs.triggered) continue
          if (playerX >= obs.x - 18f) {
            obs.triggered = true
            val pts = 600 * flowMultiplier
            score += pts
            speedBoost = min(260f, speedBoost + 100f)
            umbraThreat = max(0.04f, umbraThreat - 0.20f)
            addFlow(0.55f)
            chargeOverdrive(0.22f)
            registerFlowEvent()
            triggerFlash(currentBiome.accentGlow, 0.24f)
            spawnShockwave(obs.x, obs.y - 90f, currentBiome.accentGlow, 190f)
            spawnBurst(obs.x, obs.y - 90f, currentBiome.rimLight, 26, 280f)
            addCallout(obs.x, obs.y - 125f, "SANCTUARY +$pts", currentBiome.accentGlow)
            onSound(SoundEvent.SanctuaryGate)
          }
        }

        ObstacleKind.AMBER_MONOLITH -> {
          val oLeft = obs.x - obs.width * 0.5f
          val oRight = obs.x + obs.width * 0.5f
          val oTop = obs.y - obs.height
          if (pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < obs.y) {
            if (currentForm == ShiftForm.BASTION || isOverdriveActive) {
              obs.shattered = true
              shatters++
              hitStopTimer = HIT_STOP_DURATION
              shakeIntensity = max(shakeIntensity, 14f)
              val clutch = timeSinceLastShift <= CLUTCH_WINDOW && !isOverdriveActive
              val basePts = if (clutch) 950 else 750
              val pts = basePts * flowMultiplier
              score += pts
              speedBoost = min(280f, speedBoost + 145f)
              umbraThreat = max(0.04f, umbraThreat - 0.16f)
              addFlow(0.52f)
              chargeOverdrive(0.20f)
              registerFlowEvent()
              if (clutch) clutchShifts++
              triggerFlash(ShiftForm.BASTION.primaryColor, 0.26f)
              spawnShockwave(obs.x, obs.y - obs.height * 0.5f, ShiftForm.BASTION.primaryColor, 165f)
              spawnCrystalShatter(obs.x, obs.y - obs.height * 0.5f)
              addCallout(
                obs.x,
                obs.y - obs.height - 16f,
                if (clutch) "CLUTCH SHATTER +$pts" else "SHATTER +$pts",
                ShiftForm.BASTION.primaryColor,
              )
              onSound(SoundEvent.Shatter)
              if (clutch) onSound(SoundEvent.Clutch)
            } else if (!obs.triggered) {
              obs.triggered = true
              triggerStumble("SHIFT TO BASTION!")
            }
          }
        }

        ObstacleKind.VOID_OVERHANG -> {
          val oLeft = obs.x
          val oRight = obs.x + obs.width
          val oTop = obs.y - obs.height * 0.5f
          val oBottom = obs.y + obs.height * 0.5f
          if (pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < oBottom) {
            if (isOverdriveActive) {
              obs.shattered = true
              val pts = 500 * flowMultiplier
              score += pts
              spawnCrystalShatter(obs.x + obs.width * 0.5f, obs.y)
              addCallout(obs.x + obs.width * 0.5f, obs.y - 36f, "RADIANT BREAK +$pts", Color(0xFFFFE599))
              onSound(SoundEvent.Shatter)
            } else if (!obs.triggered) {
              obs.triggered = true
              triggerStumble("ROLL UNDER!")
            }
          } else if (!obs.triggered && playerX > oRight && currentForm == ShiftForm.BASTION && playerY >= obs.y) {
            obs.triggered = true
            val clutch = timeSinceLastShift <= 0.65f
            if (clutch) {
              awardClutch("SLICK ROLL!")
            } else {
              addFlow(0.22f)
              chargeOverdrive(0.08f)
              score += 180 * flowMultiplier
            }
          }
        }

        ObstacleKind.THORN_BARRIER -> {
          val oLeft = obs.x + 8f
          val oRight = obs.x + obs.width - 8f
          val oTop = obs.y - obs.height + 8f
          if (pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < obs.y) {
            if (isOverdriveActive) {
              obs.shattered = true
              val pts = 450 * flowMultiplier
              score += pts
              spawnCrystalShatter(obs.x + obs.width * 0.5f, obs.y - 20f)
              addCallout(obs.x + obs.width * 0.5f, obs.y - 54f, "VAPORIZED +$pts", Color(0xFFFFE599))
              onSound(SoundEvent.Shatter)
            } else if (!obs.triggered) {
              obs.triggered = true
              triggerStumble("THORN GRAZE!")
            }
          }
        }
      }
    }
  }

  private fun resolveMotes(dt: Float) {
    val pCenterY = playerY - currentForm.height * 0.5f
    val magnetPullRadius = if (isOverdriveActive) 220f else if (flowMultiplier >= 3) 96f else 54f
    val pickupRadius = if (isOverdriveActive) 68f else 48f

    for (mote in motes) {
      if (mote.collected) continue
      val dx = playerX - mote.x
      val dy = pCenterY - mote.y
      val distSq = dx * dx + dy * dy

      if (distSq <= pickupRadius * pickupRadius) {
        mote.collected = true
        motesCollected++
        moteComboCount++
        moteComboTimer = 1.6f
        score += 50 * flowMultiplier
        addFlow(0.06f)
        chargeOverdrive(0.032f)
        spawnBurst(mote.x, mote.y, currentBiome.rimLight, 5, 110f)
        onSound(SoundEvent.Mote(moteComboCount))
      } else if (isOverdriveActive && distSq <= magnetPullRadius * magnetPullRadius) {
        // Visually pull motes into Lumen during Overdrive
        val pull = min(1f, dt * 11f)
        val idx = motes.indexOf(mote)
        if (idx >= 0) {
          motes[idx] = mote.copy(x = mote.x + dx * pull, y = mote.y + dy * pull)
        }
      }
    }
  }

  private fun chargeOverdrive(amount: Float) {
    if (isOverdriveActive) return
    val wasReady = isOverdriveReady
    overdriveCharge = min(1f, overdriveCharge + amount)
    if (!wasReady && isOverdriveReady) {
      addCallout(playerX, playerY - 94f, "OVERDRIVE READY!", Color(0xFFFFE599))
      spawnShockwave(playerX, playerY - 26f, Color(0xFFFFE599), 120f)
      onSound(SoundEvent.Clutch)
    }
  }

  private fun awardClutch(label: String) {
    clutchShifts++
    val pts = 250 * flowMultiplier
    score += pts
    speedBoost = min(260f, speedBoost + 75f)
    umbraThreat = max(0.04f, umbraThreat - 0.08f)
    addFlow(0.32f)
    chargeOverdrive(0.14f)
    registerFlowEvent()
    addCallout(playerX, playerY - 82f, "$label +$pts", Color(0xFFFFE599))
    onSound(SoundEvent.Clutch)
  }

  private fun addFlow(amount: Float) {
    flowMeter += amount
    while (flowMeter >= 1f && flowMultiplier < MAX_FLOW_MULTIPLIER) {
      flowMeter -= 1f
      flowMultiplier++
      maxFlowMultiplier = max(maxFlowMultiplier, flowMultiplier)
      addCallout(playerX, playerY - 96f, "SOLAR FLOW x$flowMultiplier!", Color(0xFFFFD166))
      spawnShockwave(playerX, playerY - 28f, Color(0xFFFFD166), 125f)
    }
    if (flowMultiplier == MAX_FLOW_MULTIPLIER) flowMeter = min(1f, flowMeter)
  }

  private fun registerFlowEvent() {
    flowEventsTowardSpark++
    if (flowEventsTowardSpark >= 7 && sparks < MAX_SPARKS) {
      flowEventsTowardSpark = 0
      sparks++
      addCallout(playerX, playerY - 108f, "SPARK RESTORED!", Color(0xFF72F5D9))
      spawnShockwave(playerX, playerY - 28f, Color(0xFF72F5D9), 150f)
      onSound(SoundEvent.SparkRestored)
    }
  }

  private fun triggerStumble(reason: String) {
    if (invulnTimer > 0f || isOverdriveActive) return
    stumbles++
    sparks--
    invulnTimer = INVULN_DURATION
    speedBoost = 0f
    velocityX = max(BASE_SPEED * 0.72f, velocityX * 0.72f)
    flowMultiplier = max(1, flowMultiplier - 1)
    flowMeter = 0f
    umbraThreat = min(1f, umbraThreat + 0.25f)
    shakeIntensity = max(shakeIntensity, 16f)
    triggerFlash(Color(0xFFFF4D6D), 0.32f)
    spawnBurst(playerX, playerY - 26f, Color(0xFFFF5C6C), 18, 240f)
    addCallout(playerX, playerY - 76f, reason, Color(0xFFFF6B7A))
    onSound(SoundEvent.Stumble)

    if (sparks <= 0) {
      finishRun("Lumina Sparks Extinguished")
    }
  }

  private fun finishRun(reason: String) {
    phase = GamePhase.RUN_OVER
    onSound(SoundEvent.RunOver)

    val finalMeters = meters.toInt()
    val newlyUnlocked = evaluateMasteries()
    val summary = RunSummary(
      map = activeMap,
      meters = finalMeters,
      score = score,
      elapsedSeconds = elapsedSeconds,
      peakSpeedMps = peakSpeedMps,
      shatters = shatters,
      ringsThreaded = ringsThreaded,
      clutchShifts = clutchShifts,
      motesCollected = motesCollected,
      shiftCount = shiftCount,
      springPadsUsed = springPadsUsed,
      overdriveCount = overdriveCount,
      maxFlowMultiplier = maxFlowMultiplier,
      reachedBiome = currentBiome,
      isNewBestMeters = finalMeters > knownProgress.bestMeters,
      isNewBestScore = score > knownProgress.bestScore,
      newlyUnlockedMasteries = newlyUnlocked,
      endReason = reason,
    )
    lastRunSummary = summary
    onRunFinished(summary)
  }

  private fun checkLiveDailyMissions() {
    for (mission in knownProgress.dailyMissions.missions) {
      if (mission.isCompleted || mission.type in notifiedDailyMissions) continue
      val runDelta =
        when (mission.type) {
          com.example.game.model.DailyMissionType.SHAPESHIFT_COUNT -> shiftCount
          com.example.game.model.DailyMissionType.TRAVEL_DISTANCE -> meters.toInt()
          com.example.game.model.DailyMissionType.SHATTER_MONOLITHS -> shatters
          com.example.game.model.DailyMissionType.THREAD_RINGS -> ringsThreaded
          com.example.game.model.DailyMissionType.COLLECT_MOTES -> motesCollected
          com.example.game.model.DailyMissionType.CLUTCH_SHIFTS -> clutchShifts
          com.example.game.model.DailyMissionType.LOTUS_VAULTS -> springPadsUsed
          com.example.game.model.DailyMissionType.TRIGGER_OVERDRIVE -> overdriveCount
        }
      if (mission.progress + runDelta >= mission.target) {
        notifiedDailyMissions.add(mission.type)
        bannerTitle = "DAILY MISSION COMPLETE!"
        bannerSubtitle = "${mission.type.title}  •  +${mission.type.rewardShards} ASTRAL SHARDS READY"
        bannerTimer = 2.8f
        onSound(SoundEvent.Clutch)
      }
    }
  }

  private fun checkLiveMasteries() {
    val unlockedNow = evaluateMasteries()
    for (m in unlockedNow) {
      if (runUnlockedMasteries.add(m)) {
        bannerTitle = "MASTERY UNLOCKED: ${m.title.uppercase()}"
        bannerSubtitle = m.description
        bannerTimer = 3.0f
        onMasteryUnlockedLive(m)
      }
    }
  }

  private fun evaluateMasteries(): List<MasteryId> {
    val result = mutableListOf<MasteryId>()
    fun check(id: MasteryId, condition: Boolean) {
      if (condition && id !in knownProgress.unlockedMasteries && id !in runUnlockedMasteries) {
        result += id
      }
    }
    check(MasteryId.FIRST_STRIDE, meters >= 150f)
    check(MasteryId.PRISM_DELVER, meters >= 320f)
    check(MasteryId.MONOLITH_BREAKER, shatters >= 5)
    check(MasteryId.SKY_WEAVER, ringsThreaded >= 6)
    check(MasteryId.CLUTCH_ARTISAN, clutchShifts >= 5)
    check(MasteryId.UNTOUCHED_LIGHT, meters >= 300f && stumbles == 0)
    check(MasteryId.OVERDRIVE_UNLEASHED, overdriveCount >= 1)
    check(MasteryId.CLOUDFALL_VOYAGER, activeMap == GameMap.SAKURA_CLOUDFALL && meters >= 320f)
    check(MasteryId.STARFALL_RUNNER, meters >= 680f)
    check(MasteryId.ZENITH_ASCENDANT, meters >= 1080f)
    return result
  }

  private fun findGroundAt(x: Float): GroundSegment? {
    for (seg in grounds) {
      if (x >= seg.startX && x <= seg.endX) return seg
    }
    return null
  }

  private fun emitAmbientMotionTrails(dt: Float) {
    afterimageCooldown -= dt
    val trailActive =
      speedBoost > 45f || flowMultiplier >= 3 || bastionSlamming || isOverdriveActive || particleEngine.isShiftSurgeActive
    if (trailActive && afterimageCooldown <= 0f) {
      afterimageCooldown = if (isOverdriveActive || particleEngine.isShiftSurgeActive) 0.034f else 0.055f
      afterimages += AfterimageGhost(
        x = playerX,
        y = playerY,
        form = currentForm,
        color = if (isOverdriveActive) Color(0xFFFFE599) else currentForm.glowColor,
        age = 0f,
      )
    }

    particleEngine.emitAmbientMotion(
      dt = dt,
      x = playerX,
      y = playerY,
      form = currentForm,
      velocityX = velocityX,
      velocityY = velocityY,
      flowMultiplier = flowMultiplier,
      isOverdrive = isOverdriveActive,
      isThrusting = false,
      aspectAuraTint = activeAspect.auraTint,
    )
  }

  private fun updateScarfPhysics(dt: Float) {
    val anchorX = playerX - 8f
    val anchorY = when (currentForm) {
      ShiftForm.STRIDER -> playerY - 34f + sin(runAnimPhase * 2f) * 3f
      ShiftForm.ZEPHYR -> playerY - 26f
      ShiftForm.BASTION -> playerY - 20f
    }
    scarfNodes[0].x = anchorX
    scarfNodes[0].y = anchorY

    val segLen = 10.5f
    for (i in 1 until scarfNodes.size) {
      val prev = scarfNodes[i - 1]
      val curr = scarfNodes[i]
      val flutter = sin(worldTime * 14f - i * 0.75f) * (2.6f + i * 0.35f)
      val targetX = prev.x - segLen
      val targetY = prev.y + flutter * 0.35f - velocityY * 0.008f
      val follow = min(1f, dt * 26f)
      curr.x += (targetX - curr.x) * follow
      curr.y += (targetY - curr.y) * follow
    }
  }

  private fun updateVisualEffects(dt: Float) {
    if (shakeIntensity > 0f) shakeIntensity = max(0f, shakeIntensity - dt * 36f)
    if (screenFlashAlpha > 0f) screenFlashAlpha = max(0f, screenFlashAlpha - dt * 1.4f)

    particleEngine.update(dt)

    val pIter = particles.iterator()
    while (pIter.hasNext()) {
      val p = pIter.next()
      p.age += dt
      if (p.age >= p.lifetime) {
        pIter.remove()
      } else {
        p.vy += p.gravity * dt
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.rotation += p.vRot * dt
      }
    }

    val sIter = shockwaves.iterator()
    while (sIter.hasNext()) {
      val s = sIter.next()
      s.age += dt
      if (s.age >= s.duration) sIter.remove()
    }

    for (i in afterimages.indices.reversed()) {
      val g = afterimages[i]
      val nextAge = g.age + dt
      if (nextAge >= g.duration) afterimages.removeAt(i)
      else afterimages[i] = g.copy(age = nextAge)
    }

    val swIter = swipeTrails.iterator()
    while (swIter.hasNext()) {
      val sw = swIter.next()
      sw.age += dt
      if (sw.age >= sw.duration) swIter.remove()
    }

    val cIter = callouts.iterator()
    while (cIter.hasNext()) {
      val c = cIter.next()
      c.age += dt
      if (c.age >= c.duration) cIter.remove()
    }
  }

  private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, speed: Float) {
    particleEngine.emitBurst(x, y, color, count, speed)
  }

  private fun spawnCrystalShatter(x: Float, y: Float) {
    particleEngine.emitCrystalShatter(x, y, velocityX)
  }

  private fun spawnShockwave(x: Float, y: Float, color: Color, maxRadius: Float) {
    shockwaves += ShockwaveRing(x, y, color, maxRadius)
  }

  private fun triggerFlash(color: Color, alpha: Float) {
    screenFlashColor = color
    screenFlashAlpha = max(screenFlashAlpha, alpha)
  }

  private fun addCallout(x: Float, y: Float, text: String, color: Color) {
    callouts += FloatingCallout(x, y, text, color)
  }

  private fun pruneBehindCamera() {
    val cutoff = playerX - 950f
    grounds.removeAll { it.endX < cutoff }
    platforms.removeAll { it.endX < cutoff }
    obstacles.removeAll { it.x + it.width < cutoff }
    motes.removeAll { it.x < cutoff || it.collected }
    prompts.removeAll { it.x < cutoff - 200f }
  }

  companion object {
    const val BASE_SPEED = 395f
    const val MAX_BASE_SPEED = 665f
    const val GRAVITY = 1880f
    const val STRIDER_JUMP_VELOCITY = -715f
    const val LOTUS_SPRING_VELOCITY = -820f
    const val ZEPHYR_FLAP_VELOCITY = -415f
    const val ZEPHYR_MAX_FALL = 115f
    const val BASTION_SLAM_VELOCITY = 790f
    const val COYOTE_TIME = 0.13f
    const val JUMP_BUFFER_TIME = 0.15f
    const val CLUTCH_WINDOW = 0.40f
    const val HIT_STOP_DURATION = 0.042f
    const val INVULN_DURATION = 1.15f
    const val OVERDRIVE_DURATION = 5.0f
    const val CHASM_FAIL_Y = 260f
    const val MAX_SPARKS = 3
    const val MAX_FLOW_MULTIPLIER = 5
    const val SCARF_SEGMENTS = 10
    const val MAX_PARTICLES = 150
  }
}
