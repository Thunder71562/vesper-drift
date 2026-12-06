package com.example.game.engine

import com.example.game.model.Biome
import com.example.game.model.GameMap
import com.example.game.model.GroundKind
import com.example.game.model.GroundSegment
import com.example.game.model.LuminaMote
import com.example.game.model.ObstacleKind
import com.example.game.model.ShiftForm
import com.example.game.model.UpperPlatform
import com.example.game.model.WorldObstacle
import com.example.game.model.WorldPrompt
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class LevelGenerator(seed: Long = System.currentTimeMillis()) {
  private var rng = Random(seed)
  private var nextId = 1
  private var tutorialStep = 0
  private var patternCounter = 0
  private var lastPatternIndex = -1
  private var nextBiomeGateIndex = 1
  private var activeMap: GameMap = GameMap.MERIDIAN_EXPANSE

  var frontierX: Float = 0f
    private set

  var currentGroundY: Float = BASE_GROUND_Y
    private set

  fun reset(map: GameMap = GameMap.MERIDIAN_EXPANSE, seed: Long = System.currentTimeMillis()) {
    activeMap = map
    rng = Random(seed)
    nextId = 1
    tutorialStep = 0
    patternCounter = 0
    lastPatternIndex = -1
    nextBiomeGateIndex = 1
    frontierX = 0f
    currentGroundY = BASE_GROUND_Y
  }

  fun populateInitialTrack(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    prompts: MutableList<WorldPrompt>,
    showHints: Boolean = true,
  ) {
    addGround(grounds, -400f, 680f, BASE_GROUND_Y, GroundKind.SOLID)
    addMoteLine(motes, 240f, 580f, BASE_GROUND_Y - 46f, count = 5, arcHeight = 14f)
    frontierX = 680f
    ensureGeneratedAhead(
      playerX = 0f,
      grounds = grounds,
      platforms = platforms,
      obstacles = obstacles,
      motes = motes,
      prompts = prompts,
      showHints = showHints,
    )
  }

  fun ensureGeneratedAhead(
    playerX: Float,
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    prompts: MutableList<WorldPrompt>,
    showHints: Boolean,
  ) {
    val targetFrontier = playerX + LOOKAHEAD_WORLD_UNITS
    val mapBiomes = Biome.listForMap(activeMap)
    while (frontierX < targetFrontier) {
      val meters = frontierX / UNITS_PER_METER

      // Ceremonial Sanctuary Gate at each biome boundary
      if (nextBiomeGateIndex < mapBiomes.size && meters >= mapBiomes[nextBiomeGateIndex].startMeters - 10f) {
        emitBiomeSanctuary(grounds, obstacles, motes, mapBiomes[nextBiomeGateIndex])
        nextBiomeGateIndex++
        continue
      }

      if (tutorialStep < 5) {
        emitTutorialPattern(tutorialStep, grounds, platforms, obstacles, motes, prompts, showHints)
        tutorialStep++
        continue
      }

      patternCounter++
      if (patternCounter % 6 == 0) {
        emitBreathingStretch(grounds, motes, meters)
        continue
      }

      val difficulty = ((meters - 120f) / 1080f).coerceIn(0f, 1f)
      val patternCount = if (meters < 260f) 7 else 11
      var choice = rng.nextInt(patternCount)
      if (choice == lastPatternIndex) {
        choice = (choice + 1 + rng.nextInt(patternCount - 1)) % patternCount
      }
      lastPatternIndex = choice

      // Sakura Cloudfall favors skyward lotus spring vaults & multi-tier pagoda platforms!
      if (activeMap == GameMap.SAKURA_CLOUDFALL && rng.nextFloat() < 0.32f && lastPatternIndex != 9) {
        choice = if (rng.nextBoolean()) 9 else 10
        lastPatternIndex = choice
      }

      when (choice) {
        0 -> emitDinoThornHurdles(grounds, obstacles, motes, difficulty)
        1 -> emitShatterVault(grounds, obstacles, motes, difficulty)
        2 -> emitMirrorBrineGlide(grounds, obstacles, motes, difficulty)
        3 -> emitOverhangSprint(grounds, obstacles, motes, difficulty)
        4 -> emitChasmPrismLeap(grounds, obstacles, motes, difficulty)
        5 -> emitCanopySplit(grounds, platforms, obstacles, motes, difficulty)
        6 -> emitLotusSkyVault(grounds, platforms, obstacles, motes, difficulty)
        7 -> emitUpdraftSkyline(grounds, platforms, obstacles, motes, difficulty)
        8 -> emitSlamMonolithDrop(grounds, platforms, obstacles, motes, difficulty)
        9 -> emitCloudTerraceChain(grounds, platforms, obstacles, motes, difficulty)
        else -> emitFlowGauntlet(grounds, obstacles, motes, difficulty)
      }
    }
  }

  private fun emitTutorialPattern(
    step: Int,
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    prompts: MutableList<WorldPrompt>,
    showHints: Boolean,
  ) {
    val start = frontierX
    val gY = BASE_GROUND_Y
    when (step) {
      0 -> {
        // Pure Chrome Dino-style opener: Tap to Jump over Thorn Hurdle + short Chasm
        addGround(grounds, start, start + 360f, gY, GroundKind.SOLID)
        val thornX = start + 135f
        if (showHints) {
          prompts += WorldPrompt(nextId(), thornX - 45f, gY - 122f, "TAP TO JUMP", ShiftForm.STRIDER)
        }
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.THORN_BARRIER,
          x = thornX,
          y = gY,
          width = 76f,
          height = 44f,
        )
        addMoteArc(motes, thornX - 24f, thornX + 100f, gY - 46f, peakOffset = 88f, count = 4)

        val gapStart = start + 360f
        val gap = 155f
        addGround(grounds, gapStart, gapStart + gap, gY, GroundKind.CHASM)
        addMoteArc(motes, gapStart - 16f, gapStart + gap + 16f, gY - 38f, peakOffset = 98f, count = 4)
        addGround(grounds, gapStart + gap, gapStart + gap + 410f, gY, GroundKind.SOLID)
        frontierX = gapStart + gap + 410f
      }
      1 -> {
        // Necessary Bastion Shatter: tall Amber Monolith blocking the track
        addGround(grounds, start, start + 620f, gY, GroundKind.SOLID)
        val monoX = start + 250f
        if (showHints) {
          prompts += WorldPrompt(nextId(), monoX - 150f, gY - 138f, "SWIPE ↓ BASTION • SHATTER", ShiftForm.BASTION)
        }
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.AMBER_MONOLITH,
          x = monoX,
          y = gY,
          width = 50f,
          height = 132f,
        )
        addMoteLine(motes, monoX + 90f, monoX + 290f, gY - 40f, count = 4, arcHeight = 0f)
        frontierX = start + 620f
      }
      2 -> {
        // Necessary Bastion Roll (Chrome Dino Duck): low Void Overhang
        addGround(grounds, start, start + 640f, gY, GroundKind.SOLID)
        val overhangX = start + 230f
        if (showHints) {
          prompts += WorldPrompt(nextId(), overhangX - 135f, gY - 150f, "SWIPE ↓ BASTION • ROLL", ShiftForm.BASTION)
        }
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.VOID_OVERHANG,
          x = overhangX,
          y = gY - 76f,
          width = 165f,
          height = 46f,
        )
        addMoteLine(motes, overhangX - 40f, overhangX + 195f, gY - 24f, count = 5, arcHeight = 0f)
        frontierX = start + 640f
      }
      3 -> {
        // Necessary Zephyr Glide: wide glowing Brine Pool + Prism Ring
        if (showHints) {
          prompts += WorldPrompt(nextId(), start - 55f, gY - 136f, "JUMP + SWIPE → ZEPHYR", ShiftForm.ZEPHYR)
        }
        val poolW = 365f
        addGround(grounds, start, start + poolW, gY, GroundKind.BRINE_POOL)
        addMoteLine(motes, start + 45f, start + poolW - 45f, gY - 108f, count = 5, arcHeight = 20f)
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.PRISM_RING,
          x = start + poolW * 0.54f,
          y = gY - 110f,
          width = 36f,
          height = 94f,
        )
        addGround(grounds, start + poolW, start + poolW + 450f, gY, GroundKind.SOLID)
        frontierX = start + poolW + 450f
      }
      else -> {
        // Bonus Lotus Spring Pad + Upper Terrace over Thorn Barrier
        addGround(grounds, start, start + 820f, gY, GroundKind.SOLID)
        val padX = start + 145f
        if (showHints) {
          prompts += WorldPrompt(nextId(), padX - 35f, gY - 140f, "LOTUS SPRING PAD", ShiftForm.ZEPHYR)
        }
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.LOTUS_SPRING_PAD,
          x = padX,
          y = gY,
          width = 68f,
          height = 24f,
        )
        val platY = gY - 165f
        platforms += UpperPlatform(nextId(), padX + 125f, padX + 510f, platY)
        addMoteLine(motes, padX + 160f, padX + 475f, platY - 42f, count = 6, arcHeight = 16f)
        obstacles += WorldObstacle(
          id = nextId(),
          kind = ObstacleKind.THORN_BARRIER,
          x = padX + 290f,
          y = gY,
          width = 115f,
          height = 44f,
        )
        frontierX = start + 820f
      }
    }
  }

  private fun emitBiomeSanctuary(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    biome: Biome,
  ) {
    val start = frontierX
    val gY = BASE_GROUND_Y
    currentGroundY = gY
    val length = 680f
    addGround(grounds, start, start + length, gY, GroundKind.SOLID)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.SANCTUARY_GATE,
      x = start + 260f,
      y = gY,
      width = 86f,
      height = 185f,
      label = biome.title,
    )
    addMoteLine(motes, start + 60f, start + 580f, gY - 52f, count = 8, arcHeight = 28f)
    frontierX = start + length
  }

  private fun emitBreathingStretch(
    grounds: MutableList<GroundSegment>,
    motes: MutableList<LuminaMote>,
    meters: Float,
  ) {
    val start = frontierX
    val gY = BASE_GROUND_Y
    currentGroundY = gY
    val length = (520f - meters * 0.08f).coerceIn(360f, 520f)
    addGround(grounds, start, start + length, gY, GroundKind.SOLID)
    addMoteLine(motes, start + 70f, start + length - 70f, gY - 54f, count = 6, arcHeight = 26f)
    frontierX = start + length
  }

  private fun emitLotusSkyVault(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 250f
    val poolW = 420f + difficulty * 130f
    val tail = 340f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + poolW, gY, GroundKind.BRINE_POOL)
    addGround(grounds, start + lead + poolW, start + lead + poolW + tail, gY, GroundKind.SOLID)

    val padX = start + lead - 65f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.LOTUS_SPRING_PAD,
      x = padX,
      y = gY,
      width = 68f,
      height = 24f,
    )

    val platY = gY - 154f
    val platStart = start + lead + 85f
    val platEnd = platStart + 270f
    platforms += UpperPlatform(nextId(), platStart, platEnd, platY)
    addMoteArc(motes, padX + 20f, platStart + 40f, gY - 110f, peakOffset = 72f, count = 4)
    addMoteLine(motes, platStart + 30f, platEnd - 30f, platY - 40f, count = 5, arcHeight = 14f)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = platEnd + 95f,
      y = platY - 25f,
      width = 36f,
      height = 96f,
    )
    frontierX = start + lead + poolW + tail
  }

  private fun emitCloudTerraceChain(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 250f
    val poolW = 420f + difficulty * 90f
    val tail = 340f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + poolW, gY, GroundKind.BRINE_POOL)
    addGround(grounds, start + lead + poolW, start + lead + poolW + tail, gY, GroundKind.SOLID)

    // Lotus Spring Pad launches cleanly onto high Sky Terraces (while Zephyr Glide also clears cleanly!)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.LOTUS_SPRING_PAD,
      x = start + lead - 90f,
      y = gY,
      width = 76f,
      height = 34f,
    )
    val t1Start = start + lead + 55f
    val t1End = t1Start + 195f
    val t1Y = gY - 140f
    platforms += UpperPlatform(nextId(), t1Start, t1End, t1Y)
    addMoteLine(motes, t1Start + 20f, t1End - 20f, t1Y - 40f, count = 4, arcHeight = 12f)

    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = t1End + 55f,
      y = t1Y - 30f,
      width = 36f,
      height = 96f,
    )

    val t2Start = t1End + 95f
    val t2End = t2Start + 185f
    val t2Y = gY - 90f
    platforms += UpperPlatform(nextId(), t2Start, t2End, t2Y)
    addMoteLine(motes, t2Start + 20f, t2End - 20f, t2Y - 40f, count = 4, arcHeight = 12f)

    frontierX = start + lead + poolW + tail
  }

  /**
   * Classic Chrome Dino-style rhythmic ground hurdles + optional Bastion fast-drop finish.
   * Clean, crisp tap-to-jump cadence followed by a tall Amber Monolith requiring Bastion!
   */
  private fun emitDinoThornHurdles(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val gapBetween = (340f - difficulty * 45f).coerceAtLeast(285f)
    val len = 1220f
    addGround(grounds, start, start + len, gY, GroundKind.SOLID)

    val h1X = start + 170f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.THORN_BARRIER,
      x = h1X,
      y = gY,
      width = 74f + difficulty * 18f,
      height = 44f,
    )
    addMoteArc(motes, h1X - 24f, h1X + 100f, gY - 48f, peakOffset = 92f, count = 4)

    val h2X = h1X + gapBetween
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.THORN_BARRIER,
      x = h2X,
      y = gY,
      width = 88f + difficulty * 22f,
      height = 48f,
    )
    addMoteArc(motes, h2X - 24f, h2X + 115f, gY - 48f, peakOffset = 96f, count = 4)

    // Cap the rhythmic Dino jump stretch with a tall Monolith or low Overhang that rewards shifting into Bastion
    val shiftX = h2X + gapBetween + 45f
    if (rng.nextBoolean()) {
      obstacles += WorldObstacle(
        id = nextId(),
        kind = ObstacleKind.AMBER_MONOLITH,
        x = shiftX,
        y = gY,
        width = 50f,
        height = 132f,
      )
    } else {
      obstacles += WorldObstacle(
        id = nextId(),
        kind = ObstacleKind.VOID_OVERHANG,
        x = shiftX,
        y = gY - 76f,
        width = 165f,
        height = 46f,
      )
      addMoteLine(motes, shiftX, shiftX + 165f, gY - 24f, count = 4, arcHeight = 0f)
    }
    frontierX = start + len
  }

  private fun emitShatterVault(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val runLen = 920f
    addGround(grounds, start, start + runLen, gY, GroundKind.SOLID)

    val monoX = start + 200f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.AMBER_MONOLITH,
      x = monoX,
      y = gY,
      width = 50f,
      height = 132f,
    )

    val spacing = 335f - difficulty * 40f
    val thornX = monoX + spacing
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.THORN_BARRIER,
      x = thornX,
      y = gY,
      width = 96f + difficulty * 30f,
      height = 46f,
    )
    addMoteArc(motes, thornX - 36f, thornX + 140f, gY - 46f, peakOffset = 102f, count = 5)
    frontierX = start + runLen
  }

  private fun emitMirrorBrineGlide(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 180f
    val poolW = 360f + difficulty * 170f
    val tail = 300f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + poolW, gY, GroundKind.BRINE_POOL)
    addGround(grounds, start + lead + poolW, start + lead + poolW + tail, gY, GroundKind.SOLID)

    val ring1X = start + lead + poolW * 0.38f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = ring1X,
      y = gY - 110f,
      width = 36f,
      height = 96f,
    )
    if (difficulty > 0.25f) {
      obstacles += WorldObstacle(
        id = nextId(),
        kind = ObstacleKind.PRISM_RING,
        x = start + lead + poolW * 0.74f,
        y = gY - 96f,
        width = 36f,
        height = 96f,
      )
    }
    addMoteLine(motes, start + lead + 45f, start + lead + poolW - 45f, gY - 108f, count = 6, arcHeight = 20f)
    frontierX = start + lead + poolW + tail
  }

  private fun emitCanopySplit(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val totalLen = 1040f
    addGround(grounds, start, start + totalLen, gY, GroundKind.SOLID)

    val updraftX = start + 140f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.UPDRAFT_GEYSER,
      x = updraftX,
      y = gY,
      width = 76f,
      height = 250f,
    )

    val platY = gY - 168f
    val platStart = updraftX + 100f
    val platEnd = platStart + 520f
    platforms += UpperPlatform(nextId(), platStart, platEnd, platY)
    addMoteLine(motes, platStart + 35f, platEnd - 35f, platY - 42f, count = 7, arcHeight = 16f)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = platEnd + 95f,
      y = platY - 35f,
      width = 36f,
      height = 96f,
    )

    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.AMBER_MONOLITH,
      x = platStart + 140f,
      y = gY,
      width = 48f,
      height = 112f,
    )
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.VOID_OVERHANG,
      x = platStart + 350f,
      y = gY - 76f,
      width = 165f + difficulty * 35f,
      height = 46f,
    )
    frontierX = start + totalLen
  }

  private fun emitOverhangSprint(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val len = 940f
    addGround(grounds, start, start + len, gY, GroundKind.SOLID)

    val ovX = start + 190f
    val ovW = 170f + difficulty * 50f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.VOID_OVERHANG,
      x = ovX,
      y = gY - 76f,
      width = ovW,
      height = 46f,
    )
    addMoteLine(motes, ovX, ovX + ovW, gY - 24f, count = 4, arcHeight = 0f)

    val monoX = ovX + ovW + 170f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.AMBER_MONOLITH,
      x = monoX,
      y = gY,
      width = 48f,
      height = 114f,
    )
    frontierX = start + len
  }

  private fun emitChasmPrismLeap(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 170f
    val gap1 = 180f + difficulty * 65f
    val midIsland = 260f
    val gap2 = 210f + difficulty * 90f
    val tail = 300f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + gap1, gY, GroundKind.CHASM)
    addMoteArc(motes, start + lead - 10f, start + lead + gap1 + 10f, gY - 40f, peakOffset = 105f, count = 4)

    val islandStart = start + lead + gap1
    addGround(grounds, islandStart, islandStart + midIsland, gY, GroundKind.SOLID)

    val gap2Start = islandStart + midIsland
    addGround(grounds, gap2Start, gap2Start + gap2, gY, GroundKind.CHASM)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = gap2Start + gap2 * 0.5f,
      y = gY - 100f,
      width = 36f,
      height = 96f,
    )
    addGround(grounds, gap2Start + gap2, gap2Start + gap2 + tail, gY, GroundKind.SOLID)
    frontierX = gap2Start + gap2 + tail
  }

  private fun emitUpdraftSkyline(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 240f
    val abyssW = 460f + difficulty * 130f
    val tail = 340f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + abyssW, gY, GroundKind.CHASM)
    addGround(grounds, start + lead + abyssW, start + lead + abyssW + tail, gY, GroundKind.SOLID)

    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.UPDRAFT_GEYSER,
      x = start + lead - 68f,
      y = gY,
      width = 78f,
      height = 260f,
    )

    val platStart = start + lead + 125f
    val platEnd = platStart + 210f
    val platY = gY - 145f
    platforms += UpperPlatform(nextId(), platStart, platEnd, platY)
    addMoteLine(motes, platStart + 25f, platEnd - 25f, platY - 40f, count = 4, arcHeight = 14f)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = platEnd + 100f,
      y = platY - 22f,
      width = 36f,
      height = 96f,
    )
    frontierX = start + lead + abyssW + tail
  }

  private fun emitSlamMonolithDrop(
    grounds: MutableList<GroundSegment>,
    platforms: MutableList<UpperPlatform>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val len = 1020f
    addGround(grounds, start, start + len, gY, GroundKind.SOLID)

    val p1Start = start + 140f
    val p1End = p1Start + 270f
    val p1Y = gY - 115f
    platforms += UpperPlatform(nextId(), p1Start, p1End, p1Y)
    addMoteLine(motes, p1Start + 30f, p1End - 30f, p1Y - 40f, count = 4, arcHeight = 10f)

    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.THORN_BARRIER,
      x = p1Start + 90f,
      y = gY,
      width = 120f,
      height = 46f,
    )

    val monoX = p1End + 210f
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.AMBER_MONOLITH,
      x = monoX,
      y = gY,
      width = 50f,
      height = 118f,
    )
    if (difficulty > 0.4f) {
      obstacles += WorldObstacle(
        id = nextId(),
        kind = ObstacleKind.PRISM_RING,
        x = monoX + 190f,
        y = gY - 95f,
        width = 36f,
        height = 96f,
      )
    }
    frontierX = start + len
  }

  private fun emitFlowGauntlet(
    grounds: MutableList<GroundSegment>,
    obstacles: MutableList<WorldObstacle>,
    motes: MutableList<LuminaMote>,
    difficulty: Float,
  ) {
    val start = frontierX
    val gY = currentGroundY
    val lead = 520f
    val poolW = 310f + difficulty * 90f
    val tail = 460f

    addGround(grounds, start, start + lead, gY, GroundKind.SOLID)
    addGround(grounds, start + lead, start + lead + poolW, gY, GroundKind.BRINE_POOL)
    addGround(grounds, start + lead + poolW, start + lead + poolW + tail, gY, GroundKind.SOLID)

    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.AMBER_MONOLITH,
      x = start + 190f,
      y = gY,
      width = 48f,
      height = 114f,
    )
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.PRISM_RING,
      x = start + lead + poolW * 0.5f,
      y = gY - 108f,
      width = 36f,
      height = 96f,
    )
    addMoteLine(motes, start + lead + 40f, start + lead + poolW - 40f, gY - 105f, count = 5, arcHeight = 16f)
    obstacles += WorldObstacle(
      id = nextId(),
      kind = ObstacleKind.THORN_BARRIER,
      x = start + lead + poolW + 170f,
      y = gY,
      width = 115f,
      height = 46f,
    )
    frontierX = start + lead + poolW + tail
  }

  private fun addGround(
    grounds: MutableList<GroundSegment>,
    startX: Float,
    endX: Float,
    y: Float,
    kind: GroundKind,
  ) {
    grounds += GroundSegment(nextId(), startX, endX, y, kind)
  }

  private fun addMoteLine(
    motes: MutableList<LuminaMote>,
    startX: Float,
    endX: Float,
    baseY: Float,
    count: Int,
    arcHeight: Float,
  ) {
    if (count <= 0) return
    for (i in 0 until count) {
      val t = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
      val x = startX + (endX - startX) * t
      val y = baseY - sin(t * PI).toFloat() * arcHeight
      motes += LuminaMote(nextId(), x, y, phase = i * 0.6f)
    }
  }

  private fun addMoteArc(
    motes: MutableList<LuminaMote>,
    startX: Float,
    endX: Float,
    baseY: Float,
    peakOffset: Float,
    count: Int,
  ) {
    addMoteLine(motes, startX, endX, baseY, count, peakOffset)
  }

  private fun nextId(): Int = nextId++

  companion object {
    const val BASE_GROUND_Y = 0f
    const val UNITS_PER_METER = 34f
    const val LOOKAHEAD_WORLD_UNITS = 2900f
  }
}
