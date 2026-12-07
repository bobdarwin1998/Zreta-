package com.example.data

enum class Difficulty(
    val label: String,
    val enemyDamageMult: Float,
    val enemyHpMult: Float,
    val scrapBonusMult: Float
) {
    STORY("STORY", 0.65f, 0.8f, 1.0f),
    RANGER("RANGER", 1.0f, 1.0f, 1.25f),
    APOCALYPSE("APOCALYPSE", 1.45f, 1.3f, 1.75f)
}

enum class WeaponType(
    val displayName: String,
    val shortCode: String,
    val fireCooldown: Float,
    val baseDamage: Float,
    val projectileSpeed: Float,
    val spreadCount: Int,
    val spreadAngleRad: Float,
    val piercing: Boolean,
    val infiniteAmmo: Boolean
) {
    PULSE_PISTOL(
        displayName = "PULSE PISTOL",
        shortCode = "PLS",
        fireCooldown = 0.18f,
        baseDamage = 20f,
        projectileSpeed = 900f,
        spreadCount = 1,
        spreadAngleRad = 0.03f,
        piercing = false,
        infiniteAmmo = true
    ),
    SCATTER_BLASTER(
        displayName = "SCATTER BLASTER",
        shortCode = "SCT",
        fireCooldown = 0.44f,
        baseDamage = 15f,
        projectileSpeed = 760f,
        spreadCount = 5,
        spreadAngleRad = 0.34f,
        piercing = false,
        infiniteAmmo = false
    ),
    ION_RAILGUN(
        displayName = "ION RAILGUN",
        shortCode = "ION",
        fireCooldown = 0.56f,
        baseDamage = 58f,
        projectileSpeed = 1350f,
        spreadCount = 1,
        spreadAngleRad = 0.0f,
        piercing = true,
        infiniteAmmo = false
    )
}

enum class MissionObjectiveType {
    ESCORT_TO_CAVE,
    COLLECT_SHIP_CORES,
    DESTROY_MINING_RIGS,
    DEFEAT_CORE_TITAN
}

enum class SpeakerId(val displayName: String, val roleTag: String) {
    NARRATOR("ARCHIVE 2037", "SOLAR LOG"),
    ZRETA("ZRETA", "PROTOTYPE HERO"),
    LYRA("ELDER LYRA", "MARTIAN TRIBE"),
    ZILONE("ZILONE JUSK", "JUSK AEROSPACE CEO"),
    SHIFU("SHIFU", "NEURAL ARCHITECT"),
    ARCHANA("DR. ARCHANA", "BIO-LAB DIRECTOR"),
    KAN("KAN", "EX-MILITARY ALLY"),
    SRETHA("SRETHA", "EARTH RELAY • 2037"),
    AI_TERMINAL("A.I. ECHO", "RAVAN LAB RUIN")
}

data class CutsceneLine(
    val speaker: SpeakerId,
    val text: String,
    val sceneTag: String = "MARS SURFACE"
)

data class MissionDefinition(
    val index: Int, // 0..3
    val code: String,
    val title: String,
    val region: String,
    val objectiveSummary: String,
    val objectiveType: MissionObjectiveType,
    val targetCount: Int,
    val rewardScrap: Int,
    val unlocksCodexId: String,
    val accentTag: String,
    val worldWidth: Float,
    val briefingLines: List<CutsceneLine>,
    val victoryLines: List<CutsceneLine>
)

data class CodexEntry(
    val id: String,
    val code: String,
    val title: String,
    val category: String,
    val unlockedByDefault: Boolean,
    val requiredMissionIndex: Int, // unlocked after completing this mission index
    val body: String
)

enum class UpgradeType(
    val title: String,
    val subtitle: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int
) {
    JETPACK("JETPACK THRUSTERS", "Increases fuel tank & hover recharge rate", 5, 60, 55),
    WEAPON("PLASMA CORE", "Boosts damage & fire rate across all weapons", 5, 70, 65),
    ARMOR("MARTIAN WEAVE", "Higher max HP & faster refugee shield aura", 5, 60, 55),
    GRENADES("EMP RESERVE", "Extra starting EMP grenades & larger blast", 4, 55, 60),
    SHIP_REPAIR("STARSHIP HULL", "Repair Zreta's downed craft (20% per tier)", 5, 80, 75)
}

data class PlayerProgress(
    val scrap: Int = 50,
    val totalRescued: Int = 0,
    val totalEliminations: Int = 0,
    val highestUnlockedMission: Int = 0, // 0 = Mission 1 unlocked
    val missionStars: Map<Int, Int> = emptyMap(),
    val missionBestScores: Map<Int, Int> = emptyMap(),
    val jetpackLevel: Int = 1,
    val weaponLevel: Int = 1,
    val armorLevel: Int = 1,
    val grenadeLevel: Int = 1,
    val shipRepairTier: Int = 0, // 0..5 -> 0%..100%
    val soundEnabled: Boolean = true,
    val autoAimEnabled: Boolean = false,
    val joystickSensitivity: Float = 0.75f, // 0.35f..1.40f adjustable twin-stick sensitivity
    val difficulty: Difficulty = Difficulty.RANGER,
    val hasSeenIntro: Boolean = false
) {
    fun getUpgradeLevel(type: UpgradeType): Int = when (type) {
        UpgradeType.JETPACK -> jetpackLevel
        UpgradeType.WEAPON -> weaponLevel
        UpgradeType.ARMOR -> armorLevel
        UpgradeType.GRENADES -> grenadeLevel
        UpgradeType.SHIP_REPAIR -> shipRepairTier
    }

    fun getUpgradeCost(type: UpgradeType): Int {
        val current = getUpgradeLevel(type)
        val tierIndex = if (type == UpgradeType.SHIP_REPAIR) current else (current - 1)
        return type.baseCost + tierIndex * type.costStep
    }

    fun isMissionCompleted(index: Int): Boolean = (missionStars[index] ?: 0) > 0

    val shipRepairPercent: Int
        get() = (shipRepairTier * 20).coerceIn(0, 100)

    val maxHp: Float
        get() = 100f + (armorLevel - 1) * 25f

    val maxFuel: Float
        get() = 100f + (jetpackLevel - 1) * 28f

    val fuelRechargeRate: Float
        get() = 38f + (jetpackLevel - 1) * 9f

    val damageMultiplier: Float
        get() = 1f + (weaponLevel - 1) * 0.22f

    val fireRateMultiplier: Float
        get() = 1f + (weaponLevel - 1) * 0.09f

    val startingGrenades: Int
        get() = 2 + (grenadeLevel - 1)

    val grenadeRadius: Float
        get() = 155f + (grenadeLevel - 1) * 26f
}

data class MissionResult(
    val missionIndex: Int,
    val victory: Boolean,
    val stars: Int,
    val score: Int,
    val scrapEarned: Int,
    val enemiesDefeated: Int,
    val rescuedCount: Int,
    val timeSeconds: Int,
    val unlockedCodexTitle: String? = null
)

sealed interface AppScreen {
    data object Title : AppScreen
    data object MissionSelect : AppScreen
    data object Hangar : AppScreen
    data object Codex : AppScreen
    data class Cutscene(
        val title: String,
        val lines: List<CutsceneLine>,
        val nextMissionIndex: Int? = null, // null -> return to previous screen
        val isIntro: Boolean = false
    ) : AppScreen
    data class Playing(val missionIndex: Int, val runNonce: Int = 0) : AppScreen
}
