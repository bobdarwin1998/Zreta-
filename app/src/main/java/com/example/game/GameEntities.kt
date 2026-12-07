package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.MissionObjectiveType
import com.example.data.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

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
    var aimHoldTimer: Float = 0f
    var dashCooldown: Float = 0f
    var dashActiveTimer: Float = 0f
    var invulnTimer: Float = 0f
    var animTimer: Float = 0f
    var hitFlash: Float = 0f
}

enum class AimSector {
    UP,        // Straight up (~ -90°)
    UP_DIAG,   // Up-forward (~ -45°)
    FORWARD,   // Horizontal (~ 0°)
    DOWN_DIAG, // Down-forward (~ +45°)
    DOWN       // Straight down (~ +90°)
}

enum class ZretaVisualPose {
    IDLE,
    RUN,
    JET_TAKEOFF,
    JET_FLY,
    HURT,
    HURT_JET,
    STAND_UP,
    STAND_UP_DIAG,
    STAND_FWD,
    STAND_DOWN_DIAG,
    STAND_DOWN,
    CROUCH_UP_DIAG,
    CROUCH_FWD,
    CROUCH_DOWN_DIAG,
    JET_UP,
    JET_UP_DIAG,
    JET_AIM_FWD,
    JET_SHOOT_FWD,
    JET_DOWN_DIAG
}

/**
 * Exact world-space metrics relative to player (cx = x + width/2, bottomY = y + height)
 * measured at uniform sprite scale (88 world units / 164px standing idle height).
 * Positive values are forward (flipped automatically when facing left) and upward from feet.
 */
data class ZretaPoseMetrics(
    val pose: ZretaVisualPose,
    val torsoShiftForward: Float,
    val muzzleForward: Float,
    val muzzleUpFromBottom: Float
)

/**
 * Single source of truth shared by physics (bullet/grenade spawning) and renderer
 * (directional sprite selection, torso centering, laser sight origin, and muzzle glow)
 * so projectiles ALWAYS emerge from the exact tip of Zreta's blaster in every direction.
 */
object ZretaPoseResolver {

    fun aimSectorFor(aimAngleRad: Float): AimSector {
        val localDx = abs(cos(aimAngleRad))
        val localDy = sin(aimAngleRad) // -1 = UP, +1 = DOWN
        val pitchDeg = atan2(localDy, localDx) * (180f / PI.toFloat())
        return when {
            pitchDeg <= -64f -> AimSector.UP
            pitchDeg <= -20f -> AimSector.UP_DIAG
            pitchDeg < 20f -> AimSector.FORWARD
            pitchDeg < 64f -> AimSector.DOWN_DIAG
            else -> AimSector.DOWN
        }
    }

    fun resolve(p: PlayerState): ZretaPoseMetrics {
        val showAimPose = p.isAiming || p.isFiring || p.muzzleFlashTimer > 0f || p.aimHoldTimer > 0f
        if (!showAimPose && p.hitFlash > 0.04f) {
            return if (p.onGround) {
                ZretaPoseMetrics(ZretaVisualPose.HURT, -1.9f, 20f, 52f)
            } else {
                ZretaPoseMetrics(ZretaVisualPose.HURT_JET, -1.9f, 20f, 52f)
            }
        }

        if (showAimPose) {
            val sector = aimSectorFor(p.aimAngleRad)
            val firing = p.isFiring || p.muzzleFlashTimer > 0f
            return when {
                p.crouching && p.onGround -> when (sector) {
                    AimSector.UP -> ZretaPoseMetrics(ZretaVisualPose.STAND_UP, -4.2f, 10.2f, 88.0f)
                    AimSector.UP_DIAG -> ZretaPoseMetrics(ZretaVisualPose.CROUCH_UP_DIAG, 0.7f, 19.3f, 71.0f)
                    AimSector.FORWARD -> ZretaPoseMetrics(ZretaVisualPose.CROUCH_FWD, -2.3f, 17.7f, 44.2f)
                    AimSector.DOWN_DIAG -> ZretaPoseMetrics(ZretaVisualPose.CROUCH_DOWN_DIAG, -0.3f, 20.5f, 31.1f)
                    AimSector.DOWN -> ZretaPoseMetrics(ZretaVisualPose.STAND_DOWN, -2.4f, 13.1f, 24.7f)
                }
                !p.onGround || p.isThrusting -> when (sector) {
                    AimSector.UP -> ZretaPoseMetrics(ZretaVisualPose.JET_UP, -4.2f, 9.1f, 88.9f)
                    AimSector.UP_DIAG -> ZretaPoseMetrics(ZretaVisualPose.JET_UP_DIAG, -1.2f, 18.4f, 89.4f)
                    AimSector.FORWARD -> if (firing) {
                        ZretaPoseMetrics(ZretaVisualPose.JET_SHOOT_FWD, 0.8f, 21.9f, 59.7f)
                    } else {
                        ZretaPoseMetrics(ZretaVisualPose.JET_AIM_FWD, 4.5f, 31.6f, 65.8f)
                    }
                    AimSector.DOWN_DIAG -> ZretaPoseMetrics(ZretaVisualPose.JET_DOWN_DIAG, -0.8f, 18.5f, 35.8f)
                    AimSector.DOWN -> ZretaPoseMetrics(ZretaVisualPose.STAND_DOWN, -2.4f, 13.1f, 24.7f)
                }
                else -> when (sector) {
                    AimSector.UP -> ZretaPoseMetrics(ZretaVisualPose.STAND_UP, -4.2f, 10.2f, 88.0f)
                    AimSector.UP_DIAG -> ZretaPoseMetrics(ZretaVisualPose.STAND_UP_DIAG, -0.6f, 19.3f, 82.1f)
                    AimSector.FORWARD -> ZretaPoseMetrics(ZretaVisualPose.STAND_FWD, 3.5f, 29.3f, 67.5f)
                    AimSector.DOWN_DIAG -> ZretaPoseMetrics(ZretaVisualPose.STAND_DOWN_DIAG, 2.5f, 25.2f, 43.5f)
                    AimSector.DOWN -> ZretaPoseMetrics(ZretaVisualPose.STAND_DOWN, -2.4f, 13.1f, 24.7f)
                }
            }
        }

        return when {
            p.crouching && p.onGround -> ZretaPoseMetrics(ZretaVisualPose.CROUCH_FWD, -2.3f, 17.7f, 44.2f)
            p.isThrusting -> if (p.vy < -140f) {
                ZretaPoseMetrics(ZretaVisualPose.JET_FLY, -1.0f, 18f, 56f)
            } else {
                ZretaPoseMetrics(ZretaVisualPose.JET_TAKEOFF, -1.0f, 18f, 56f)
            }
            !p.onGround -> ZretaPoseMetrics(ZretaVisualPose.JET_FLY, -1.0f, 18f, 56f)
            abs(p.vx) > 24f -> ZretaPoseMetrics(ZretaVisualPose.RUN, -1.0f, 20f, 54f)
            else -> ZretaPoseMetrics(ZretaVisualPose.IDLE, -1.0f, 19f, 52f)
        }
    }

    fun muzzleWorldPos(p: PlayerState): Pair<Float, Float> {
        val m = resolve(p)
        val cx = p.x + p.width / 2f
        val bottomY = p.y + p.height
        val dir = if (p.facingRight) 1f else -1f
        return (cx + m.muzzleForward * dir) to (bottomY - m.muzzleUpFromBottom)
    }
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
