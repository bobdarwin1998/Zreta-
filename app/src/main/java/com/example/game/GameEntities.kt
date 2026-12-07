package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.MissionObjectiveType
import com.example.data.WeaponType

enum class PlatformStyle {
    MARS_ROCK,
    CANYON_BRIDGE,
    CORP_STEEL,
    CAVE_FLOOR
}

data class PlatformRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val style: PlatformStyle = PlatformStyle.MARS_ROCK,
    val oneWay: Boolean = false
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

enum class PropType {
    CRASHED_SHIP,
    JUSK_SHUTTLE,
    SAFE_CAVE,
    EXTRACTION_BEACON,
    BILLBOARD_ZFEED,
    BILLBOARD_VOLTX,
    BILLBOARD_ASTRAZ,
    RED_CRYSTAL,
    RUINED_AI_TOWER,
    CAMPFIRE,
    CRATE_STACK
}

data class TerrainProp(
    val x: Float,
    val y: Float, // bottom baseline y
    val width: Float,
    val height: Float,
    val type: PropType
)

enum class EnemyKind {
    MERC_TROOPER,
    MERC_JETPACK,
    HEAVY_ENFORCER,
    SCOUT_DRONE,
    SPIDER_BOT,
    BOSS_TITAN
}

class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    var hp: Float,
    val maxHp: Float,
    val patrolMinX: Float,
    val patrolMaxX: Float,
    val baseY: Float = y,
    val scoreValue: Int = 100,
    val scrapDrop: Int = 12
) {
    var vx: Float = 0f
    var vy: Float = 0f
    var facingRight: Boolean = false
    var onGround: Boolean = false
    var fireTimer: Float = 0.8f
    var animTimer: Float = 0f
    var hitFlash: Float = 0f
    var stunTimer: Float = 0f
    var alive: Boolean = true
    var bossPhase: Int = 1
    var bossLaserCharge: Float = 0f // >0 while charging telegraph beam
    var bossLaserFire: Float = 0f   // >0 while sweeping beam active
    var bossLaserAngle: Float = 0f
    var bossSpawnTimer: Float = 7f
}

enum class RefugeeState {
    WAITING,
    FOLLOWING,
    HOLDING,
    RESCUED
}

class RefugeeEntity(
    val id: Int,
    val name: String,
    val variant: Int,
    var x: Float,
    var y: Float,
    var hp: Float = 100f,
    val maxHp: Float = 100f
) {
    val width: Float = 38f
    val height: Float = 66f
    var vx: Float = 0f
    var vy: Float = 0f
    var facingRight: Boolean = true
    var onGround: Boolean = false
    var state: RefugeeState = RefugeeState.WAITING
    var animTimer: Float = 0f
    var hitFlash: Float = 0f
    var calloutTimer: Float = 0f
    var alive: Boolean = true
}

class MiningDrillEntity(
    val id: Int,
    val label: String,
    val x: Float,
    val y: Float, // top y
    val width: Float = 78f,
    val height: Float = 148f,
    var hp: Float = 260f,
    val maxHp: Float = 260f
) {
    var destroyed: Boolean = false
    var hitFlash: Float = 0f
    var pulsePhase: Float = id * 1.4f
    var sparkTimer: Float = 0f
}

enum class PickupKind {
    MEDKIT,
    FUEL_CELL,
    SCATTER_AMMO,
    RAIL_AMMO,
    EMP_PACK,
    SHIP_CORE,
    SCRAP
}

class PickupEntity(
    val id: Int,
    val kind: PickupKind,
    var x: Float,
    var y: Float,
    val value: Int = 1
) {
    var bobPhase: Float = id * 0.9f
    var collected: Boolean = false
}

class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val fromPlayer: Boolean,
    val damage: Float,
    val radius: Float,
    val color: Color,
    val coreColor: Color = Color.White,
    var life: Float = 1.6f,
    val piercing: Boolean = false,
    val hitIds: MutableSet<Int> = mutableSetOf()
) {
    var active: Boolean = true
}

class GrenadeEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var fuse: Float = 1.15f,
    val blastRadius: Float = 160f,
    val damage: Float = 110f
) {
    var active: Boolean = true
}

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    val maxLife: Float,
    val gravityScale: Float = 0.25f
)

class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float = 1.05f,
    val maxLife: Float = 1.05f
)

class PlayerState(
    var x: Float,
    var y: Float,
    var hp: Float,
    val maxHp: Float,
    var fuel: Float,
    val maxFuel: Float,
    var grenades: Int
) {
    val width: Float = 44f
    val standingHeight: Float = 82f
    val crouchHeight: Float = 64f
    val height: Float get() = if (crouching && onGround) crouchHeight else standingHeight

    var vx: Float = 0f
    var vy: Float = 0f
    var facingRight: Boolean = true
    var aimAngleRad: Float = 0f
    var isAiming: Boolean = false
    var isFiring: Boolean = false
    var isThrusting: Boolean = false
    var crouching: Boolean = false
    var onGround: Boolean = false
    var coyoteTimer: Float = 0f

    var activeWeapon: WeaponType = WeaponType.PULSE_PISTOL
    var scatterAmmo: Int = 14
    var railAmmo: Int = 6
    var fireCooldown: Float = 0f
    var muzzleFlashTimer: Float = 0f
    var dashCooldown: Float = 0f
    var dashActiveTimer: Float = 0f
    var invulnTimer: Float = 0f
    var animTimer: Float = 0f
    var hitFlash: Float = 0f
}

data class ControlInput(
    val moveX: Float = 0f,          // -1..1 left stick X
    val moveY: Float = 0f,          // -1..1 left stick Y (-1 is UP / jetpack thrust!)
    val aimX: Float = 0f,           // -1..1 right stick X
    val aimY: Float = 0f,           // -1..1 right stick Y
    val aimActive: Boolean = false,
    val fireHeld: Boolean = false,
    val autoAimEnabled: Boolean = false,
    val joystickSensitivity: Float = 0.75f // 0.35..1.40 user-adjustable sensitivity
)

enum class RadarDotKind { PLAYER, REFUGEE, SAFE_ZONE, ENEMY, OBJECTIVE, BOSS }

data class RadarDot(
    val normX: Float, // 0..1 across world width
    val kind: RadarDotKind
)

data class HudSnapshot(
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val fuel: Float = 100f,
    val maxFuel: Float = 100f,
    val score: Int = 0,
    val scrapCollected: Int = 0,
    val activeWeapon: WeaponType = WeaponType.PULSE_PISTOL,
    val weaponAmmoText: String = "INF",
    val grenades: Int = 2,
    val dashReadyFrac: Float = 1f,
    val objectiveType: MissionObjectiveType = MissionObjectiveType.ESCORT_TO_CAVE,
    val objectiveLabel: String = "RESCUED 0/3",
    val objectiveSubLabel: String = "ESCORT TO SAFE CAVE ->",
    val refugeesFollowing: Int = 0,
    val refugeesHolding: Boolean = false,
    val hasRefugees: Boolean = false,
    val bossHpFrac: Float? = null,
    val bossName: String? = null,
    val elapsedSeconds: Int = 0,
    val bannerMessage: String? = null,
    val radarDots: List<RadarDot> = emptyList(),
    val playerNormX: Float = 0f,
    val worldDirectionHint: Int = 1 // -1 left, 0 here, 1 right
)
