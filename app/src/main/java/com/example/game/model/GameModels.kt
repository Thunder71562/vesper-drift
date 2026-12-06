package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class GamePhase {
  TITLE,
  PLAYING,
  PAUSED,
  RUN_OVER,
}

enum class GameMap(
  val id: String,
  val displayName: String,
  val subtitle: String,
  val badgeColor: Color,
  val secondaryColor: Color,
) {
  MERIDIAN_EXPANSE(
    id = "meridian_expanse",
    displayName = "MERIDIAN EXPANSE",
    subtitle = "Twilight Reeds • Prism Grotto • Starfall Citadel",
    badgeColor = Color(0xFF56F0FF),
    secondaryColor = Color(0xFFFFD166),
  ),
  SAKURA_CLOUDFALL(
    id = "sakura_cloudfall",
    displayName = "SAKURA CLOUDFALL",
    subtitle = "Blossom Terraces • Jade Cascades • Crimson Shrine",
    badgeColor = Color(0xFFFF85B3),
    secondaryColor = Color(0xFF5CE6C8),
  ),
}

enum class BiomeStyle {
  REEDLANDS,
  GROTTO,
  CITADEL,
  ZENITH,
  BLOSSOM_TEMPLE,
  JADE_CASCADES,
  CRIMSON_SHRINE,
  SKYFORGE,
}

enum class ShiftForm(
  val displayName: String,
  val verb: String,
  val keyHint: String,
  val primaryColor: Color,
  val glowColor: Color,
  val halfWidth: Float,
  val height: Float,
) {
  STRIDER(
    displayName = "STRIDER",
    verb = "LEAP & SPRINT",
    keyHint = "1 / A",
    primaryColor = Color(0xFFFFE599),
    glowColor = Color(0xFFFFC857),
    halfWidth = 28f,
    height = 52f,
  ),
  ZEPHYR(
    displayName = "ZEPHYR",
    verb = "GLIDE & SOAR",
    keyHint = "2 / E",
    primaryColor = Color(0xFF7DF9FF),
    glowColor = Color(0xFF2CD3FF),
    halfWidth = 26f,
    height = 48f,
  ),
  BASTION(
    displayName = "BASTION",
    verb = "SHATTER & ROLL",
    keyHint = "3 / S",
    primaryColor = Color(0xFFFF9248),
    glowColor = Color(0xFFFF5E3A),
    halfWidth = 24f,
    height = 34f,
  ),
}

enum class Biome(
  val map: GameMap,
  val style: BiomeStyle,
  val title: String,
  val subtitle: String,
  val startMeters: Float,
  val skyTop: Color,
  val skyMid: Color,
  val skyHorizon: Color,
  val celestialCore: Color,
  val celestialHalo: Color,
  val farLayer: Color,
  val midLayer: Color,
  val nearLayer: Color,
  val groundFill: Color,
  val groundSubLayer: Color,
  val rimLight: Color,
  val accentGlow: Color,
  val rootMidiNote: Int,
) {
  // MAP 1: MERIDIAN EXPANSE
  AMBER_REEDLANDS(
    map = GameMap.MERIDIAN_EXPANSE,
    style = BiomeStyle.REEDLANDS,
    title = "AMBER REEDLANDS",
    subtitle = "STAGE 1  •  SHIFT IN STRIDE",
    startMeters = 0f,
    skyTop = Color(0xFF1D1736),
    skyMid = Color(0xFF53335A),
    skyHorizon = Color(0xFFDB8C68),
    celestialCore = Color(0xFFFFF4C1),
    celestialHalo = Color(0xFFFFB86B),
    farLayer = Color(0xFF3E294D),
    midLayer = Color(0xFF2C1D3D),
    nearLayer = Color(0xFF1E1430),
    groundFill = Color(0xFF130D22),
    groundSubLayer = Color(0xFF241A3B),
    rimLight = Color(0xFFFFF2C2),
    accentGlow = Color(0xFFFFD166),
    rootMidiNote = 62, // D4
  ),
  PRISM_GROTTO(
    map = GameMap.MERIDIAN_EXPANSE,
    style = BiomeStyle.GROTTO,
    title = "SUNKEN PRISM GROTTO",
    subtitle = "STAGE 2  •  LUMINOUS DEPTHS",
    startMeters = 320f,
    skyTop = Color(0xFF061026),
    skyMid = Color(0xFF0E2B4F),
    skyHorizon = Color(0xFF1A527A),
    celestialCore = Color(0xFFE8FBFF),
    celestialHalo = Color(0xFF5CE6FF),
    farLayer = Color(0xFF0E2547),
    midLayer = Color(0xFF0A1B38),
    nearLayer = Color(0xFF08142C),
    groundFill = Color(0xFF060E1F),
    groundSubLayer = Color(0xFF14284D),
    rimLight = Color(0xFFA8F7FF),
    accentGlow = Color(0xFF47E6FF),
    rootMidiNote = 64, // E4
  ),
  STARFALL_CITADEL(
    map = GameMap.MERIDIAN_EXPANSE,
    style = BiomeStyle.CITADEL,
    title = "STARFALL CITADEL",
    subtitle = "STAGE 3  •  ASTRAL SPIRES",
    startMeters = 680f,
    skyTop = Color(0xFF0A0922),
    skyMid = Color(0xFF21174A),
    skyHorizon = Color(0xFF4E2A70),
    celestialCore = Color(0xFFF6E7FF),
    celestialHalo = Color(0xFFB57CFF),
    farLayer = Color(0xFF1D1542),
    midLayer = Color(0xFF140F33),
    nearLayer = Color(0xFF0E0A26),
    groundFill = Color(0xFF080618),
    groundSubLayer = Color(0xFF1D1640),
    rimLight = Color(0xFFE0B8FF),
    accentGlow = Color(0xFF72F5D9),
    rootMidiNote = 66, // F#4
  ),
  SOLSTICE_ZENITH(
    map = GameMap.MERIDIAN_EXPANSE,
    style = BiomeStyle.ZENITH,
    title = "SOLSTICE ZENITH",
    subtitle = "STAGE 4  •  MERIDIAN PEAK",
    startMeters = 1080f,
    skyTop = Color(0xFF090814),
    skyMid = Color(0xFF29132E),
    skyHorizon = Color(0xFF7A2E4D),
    celestialCore = Color(0xFFFFF8DC),
    celestialHalo = Color(0xFFFF6E7F),
    farLayer = Color(0xFF26122E),
    midLayer = Color(0xFF1B0D24),
    nearLayer = Color(0xFF12081A),
    groundFill = Color(0xFF0A0510),
    groundSubLayer = Color(0xFF2B1433),
    rimLight = Color(0xFFFFE59E),
    accentGlow = Color(0xFFFF8066),
    rootMidiNote = 69, // A4
  ),

  // MAP 2: SAKURA CLOUDFALL
  BLOSSOM_DAWN(
    map = GameMap.SAKURA_CLOUDFALL,
    style = BiomeStyle.BLOSSOM_TEMPLE,
    title = "BLOSSOM DAWN TERRACES",
    subtitle = "CLOUDFALL 1  •  PETAL BREEZE",
    startMeters = 0f,
    skyTop = Color(0xFF201538),
    skyMid = Color(0xFF6B2D5C),
    skyHorizon = Color(0xFFF29CB8),
    celestialCore = Color(0xFFFFF0F5),
    celestialHalo = Color(0xFFFF85B3),
    farLayer = Color(0xFF4A214B),
    midLayer = Color(0xFF34183B),
    nearLayer = Color(0xFF23102C),
    groundFill = Color(0xFF160B1F),
    groundSubLayer = Color(0xFF331942),
    rimLight = Color(0xFFFFD6E8),
    accentGlow = Color(0xFFFF7EB6),
    rootMidiNote = 60, // C4
  ),
  JADE_CASCADES(
    map = GameMap.SAKURA_CLOUDFALL,
    style = BiomeStyle.JADE_CASCADES,
    title = "JADE MIST CASCADES",
    subtitle = "CLOUDFALL 2  •  SKY WATERFALLS",
    startMeters = 320f,
    skyTop = Color(0xFF071B26),
    skyMid = Color(0xFF0F404D),
    skyHorizon = Color(0xFF2B8C84),
    celestialCore = Color(0xFFE6FFF8),
    celestialHalo = Color(0xFF5CE6C8),
    farLayer = Color(0xFF0E343D),
    midLayer = Color(0xFF0A262E),
    nearLayer = Color(0xFF071B22),
    groundFill = Color(0xFF051319),
    groundSubLayer = Color(0xFF133A42),
    rimLight = Color(0xFFB8FFF0),
    accentGlow = Color(0xFF4BF2C5),
    rootMidiNote = 65, // F4
  ),
  CRIMSON_SHRINE(
    map = GameMap.SAKURA_CLOUDFALL,
    style = BiomeStyle.CRIMSON_SHRINE,
    title = "CRIMSON MOON SHRINE",
    subtitle = "CLOUDFALL 3  •  LANTERN ASCENT",
    startMeters = 680f,
    skyTop = Color(0xFF12081E),
    skyMid = Color(0xFF3B1233),
    skyHorizon = Color(0xFF9E2B4B),
    celestialCore = Color(0xFFFFE3B8),
    celestialHalo = Color(0xFFFF4D6D),
    farLayer = Color(0xFF2D1029),
    midLayer = Color(0xFF1F0B1E),
    nearLayer = Color(0xFF140715),
    groundFill = Color(0xFF0C040E),
    groundSubLayer = Color(0xFF2D1128),
    rimLight = Color(0xFFFFC2AE),
    accentGlow = Color(0xFFFF6B57),
    rootMidiNote = 67, // G4
  ),
  CELESTIAL_SKYFORGE(
    map = GameMap.SAKURA_CLOUDFALL,
    style = BiomeStyle.SKYFORGE,
    title = "CELESTIAL SKYFORGE",
    subtitle = "CLOUDFALL 4  •  STARFORGE SUMMIT",
    startMeters = 1080f,
    skyTop = Color(0xFF061029),
    skyMid = Color(0xFF163266),
    skyHorizon = Color(0xFFD49A5A),
    celestialCore = Color(0xFFFFFBE6),
    celestialHalo = Color(0xFFFFD166),
    farLayer = Color(0xFF142852),
    midLayer = Color(0xFF0E1D3D),
    nearLayer = Color(0xFF0A142B),
    groundFill = Color(0xFF060C1C),
    groundSubLayer = Color(0xFF1A2F5C),
    rimLight = Color(0xFFFFF2B8),
    accentGlow = Color(0xFF56F0FF),
    rootMidiNote = 71, // B4
  );

  companion object {
    fun listForMap(map: GameMap): List<Biome> = entries.filter { it.map == map }

    fun forMapAndMeters(map: GameMap, meters: Float): Biome {
      val list = listForMap(map)
      var current = list.first()
      for (b in list) {
        if (meters >= b.startMeters) current = b
      }
      return current
    }
  }
}

enum class AspectSkin(
  val id: String,
  val displayName: String,
  val requiredMasteries: Int,
  val shardCost: Int,
  val ribbonPrimary: Color,
  val ribbonSecondary: Color,
  val auraTint: Color,
) {
  CRIMSON_SILK(
    id = "crimson_silk",
    displayName = "Crimson Silk",
    requiredMasteries = 0,
    shardCost = 0,
    ribbonPrimary = Color(0xFFE63946),
    ribbonSecondary = Color(0xFFFF8A5B),
    auraTint = Color(0xFFFFD166),
  ),
  AURORA_VEIL(
    id = "aurora_veil",
    displayName = "Aurora Veil",
    requiredMasteries = 1,
    shardCost = 80,
    ribbonPrimary = Color(0xFF2CEAA3),
    ribbonSecondary = Color(0xFF56F0FF),
    auraTint = Color(0xFF56F0FF),
  ),
  SOLAR_FLARE(
    id = "solar_flare",
    displayName = "Solar Flare",
    requiredMasteries = 2,
    shardCost = 120,
    ribbonPrimary = Color(0xFFFFB703),
    ribbonSecondary = Color(0xFFFFF3B0),
    auraTint = Color(0xFFFFC857),
  ),
  SAKURA_WHISPER(
    id = "sakura_whisper",
    displayName = "Sakura Whisper",
    requiredMasteries = 3,
    shardCost = 150,
    ribbonPrimary = Color(0xFFFF7EB6),
    ribbonSecondary = Color(0xFFFFD6E8),
    auraTint = Color(0xFFFF85B3),
  ),
  CELESTIAL_EMBER(
    id = "celestial_ember",
    displayName = "Celestial Ember",
    requiredMasteries = 99, // Exclusive to Astral Shards!
    shardCost = 140,
    ribbonPrimary = Color(0xFFFF5E3A),
    ribbonSecondary = Color(0xFFFFD166),
    auraTint = Color(0xFFFF9248),
  ),
  ECLIPSE_JADE(
    id = "eclipse_jade",
    displayName = "Eclipse Jade",
    requiredMasteries = 99, // Exclusive to Astral Shards!
    shardCost = 180,
    ribbonPrimary = Color(0xFF00F5D4),
    ribbonSecondary = Color(0xFF72EFDD),
    auraTint = Color(0xFF4BF2C5),
  ),
  AMETHYST_MIST(
    id = "amethyst_mist",
    displayName = "Amethyst Mist",
    requiredMasteries = 4,
    shardCost = 200,
    ribbonPrimary = Color(0xFFA855F7),
    ribbonSecondary = Color(0xFFF472B6),
    auraTint = Color(0xFFD8B4FE),
  ),
  PRISMATIC_NOVA(
    id = "prismatic_nova",
    displayName = "Prismatic Nova",
    requiredMasteries = 6,
    shardCost = 260,
    ribbonPrimary = Color(0xFF56F0FF),
    ribbonSecondary = Color(0xFFFFD166),
    auraTint = Color(0xFFFFFFFF),
  ),
}

enum class DailyMissionType(
  val title: String,
  val descriptionTemplate: String,
  val defaultTarget: Int,
  val rewardShards: Int,
) {
  SHAPESHIFT_COUNT(
    title = "Fluid Shifter",
    descriptionTemplate = "Shapeshift %d times in stride",
    defaultTarget = 12,
    rewardShards = 60,
  ),
  TRAVEL_DISTANCE(
    title = "Meridian Voyager",
    descriptionTemplate = "Travel %dm across runs",
    defaultTarget = 450,
    rewardShards = 75,
  ),
  SHATTER_MONOLITHS(
    title = "Monolith Crusher",
    descriptionTemplate = "Shatter %d Amber Monoliths",
    defaultTarget = 4,
    rewardShards = 80,
  ),
  THREAD_RINGS(
    title = "Sky Threader",
    descriptionTemplate = "Thread %d Prism Rings",
    defaultTarget = 4,
    rewardShards = 75,
  ),
  COLLECT_MOTES(
    title = "Lumina Collector",
    descriptionTemplate = "Gather %d Lumina Motes",
    defaultTarget = 40,
    rewardShards = 60,
  ),
  CLUTCH_SHIFTS(
    title = "Clutch Virtuoso",
    descriptionTemplate = "Land %d Clutch Shifts",
    defaultTarget = 3,
    rewardShards = 90,
  ),
  LOTUS_VAULTS(
    title = "Lotus Acrobat",
    descriptionTemplate = "Launch off %d Lotus Spring Pads",
    defaultTarget = 3,
    rewardShards = 70,
  ),
  TRIGGER_OVERDRIVE(
    title = "Solar Awakening",
    descriptionTemplate = "Activate Radiant Overdrive %d time",
    defaultTarget = 1,
    rewardShards = 85,
  ),
}

data class DailyMission(
  val type: DailyMissionType,
  val target: Int,
  val progress: Int = 0,
  val claimed: Boolean = false,
) {
  val isCompleted: Boolean
    get() = progress >= target

  val canClaim: Boolean
    get() = isCompleted && !claimed

  val description: String
    get() = String.format(java.util.Locale.US, type.descriptionTemplate, target)
}

data class DailyMissionState(
  val dateKey: String = "",
  val missions: List<DailyMission> = emptyList(),
  val bonusClaimed: Boolean = false,
) {
  val allCompleted: Boolean
    get() = missions.isNotEmpty() && missions.all { it.isCompleted }

  val canClaimBonus: Boolean
    get() = allCompleted && !bonusClaimed

  val claimableCount: Int
    get() = missions.count { it.canClaim } + if (canClaimBonus) 1 else 0
}

enum class MasteryId(
  val title: String,
  val description: String,
) {
  FIRST_STRIDE("First Meridian", "Cross 150m in a single run"),
  PRISM_DELVER("Realm Explorer", "Reach Stage 2 (320m) on any map"),
  MONOLITH_BREAKER("Monolith Breaker", "Shatter 5 Amber Monoliths in one run"),
  SKY_WEAVER("Sky Weaver", "Thread 6 Prism Rings in one run"),
  CLUTCH_ARTISAN("Clutch Artisan", "Land 5 Clutch Shifts in one run"),
  UNTOUCHED_LIGHT("Untouched Light", "Reach 300m without a single stumble"),
  OVERDRIVE_UNLEASHED("Radiant Burst", "Activate Radiant Overdrive in a run"),
  CLOUDFALL_VOYAGER("Cloudfall Voyager", "Reach 320m in Sakura Cloudfall"),
  STARFALL_RUNNER("Stage 3 Ascendant", "Reach Stage 3 (680m) on any map"),
  ZENITH_ASCENDANT("Summit Legend", "Reach Stage 4 (1080m) on any map"),
}

data class ComfortSettings(
  val masterAudio: Boolean = true,
  val musicEnabled: Boolean = true,
  val sfxEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val showOnScreenPads: Boolean = true,
  val reducedShake: Boolean = false,
  val reducedFlash: Boolean = false,
  val leftHandedControls: Boolean = false,
  val highContrastTelegraphs: Boolean = false,
)

data class PlayerProgress(
  val bestMeters: Int = 0,
  val bestScore: Int = 0,
  val totalRuns: Int = 0,
  val totalShatters: Int = 0,
  val astralShards: Int = 0,
  val unlockedMasteries: Set<MasteryId> = emptySet(),
  val purchasedAspects: Set<AspectSkin> = emptySet(),
  val selectedAspect: AspectSkin = AspectSkin.CRIMSON_SILK,
  val selectedMap: GameMap = GameMap.MERIDIAN_EXPANSE,
  val dailyMissions: DailyMissionState = DailyMissionState(),
) {
  fun isAspectUnlocked(aspect: AspectSkin): Boolean =
    aspect.requiredMasteries == 0 ||
      unlockedMasteries.size >= aspect.requiredMasteries ||
      aspect in purchasedAspects
}

enum class GroundKind {
  SOLID,
  CHASM,
  BRINE_POOL,
}

data class GroundSegment(
  val id: Int,
  val startX: Float,
  val endX: Float,
  val groundY: Float,
  val kind: GroundKind,
)

data class UpperPlatform(
  val id: Int,
  val startX: Float,
  val endX: Float,
  val y: Float,
  val thickness: Float = 22f,
)

enum class ObstacleKind {
  THORN_BARRIER,
  AMBER_MONOLITH,
  VOID_OVERHANG,
  UPDRAFT_GEYSER,
  PRISM_RING,
  SANCTUARY_GATE,
  LOTUS_SPRING_PAD,
}

data class WorldObstacle(
  val id: Int,
  val kind: ObstacleKind,
  val x: Float,
  val y: Float,
  val width: Float,
  val height: Float,
  var triggered: Boolean = false,
  var shattered: Boolean = false,
  val label: String? = null,
)

data class LuminaMote(
  val id: Int,
  val x: Float,
  val y: Float,
  var collected: Boolean = false,
  val phase: Float = 0f,
)

data class WorldPrompt(
  val id: Int,
  val x: Float,
  val y: Float,
  val title: String,
  val formHint: ShiftForm?,
)

data class FloatingCallout(
  val x: Float,
  val y: Float,
  val text: String,
  val color: Color,
  var age: Float = 0f,
  val duration: Float = 1.05f,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var radius: Float,
  var color: Color,
  var age: Float = 0f,
  var lifetime: Float = 0.6f,
  var gravity: Float = 0f,
  var isShard: Boolean = false,
  var rotation: Float = 0f,
  var vRot: Float = 0f,
)

data class ShockwaveRing(
  val x: Float,
  val y: Float,
  val color: Color,
  val maxRadius: Float,
  var age: Float = 0f,
  val duration: Float = 0.42f,
)

data class AfterimageGhost(
  val x: Float,
  val y: Float,
  val form: ShiftForm,
  val color: Color,
  val age: Float,
  val duration: Float = 0.24f,
)

data class ScarfNode(
  var x: Float,
  var y: Float,
)

data class SwipeTrail(
  val startX: Float,
  val startY: Float,
  val endX: Float,
  val endY: Float,
  val color: Color,
  val label: String = "",
  var age: Float = 0f,
  val duration: Float = 0.36f,
)

data class ShootingStar(
  var xNorm: Float,
  var yNorm: Float,
  val vxNorm: Float,
  val vyNorm: Float,
  var age: Float = 0f,
  val duration: Float = 0.85f,
)

data class RunSummary(
  val map: GameMap,
  val meters: Int,
  val score: Int,
  val elapsedSeconds: Float,
  val peakSpeedMps: Float,
  val shatters: Int,
  val ringsThreaded: Int,
  val clutchShifts: Int,
  val motesCollected: Int,
  val shiftCount: Int,
  val springPadsUsed: Int,
  val overdriveCount: Int,
  val maxFlowMultiplier: Int,
  val reachedBiome: Biome,
  val isNewBestMeters: Boolean,
  val isNewBestScore: Boolean,
  val newlyUnlockedMasteries: List<MasteryId>,
  val endReason: String,
)

sealed interface SoundEvent {
  data object Leap : SoundEvent
  data class Shift(val form: ShiftForm) : SoundEvent
  data object Shatter : SoundEvent
  data class Mote(val comboIndex: Int) : SoundEvent
  data object PrismRing : SoundEvent
  data object Updraft : SoundEvent
  data object SpringPad : SoundEvent
  data object OverdriveStart : SoundEvent
  data object Clutch : SoundEvent
  data object Stumble : SoundEvent
  data object SanctuaryGate : SoundEvent
  data object SparkRestored : SoundEvent
  data object RunOver : SoundEvent
}
