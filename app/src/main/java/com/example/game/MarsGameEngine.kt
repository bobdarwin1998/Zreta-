package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.RetroSoundEngine
import com.example.data.CampaignRepository
import com.example.data.MissionDefinition
import com.example.data.MissionObjectiveType
import com.example.data.MissionResult
import com.example.data.PlayerProgress
import com.example.data.WeaponType
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.PlasmaCyanGlow
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin fixed-timestep 2D physics & AI engine with Mini Militia-style
 * dual-stick jetpack flight, 360-degree aiming, smart Martian refugee escort AI,
 * mining rig sabotage, and multi-phase boss combat.
 */
class MarsGameEngine(
    val mission: MissionDefinition,
    val progress: PlayerProgress,
    private val sound: RetroSoundEngine
) {
    val level: BuiltLevel = LevelBuilder.build(mission.index, progress.difficulty)

    val player: PlayerState = PlayerState(
        x = level.spawnX,
        y = level.spawnY,
        hp = progress.maxHp,
        maxHp = progress.maxHp,
        fuel = progress.maxFuel,
        maxFuel = progress.maxFuel,
        grenades = progress.startingGrenades
    )

    val projectiles = mutableListOf<Projectile>()
    val grenades = mutableListOf<GrenadeEntity>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    var cameraX: Float = (player.x - 360f).coerceAtLeast(0f)
    var cameraY: Float = (player.y - 320f)
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f

    var worldTime: Float = 0f
    var score: Int = 0
    var scrapCollected: Int = 0
    var enemiesDefeated: Int = 0
    var coresCollected: Int = 0
    var drillsDestroyed: Int = 0
    var rescuedCount: Int = 0
    var bossResupplyTimer: Float = 14f
    var nextDynamicId: Int = 5000

    var refugeesHoldingOrder: Boolean = false
    var bannerText: String? = initialBanner()
    var bannerTimer: Float = 4.2f

    var outcomeResult: MissionResult? = null
    var failureReason: String = "ZRETA DOWN"
    var isPaused: Boolean = false

    private val rng = Random(mission.index * 1337 + 7)
    private var tapShootTimer: Float = 0f
    private var tapAimAngle: Float = 0f
    private var hasSnappedCamera: Boolean = false

    private fun initialBanner(): String = when (mission.objectiveType) {
        MissionObjectiveType.ESCORT_TO_CAVE -> "SIGNAL MARTIAN WOMEN & REACH THE EAST SAFE CAVE!"
        MissionObjectiveType.COLLECT_SHIP_CORES -> "RECOVER 4 HYPER-CORES FROM THE RUINED AI HQ!"
        MissionObjectiveType.DESTROY_MINING_RIGS -> "SABOTAGE 3 ILLEGAL CORE MINING DRILLS!"
        MissionObjectiveType.DEFEAT_CORE_TITAN -> "DESTROY ZILONE JUSK'S CORE TITAN!"
    }

    fun showBanner(msg: String, duration: Float = 3.0f) {
        bannerText = msg
        bannerTimer = duration
    }

    fun cycleWeapon() {
        val types = WeaponType.entries
        val start = types.indexOf(player.activeWeapon)
        for (step in 1..types.size) {
            val candidate = types[(start + step) % types.size]
            if (hasAmmo(candidate)) {
                player.activeWeapon = candidate
                sound.play(RetroSoundEngine.Sfx.UI_CLICK)
                spawnText(player.x + player.width / 2f, player.y - 16f, candidate.shortCode, PlasmaCyan)
                return
            }
        }
    }

    private fun hasAmmo(type: WeaponType): Boolean = when (type) {
        WeaponType.PULSE_PISTOL -> true
        WeaponType.SCATTER_BLASTER -> player.scatterAmmo > 0
        WeaponType.ION_RAILGUN -> player.railAmmo > 0
    }

    fun triggerDash(input: ControlInput) {
        if (player.dashCooldown > 0f || outcomeResult != null || isPaused) return
        if (player.fuel < 16f) {
            spawnText(player.x + 22f, player.y - 14f, "LOW FUEL!", SolarAmber)
            return
        }
        player.fuel = (player.fuel - 16f).coerceAtLeast(0f)
        player.dashCooldown = 1.65f
        player.dashActiveTimer = 0.22f
        player.invulnTimer = maxOf(player.invulnTimer, 0.26f)

        val dirX = when {
            abs(input.moveX) > 0.15f -> input.moveX
            player.facingRight -> 1f
            else -> -1f
        }
        val dirY = if (input.moveY < -0.2f) input.moveY else -0.32f
        val len = hypot(dirX, dirY).coerceAtLeast(0.01f)
        val sens = input.joystickSensitivity.coerceIn(0.35f, 1.40f)
        val dashScale = 0.78f + sens * 0.28f
        player.vx = (dirX / len) * 440f * dashScale
        player.vy = (dirY / len) * 370f * dashScale
        player.onGround = false
        sound.play(RetroSoundEngine.Sfx.DASH)
        spawnBurst(
            player.x + player.width / 2f,
            player.y + player.height * 0.55f,
            count = 14,
            color = PlasmaCyan,
            speed = 210f
        )
    }

    fun throwGrenade() {
        if (player.grenades <= 0 || outcomeResult != null || isPaused) return
        player.grenades -= 1
        val angle = player.aimAngleRad
        val (startX, startY) = ZretaPoseResolver.muzzleWorldPos(player)
        val throwSpeed = 520f
        grenades += GrenadeEntity(
            x = startX,
            y = startY,
            vx = cos(angle) * throwSpeed + player.vx * 0.25f,
            vy = sin(angle) * throwSpeed - 150f,
            fuse = 1.1f,
            blastRadius = progress.grenadeRadius,
            damage = 115f * progress.damageMultiplier
        )
        sound.play(RetroSoundEngine.Sfx.DASH)
        spawnText(startX, startY - 12f, "EMP!", PlasmaCyanGlow)
    }

    fun toggleRallyRefugees() {
        if (level.refugees.isEmpty() || outcomeResult != null || isPaused) return
        sound.play(RetroSoundEngine.Sfx.RALLY_WHISTLE)
        spawnBurst(player.x + player.width / 2f, player.y + 20f, 10, SanctuaryEmerald, 140f)

        var recruitedAny = false
        for (r in level.refugees) {
            if (!r.alive || r.state == RefugeeState.RESCUED) continue
            val dist = hypot(r.x - player.x, r.y - player.y)
            if (r.state == RefugeeState.WAITING && dist < 580f) {
                r.state = RefugeeState.FOLLOWING
                recruitedAny = true
                spawnText(r.x + 18f, r.y - 16f, "COMING!", SanctuaryEmerald)
            }
        }
        if (recruitedAny) {
            refugeesHoldingOrder = false
            showBanner("MARTIAN WOMEN RALLIED — LEAD THEM TO THE SAFE CAVE!", 2.5f)
            return
        }

        // Otherwise toggle active following <-> holding cover
        refugeesHoldingOrder = !refugeesHoldingOrder
        for (r in level.refugees) {
            if (!r.alive || r.state == RefugeeState.RESCUED || r.state == RefugeeState.WAITING) continue
            r.state = if (refugeesHoldingOrder) RefugeeState.HOLDING else RefugeeState.FOLLOWING
            spawnText(
                r.x + 18f,
                r.y - 16f,
                if (refugeesHoldingOrder) "HOLDING!" else "FOLLOWING!",
                if (refugeesHoldingOrder) SolarAmber else SanctuaryEmerald
            )
        }
        showBanner(
            if (refugeesHoldingOrder) "SQUAD HOLDING COVER" else "SQUAD FOLLOWING ZRETA",
            1.8f
        )
    }

    /** Lets single-finger / browser-mouse players also tap directly in the world to fire a quick burst. */
    fun fireTapBurstAtWorld(worldX: Float, worldY: Float) {
        if (outcomeResult != null || isPaused) return
        val px = player.x + player.width / 2f
        val py = player.y + player.height * 0.36f
        tapAimAngle = atan2(worldY - py, worldX - px)
        tapShootTimer = 0.28f
    }

    fun step(rawDt: Float, input: ControlInput, viewWorldWidth: Float, viewWorldHeight: Float) {
        if (isPaused || outcomeResult != null) return
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        worldTime += dt

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }
        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        }
        if (tapShootTimer > 0f) {
            tapShootTimer = (tapShootTimer - dt).coerceAtLeast(0f)
        }

        updatePlayer(dt, input)
        updateRefugees(dt)
        updateEnemies(dt)
        updateDrills(dt)
        updateProjectiles(dt)
        updateGrenades(dt)
        updatePickups(dt)
        updateParticlesAndTexts(dt)
        updateAmbientSmoke()
        updateBossArenaResupply(dt)
        checkVictoryConditions()

        // Smooth predictive camera biased slightly toward aim direction
        val safeViewW = if (viewWorldWidth.isFinite() && viewWorldWidth > 1f) viewWorldWidth else 480f
        val safeViewH = if (viewWorldHeight.isFinite() && viewWorldHeight > 1f) viewWorldHeight else 820f
        val lookAheadX = cos(player.aimAngleRad) * (if (player.isAiming) 95f else 55f)
        val maxCamX = (level.worldWidth - safeViewW).coerceAtLeast(0f)
        val rawCamX = player.x + player.width / 2f + lookAheadX - safeViewW * 0.44f
        val targetCamX = safeClamp(rawCamX, 0f, maxCamX)

        val bottomMargin = if (safeViewH > safeViewW) 220f else 155f
        val minCamY = LevelBuilder.WORLD_TOP - 40f
        val maxCamY = level.groundY + bottomMargin - safeViewH
        val rawCamY = player.y + player.height * 0.5f - safeViewH * 0.58f
        val targetCamY = if (maxCamY <= minCamY) maxCamY else safeClamp(rawCamY, minCamY, maxCamY)

        if (!hasSnappedCamera || !cameraX.isFinite() || !cameraY.isFinite()) {
            cameraX = targetCamX
            cameraY = targetCamY
            hasSnappedCamera = true
        } else {
            val camLerp = (dt * 6.5f).coerceAtMost(1f)
            cameraX += (targetCamX - cameraX) * camLerp
            cameraY += (targetCamY - cameraY) * camLerp
        }
    }

    private fun safeClamp(value: Float, minVal: Float, maxVal: Float): Float {
        if (!value.isFinite()) return minVal
        if (maxVal <= minVal) return maxVal
        return when {
            value < minVal -> minVal
            value > maxVal -> maxVal
            else -> value
        }
    }

    private fun updatePlayer(dt: Float, input: ControlInput) {
        val p = player
        if (p.fireCooldown > 0f) p.fireCooldown -= dt
        if (p.muzzleFlashTimer > 0f) p.muzzleFlashTimer -= dt
        if (p.aimHoldTimer > 0f) p.aimHoldTimer -= dt
        if (p.dashCooldown > 0f) p.dashCooldown -= dt
        if (p.dashActiveTimer > 0f) p.dashActiveTimer -= dt
        if (p.invulnTimer > 0f) p.invulnTimer -= dt
        if (p.hitFlash > 0f) p.hitFlash -= dt

        // Calibrated dual-stick sensitivity & smooth analog curve (easier precise walking & hovering)
        val sensitivity = input.joystickSensitivity.coerceIn(0.35f, 1.40f)
        val speedMult = 0.45f + sensitivity * 0.60f      // 0.35 -> 0.66x, 0.75 (default) -> 0.90x, 1.40 -> 1.29x
        val accelMult = 0.55f + sensitivity * 0.55f
        val rawMoveX = input.moveX.coerceIn(-1f, 1f)
        val rawMoveY = input.moveY.coerceIn(-1f, 1f)
        val moveX = applyStickCurve(rawMoveX, deadzone = 0.10f)
        val moveY = applyStickCurve(rawMoveY, deadzone = 0.10f)

        val wasCrouching = p.crouching
        p.crouching = p.onGround && rawMoveY > 0.55f && abs(rawMoveX) < 0.45f
        if (p.crouching && !wasCrouching) {
            p.y += (p.standingHeight - p.crouchHeight)
        } else if (!p.crouching && wasCrouching) {
            p.y -= (p.standingHeight - p.crouchHeight)
        }

        // Jetpack thrust (Mini Militia feel: push left stick UP past -0.24 to ignite jetpack)
        val wantsThrust = rawMoveY < -0.24f && p.fuel > 0.5f
        p.isThrusting = wantsThrust

        if (p.dashActiveTimer <= 0f) {
            val maxRunSpeed = when {
                p.crouching -> 88f
                p.onGround -> 195f
                else -> 225f
            } * speedMult
            val targetVx = moveX * maxRunSpeed
            val baseAccel = if (p.onGround) 1020f else if (wantsThrust) 740f else 480f
            p.vx = moveTowards(p.vx, targetVx, baseAccel * accelMult * dt)
        }

        // Slightly lighter Martian gravity & controlled jetpack hover thrust
        val gravity = 720f
        if (wantsThrust) {
            val thrustPower = ((-rawMoveY - 0.18f) / 0.82f).coerceIn(0.30f, 1.0f)
            val vertMult = (0.72f + sensitivity * 0.32f).coerceIn(0.80f, 1.20f)
            if (p.onGround || p.coyoteTimer > 0f) {
                p.vy = -170f * vertMult
                p.onGround = false
                p.coyoteTimer = 0f
            }
            p.vy -= (gravity + 455f * thrustPower * vertMult) * dt
            p.vy = p.vy.coerceAtLeast(-295f * vertMult)
            val burnRate = 26f * (0.55f + 0.45f * thrustPower)
            p.fuel = (p.fuel - burnRate * dt).coerceAtLeast(0f)
            sound.play(RetroSoundEngine.Sfx.JET_THRUST)

            // Spawn crisp cyan jetpack plasma particles
            if (rng.nextFloat() < 0.88f) {
                val nozzleX = if (p.facingRight) p.x + 8f else p.x + p.width - 8f
                val nozzleY = p.y + p.height * 0.58f
                particles += Particle(
                    x = nozzleX + (rng.nextFloat() - 0.5f) * 8f,
                    y = nozzleY,
                    vx = -p.vx * 0.2f + (rng.nextFloat() - 0.5f) * 55f,
                    vy = 160f + rng.nextFloat() * 130f,
                    size = 4f + rng.nextFloat() * 5f,
                    color = if (rng.nextBoolean()) PlasmaCyan else PlasmaCyanGlow,
                    life = 0.24f,
                    maxLife = 0.24f,
                    gravityScale = 0f
                )
            }
        } else {
            p.vy = (p.vy + gravity * dt).coerceAtMost(540f)
            // Fast ground recharge, gentle mid-air glide recharge
            val recharge = if (p.onGround) progress.fuelRechargeRate * 1.45f else progress.fuelRechargeRate * 0.45f
            p.fuel = (p.fuel + recharge * dt).coerceAtMost(p.maxFuel)
        }

        // Integrate & resolve platform collisions
        val prevBottom = p.y + p.height
        p.x = (p.x + p.vx * dt).coerceIn(16f, level.worldWidth - p.width - 16f)
        p.y += p.vy * dt
        if (p.y < LevelBuilder.WORLD_TOP) {
            p.y = LevelBuilder.WORLD_TOP
            if (p.vy < 0f) p.vy = 0f
        }

        val dropThrough = moveY > 0.72f
        p.onGround = false
        for (plat in level.platforms) {
            if (p.x + p.width > plat.x + 4f && p.x < plat.right - 4f) {
                if (p.vy >= 0f && prevBottom <= plat.y + 14f && p.y + p.height >= plat.y) {
                    if (plat.oneWay && dropThrough) continue
                    p.y = plat.y - p.height
                    p.vy = 0f
                    p.onGround = true
                    p.coyoteTimer = 0.12f
                }
            }
        }
        if (!p.onGround && p.coyoteTimer > 0f) {
            p.coyoteTimer -= dt
        }

        // Determine aiming & firing (Right Stick > Tap Burst > Auto-Aim Assist)
        var shouldFire = false
        if (input.aimActive && hypot(input.aimX, input.aimY) > 0.14f) {
            val targetAngle = atan2(input.aimY, input.aimX)
            val aimTurnRate = (10f + sensitivity * 18f) * dt
            p.aimAngleRad = if (!p.isAiming && p.aimHoldTimer <= 0f) {
                targetAngle
            } else {
                lerpAngle(p.aimAngleRad, targetAngle, aimTurnRate.coerceAtMost(1f))
            }
            p.isAiming = true
            updateFacingFromAngle(p, p.aimAngleRad)
            shouldFire = input.fireHeld
        } else if (tapShootTimer > 0f) {
            p.aimAngleRad = tapAimAngle
            p.isAiming = true
            updateFacingFromAngle(p, p.aimAngleRad)
            shouldFire = true
        } else if (input.autoAimEnabled) {
            val targetAngle = findNearestThreatAngle(p.x + p.width / 2f, p.y + p.height * 0.36f, 640f)
            if (targetAngle != null) {
                p.aimAngleRad = targetAngle
                p.isAiming = true
                updateFacingFromAngle(p, targetAngle)
                shouldFire = true
            } else {
                p.isAiming = false
                if (p.aimHoldTimer <= 0f) {
                    if (abs(moveX) > 0.12f) p.facingRight = moveX > 0f
                    p.aimAngleRad = if (p.facingRight) 0f else PI.toFloat()
                }
            }
        } else {
            p.isAiming = false
            if (p.aimHoldTimer <= 0f) {
                if (abs(moveX) > 0.12f) {
                    p.facingRight = moveX > 0f
                }
                p.aimAngleRad = if (p.facingRight) 0f else PI.toFloat()
            }
        }

        p.isFiring = shouldFire
        if (shouldFire && p.fireCooldown <= 0f) {
            firePlayerWeapon()
        }

        p.animTimer += dt * (if (abs(p.vx) > 35f && p.onGround) 1.5f else 1.0f)
    }

    private fun findNearestThreatAngle(px: Float, py: Float, maxRange: Float): Float? {
        var bestDist = maxRange
        var bestAngle: Float? = null
        for (e in level.enemies) {
            if (!e.alive) continue
            val ex = e.x + e.width / 2f
            val ey = e.y + e.height * 0.45f
            val d = hypot(ex - px, ey - py)
            if (d < bestDist) {
                bestDist = d
                bestAngle = atan2(ey - py, ex - px)
            }
        }
        for (drill in level.drills) {
            if (drill.destroyed) continue
            val dx = drill.x + drill.width / 2f
            val dy = drill.y + drill.height * 0.45f
            val d = hypot(dx - px, dy - py)
            if (d < bestDist) {
                bestDist = d
                bestAngle = atan2(dy - py, dx - px)
            }
        }
        return bestAngle
    }

    private fun firePlayerWeapon() {
        val p = player
        var w = p.activeWeapon
        if (!hasAmmo(w)) {
            w = WeaponType.PULSE_PISTOL
            p.activeWeapon = w
        }
        when (w) {
            WeaponType.SCATTER_BLASTER -> p.scatterAmmo = (p.scatterAmmo - 1).coerceAtLeast(0)
            WeaponType.ION_RAILGUN -> p.railAmmo = (p.railAmmo - 1).coerceAtLeast(0)
            WeaponType.PULSE_PISTOL -> Unit
        }
        p.fireCooldown = w.fireCooldown / progress.fireRateMultiplier
        p.muzzleFlashTimer = 0.09f
        p.aimHoldTimer = 0.24f

        val baseAngle = p.aimAngleRad
        val (muzzleX, muzzleY) = ZretaPoseResolver.muzzleWorldPos(p)
        val dmg = w.baseDamage * progress.damageMultiplier

        for (i in 0 until w.spreadCount) {
            val offset = if (w.spreadCount == 1) {
                (rng.nextFloat() - 0.5f) * w.spreadAngleRad
            } else {
                val frac = i.toFloat() / (w.spreadCount - 1) - 0.5f
                frac * w.spreadAngleRad + (rng.nextFloat() - 0.5f) * 0.04f
            }
            val a = baseAngle + offset
            val color = when (w) {
                WeaponType.PULSE_PISTOL -> PlasmaCyan
                WeaponType.SCATTER_BLASTER -> SolarAmber
                WeaponType.ION_RAILGUN -> Color(0xFFA855F7)
            }
            projectiles += Projectile(
                x = muzzleX,
                y = muzzleY,
                vx = cos(a) * w.projectileSpeed,
                vy = sin(a) * w.projectileSpeed,
                fromPlayer = true,
                damage = dmg,
                radius = if (w == WeaponType.ION_RAILGUN) 7.5f else 5f,
                color = color,
                coreColor = Color.White,
                life = if (w == WeaponType.SCATTER_BLASTER) 0.55f else 1.25f,
                piercing = w.piercing
            )
        }

        // Muzzle spark
        particles += Particle(
            x = muzzleX,
            y = muzzleY,
            vx = cos(baseAngle) * 90f,
            vy = sin(baseAngle) * 90f,
            size = if (w == WeaponType.SCATTER_BLASTER) 10f else 7f,
            color = SolarGold,
            life = 0.08f,
            maxLife = 0.08f,
            gravityScale = 0f
        )

        when (w) {
            WeaponType.PULSE_PISTOL -> sound.play(RetroSoundEngine.Sfx.PULSE_SHOT)
            WeaponType.SCATTER_BLASTER -> {
                sound.play(RetroSoundEngine.Sfx.SCATTER_SHOT)
                triggerShake(0.08f, 3.5f)
            }
            WeaponType.ION_RAILGUN -> {
                sound.play(RetroSoundEngine.Sfx.RAIL_SHOT)
                triggerShake(0.12f, 5.5f)
            }
        }

        // Auto fallback when special weapon runs dry
        if (!hasAmmo(p.activeWeapon)) {
            p.activeWeapon = WeaponType.PULSE_PISTOL
            spawnText(p.x + 20f, p.y - 16f, "PULSE PISTOL", PlasmaCyan)
        }
    }

    private fun updateRefugees(dt: Float) {
        val auraHeal = 2.8f + (progress.armorLevel - 1) * 2.2f
        val spacingOrder = level.refugees.filter { it.alive && it.state == RefugeeState.FOLLOWING }

        for (r in level.refugees) {
            if (!r.alive || r.state == RefugeeState.RESCUED) continue
            r.animTimer += dt
            if (r.hitFlash > 0f) r.hitFlash -= dt
            if (r.calloutTimer > 0f) r.calloutTimer -= dt

            val distToPlayer = hypot(r.x - player.x, r.y - player.y)

            // Recruit when Zreta approaches!
            if (r.state == RefugeeState.WAITING && distToPlayer < 210f) {
                r.state = RefugeeState.FOLLOWING
                sound.play(RetroSoundEngine.Sfx.RESCUE)
                spawnText(r.x + 18f, r.y - 22f, "${r.name}: FOLLOWING!", SanctuaryEmerald)
                showBanner("${r.name} JOINED! ESCORT TO THE SAFE CAVE!", 2.5f)
            }

            // Gentle periodic rescue callout while waiting
            if (r.state == RefugeeState.WAITING && distToPlayer in 220f..560f && r.calloutTimer <= 0f) {
                r.calloutTimer = 4.2f
                spawnText(r.x + 16f, r.y - 20f, "HELP!", SolarGold)
            }

            // Martian Weave protective aura slowly heals close following refugees
            if (r.state != RefugeeState.WAITING && distToPlayer < 260f && r.hp < r.maxHp) {
                r.hp = (r.hp + auraHeal * dt).coerceAtMost(r.maxHp)
            }

            // Check proximity to Safe Cave!
            val distToCave = abs((r.x + r.width / 2f) - level.safeZoneX)
            if (r.state != RefugeeState.WAITING && distToCave < 320f) {
                // Sprint enthusiastically into the safe cave!
                val dir = if (level.safeZoneX > r.x) 1f else -1f
                r.vx = dir * 245f
                r.facingRight = dir > 0f
                if (distToCave < level.safeZoneWidth * 0.45f) {
                    r.state = RefugeeState.RESCUED
                    rescuedCount += 1
                    score += 300
                    scrapCollected += 35
                    sound.play(RetroSoundEngine.Sfx.RESCUE)
                    spawnBurst(r.x + 18f, r.y + 30f, 18, SanctuaryEmerald, 190f)
                    spawnText(r.x + 18f, r.y - 24f, "${r.name} SAFE! +300", SanctuaryEmerald)
                    showBanner("${r.name} REACHED THE SAFE CAVE! ($rescuedCount/${level.refugees.size})", 2.8f)
                    continue
                }
            } else if (r.state == RefugeeState.FOLLOWING) {
                val followIdx = spacingOrder.indexOf(r).coerceAtLeast(0)
                val trailOffset = (62f + followIdx * 48f) * (if (player.facingRight) -1f else 1f)
                val targetX = (player.x + trailOffset).coerceIn(40f, level.worldWidth - 60f)
                val dx = targetX - r.x
                if (abs(dx) > 22f) {
                    val speed = if (abs(dx) > 220f) 265f else 210f
                    r.vx = moveTowards(r.vx, if (dx > 0f) speed else -speed, 1100f * dt)
                    r.facingRight = dx > 0f
                } else {
                    r.vx = moveTowards(r.vx, 0f, 1200f * dt)
                }
                // Keep synced gently if player flies far ahead on canyon surface
                if (abs(player.x - r.x) > 820f && r.onGround) {
                    r.vx = if (player.x > r.x) 330f else -330f
                }
            } else {
                r.vx = moveTowards(r.vx, 0f, 1400f * dt)
            }

            // Gravity & ground landing
            r.vy = (r.vy + 780f * dt).coerceAtMost(580f)
            val prevBottom = r.y + r.height
            r.x = (r.x + r.vx * dt).coerceIn(20f, level.worldWidth - r.width - 20f)
            r.y += r.vy * dt
            r.onGround = false
            for (plat in level.platforms) {
                if (plat.oneWay && r.y + r.height < level.groundY - 5f) continue // refugees stay mainly on safe canyon ground
                if (r.x + r.width > plat.x && r.x < plat.right) {
                    if (r.vy >= 0f && prevBottom <= plat.y + 14f && r.y + r.height >= plat.y) {
                        r.y = plat.y - r.height
                        r.vy = 0f
                        r.onGround = true
                    }
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val dmgMult = progress.difficulty.enemyDamageMult
        val iterator = level.enemies.toList()
        for (e in iterator) {
            if (!e.alive) continue
            e.animTimer += dt
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.stunTimer > 0f) {
                e.stunTimer -= dt
                e.vx *= 0.9f
                continue
            }

            val ex = e.x + e.width / 2f
            val ey = e.y + e.height * 0.45f
            val px = player.x + player.width / 2f
            val py = player.y + player.height * 0.45f
            val distPlayer = hypot(px - ex, py - ey)

            if (e.kind == EnemyKind.BOSS_TITAN) {
                updateBossTitan(e, dt, px, py, dmgMult)
                continue
            }

            // Pick target: prioritize Zreta heavily so escort feels heroic & fair!
            var targetX = px
            var targetY = py
            var targetDist = distPlayer
            if (distPlayer > 520f) {
                for (r in level.refugees) {
                    if (!r.alive || r.state != RefugeeState.FOLLOWING) continue
                    val rd = hypot(r.x - ex, r.y - ey)
                    if (rd < 360f && rd < targetDist) {
                        targetDist = rd
                        targetX = r.x + r.width / 2f
                        targetY = r.y + r.height * 0.5f
                    }
                }
            }

            val aggroRange = when (e.kind) {
                EnemyKind.SCOUT_DRONE -> 620f
                EnemyKind.MERC_JETPACK -> 640f
                EnemyKind.HEAVY_ENFORCER -> 580f
                else -> 540f
            }

            val engaged = targetDist < aggroRange
            when (e.kind) {
                EnemyKind.MERC_TROOPER, EnemyKind.HEAVY_ENFORCER -> {
                    val speed = if (e.kind == EnemyKind.HEAVY_ENFORCER) 75f else 115f
                    if (engaged) {
                        e.facingRight = targetX > ex
                        val desiredDist = if (e.kind == EnemyKind.HEAVY_ENFORCER) 280f else 240f
                        e.vx = when {
                            abs(targetX - ex) > desiredDist + 45f -> if (e.facingRight) speed else -speed
                            abs(targetX - ex) < desiredDist - 60f -> if (e.facingRight) -speed * 0.6f else speed * 0.6f
                            else -> 0f
                        }
                    } else {
                        if (e.vx == 0f) e.vx = speed * 0.65f
                        if (e.x <= e.patrolMinX) e.vx = speed * 0.65f
                        if (e.x >= e.patrolMaxX) e.vx = -speed * 0.65f
                        e.facingRight = e.vx >= 0f
                    }
                    applyGroundGravity(e, dt)
                }
                EnemyKind.SPIDER_BOT -> {
                    val speed = if (engaged) 175f else 105f
                    if (engaged) {
                        e.facingRight = targetX > ex
                        e.vx = if (e.facingRight) speed else -speed
                        if (e.onGround && targetDist < 260f && rng.nextFloat() < dt * 1.4f) {
                            e.vy = -340f
                            e.onGround = false
                        }
                    } else {
                        if (e.vx == 0f) e.vx = speed
                        if (e.x <= e.patrolMinX) e.vx = speed
                        if (e.x >= e.patrolMaxX) e.vx = -speed
                        e.facingRight = e.vx >= 0f
                    }
                    applyGroundGravity(e, dt)
                    // Melee shock damage on contact with player
                    if (distPlayer < 44f && player.invulnTimer <= 0f) {
                        damagePlayer(14f * dmgMult, if (px > ex) 220f else -220f)
                    }
                }
                EnemyKind.SCOUT_DRONE, EnemyKind.MERC_JETPACK -> {
                    val hoverSpeed = if (e.kind == EnemyKind.SCOUT_DRONE) 145f else 130f
                    if (engaged) {
                        e.facingRight = targetX > ex
                        val desiredX = targetX + (if (ex < targetX) -220f else 220f)
                        val desiredY = (targetY - 125f).coerceIn(LevelBuilder.WORLD_TOP + 60f, level.groundY - 110f)
                        e.vx = moveTowards(e.vx, ((desiredX - ex) * 1.3f).coerceIn(-hoverSpeed, hoverSpeed), 420f * dt)
                        e.vy = moveTowards(e.vy, ((desiredY - ey) * 1.5f + sin(worldTime * 3.5f + e.id) * 40f).coerceIn(-160f, 160f), 420f * dt)
                    } else {
                        if (abs(e.vx) < 20f) e.vx = hoverSpeed * 0.6f
                        if (e.x <= e.patrolMinX) e.vx = hoverSpeed * 0.6f
                        if (e.x >= e.patrolMaxX) e.vx = -hoverSpeed * 0.6f
                        e.facingRight = e.vx >= 0f
                        e.vy = sin(worldTime * 2.8f + e.id) * 45f
                    }
                    val enemyMinX = (e.patrolMinX - 180f).coerceAtLeast(16f)
                    val enemyMaxX = (e.patrolMaxX + 180f)
                        .coerceAtMost(level.worldWidth - e.width - 20f)
                        .coerceAtLeast(enemyMinX)
                    val enemyMinY = LevelBuilder.WORLD_TOP + 40f
                    val enemyMaxY = (level.groundY - e.height - 24f).coerceAtLeast(enemyMinY)
                    e.x = (e.x + e.vx * dt).coerceIn(enemyMinX, enemyMaxX)
                    e.y = (e.y + e.vy * dt).coerceIn(enemyMinY, enemyMaxY)

                    if (e.kind == EnemyKind.MERC_JETPACK && rng.nextFloat() < 0.45f) {
                        particles += Particle(
                            x = if (e.facingRight) e.x + 8f else e.x + e.width - 8f,
                            y = e.y + e.height * 0.58f,
                            vx = (rng.nextFloat() - 0.5f) * 30f,
                            vy = 110f,
                            size = 4f,
                            color = SolarAmber,
                            life = 0.18f,
                            maxLife = 0.18f,
                            gravityScale = 0f
                        )
                    }
                }
                EnemyKind.BOSS_TITAN -> Unit
            }

            // Enemy firing logic
            if (engaged) {
                e.fireTimer -= dt
                if (e.fireTimer <= 0f) {
                    val angle = atan2(targetY - ey, targetX - ex) + (rng.nextFloat() - 0.5f) * 0.14f
                    when (e.kind) {
                        EnemyKind.MERC_TROOPER -> {
                            spawnEnemyBolt(ex, ey, angle, 430f, 10f * dmgMult, CoreDangerRed)
                            e.fireTimer = 1.35f + rng.nextFloat() * 0.45f
                        }
                        EnemyKind.MERC_JETPACK -> {
                            spawnEnemyBolt(ex, ey, angle - 0.08f, 450f, 9f * dmgMult, SolarAmber)
                            spawnEnemyBolt(ex, ey, angle + 0.08f, 450f, 9f * dmgMult, SolarAmber)
                            e.fireTimer = 1.65f + rng.nextFloat() * 0.4f
                        }
                        EnemyKind.HEAVY_ENFORCER -> {
                            for (k in -1..1) {
                                spawnEnemyBolt(ex, ey, angle + k * 0.15f, 410f, 12f * dmgMult, CoreDangerRed, 6.5f)
                            }
                            e.fireTimer = 1.85f + rng.nextFloat() * 0.35f
                        }
                        EnemyKind.SCOUT_DRONE -> {
                            spawnEnemyBolt(ex, ey + 8f, angle, 470f, 9f * dmgMult, Color(0xFFFF5E7E))
                            e.fireTimer = 1.45f + rng.nextFloat() * 0.4f
                        }
                        EnemyKind.SPIDER_BOT -> {
                            spawnEnemyBolt(ex, ey, angle, 390f, 8f * dmgMult, MarsOchre)
                            e.fireTimer = 1.9f
                        }
                        EnemyKind.BOSS_TITAN -> Unit
                    }
                }
            }
        }
    }

    private fun updateBossTitan(b: EnemyEntity, dt: Float, px: Float, py: Float, dmgMult: Float) {
        val hpFrac = b.hp / b.maxHp
        b.bossPhase = when {
            hpFrac > 0.65f -> 1
            hpFrac > 0.32f -> 2
            else -> 3
        }
        val bx = b.x + b.width / 2f
        val by = b.y + b.height / 2f

        // Smooth hovering movement across the citadel chamber
        val speed = when (b.bossPhase) {
            1 -> 125f
            2 -> 170f
            else -> 215f
        }
        val bossMinX = b.patrolMinX.coerceAtLeast(16f)
        val bossMaxX = b.patrolMaxX.coerceAtLeast(bossMinX)
        val bossMinY = LevelBuilder.WORLD_TOP + 80f
        val bossMaxY = (level.groundY - b.height - 95f).coerceAtLeast(bossMinY)
        val desiredX = (px + sin(worldTime * (0.7f + b.bossPhase * 0.25f)) * 420f)
            .coerceIn(bossMinX, bossMaxX)
        val desiredY = (b.baseY + sin(worldTime * 1.7f) * 85f)
            .coerceIn(bossMinY, bossMaxY)
        b.vx = moveTowards(b.vx, ((desiredX - bx) * 1.4f).coerceIn(-speed, speed), 320f * dt)
        b.vy = moveTowards(b.vy, ((desiredY - by) * 1.4f).coerceIn(-160f, 160f), 300f * dt)
        b.x += b.vx * dt
        b.y += b.vy * dt

        // Boss engine particles
        if (rng.nextFloat() < 0.7f) {
            particles += Particle(
                x = b.x + (if (rng.nextBoolean()) 28f else b.width - 28f),
                y = b.y + b.height - 6f,
                vx = (rng.nextFloat() - 0.5f) * 50f,
                vy = 160f,
                size = 6f,
                color = if (b.bossPhase == 3) CoreDangerRed else PlasmaCyan,
                life = 0.22f,
                maxLife = 0.22f,
                gravityScale = 0f
            )
        }

        // Laser sweep telegraph & fire (Phase 2 & 3!)
        if (b.bossLaserCharge > 0f) {
            b.bossLaserCharge -= dt
            b.bossLaserAngle = atan2(py - by, px - bx)
            if (b.bossLaserCharge <= 0f) {
                b.bossLaserFire = 0.85f
                sound.play(RetroSoundEngine.Sfx.RAIL_SHOT)
                triggerShake(0.25f, 7f)
            }
            return
        }
        if (b.bossLaserFire > 0f) {
            b.bossLaserFire -= dt
            // Check player proximity to laser ray
            val dx = cos(b.bossLaserAngle)
            val dy = sin(b.bossLaserAngle)
            val relX = px - bx
            val relY = py - by
            val proj = relX * dx + relY * dy
            if (proj > 0f && proj < 980f) {
                val perp = abs(relX * (-dy) + relY * dx)
                if (perp < 28f && player.invulnTimer <= 0f) {
                    damagePlayer(20f * dmgMult, if (px > bx) 280f else -280f)
                }
            }
            return
        }

        b.fireTimer -= dt
        if (b.fireTimer <= 0f) {
            val baseAngle = atan2(py - by, px - bx)
            when (b.bossPhase) {
                1 -> {
                    for (k in -1..1) {
                        spawnEnemyBolt(bx, by + 10f, baseAngle + k * 0.22f, 430f, 12f * dmgMult, CoreDangerRed, 7f)
                    }
                    b.fireTimer = 1.55f
                }
                2 -> {
                    if (rng.nextFloat() < 0.38f) {
                        b.bossLaserCharge = 0.95f
                        showBanner("WARNING: TITAN CORE BEAM CHARGING — JETPACK UP!", 1.4f)
                        b.fireTimer = 1.6f
                    } else {
                        for (k in -2..2) {
                            spawnEnemyBolt(bx, by + 10f, baseAngle + k * 0.19f, 460f, 12f * dmgMult, SolarAmber, 7f)
                        }
                        b.fireTimer = 1.35f
                    }
                }
                else -> {
                    if (rng.nextFloat() < 0.45f) {
                        b.bossLaserCharge = 0.8f
                        showBanner("CRITICAL: OVERCHARGED CORE SWEEP!", 1.2f)
                        b.fireTimer = 1.3f
                    } else {
                        for (k in 0 until 8) {
                            val a = baseAngle + k * (PI.toFloat() * 2f / 8f)
                            spawnEnemyBolt(bx, by, a, 420f, 11f * dmgMult, CoreDangerRed, 7f)
                        }
                        b.fireTimer = 1.25f
                    }
                }
            }
        }

        // Periodic drone reinforcement (capped at 2 living drones)
        b.bossSpawnTimer -= dt
        if (b.bossSpawnTimer <= 0f) {
            b.bossSpawnTimer = if (b.bossPhase == 3) 8.5f else 11.5f
            val aliveMinions = level.enemies.count { it.alive && it.kind != EnemyKind.BOSS_TITAN }
            if (aliveMinions < 2) {
                level.enemies += EnemyEntity(
                    id = nextDynamicId++,
                    kind = EnemyKind.SCOUT_DRONE,
                    x = bx,
                    y = by + 40f,
                    width = 54f,
                    height = 38f,
                    hp = 44f * progress.difficulty.enemyHpMult,
                    maxHp = 44f * progress.difficulty.enemyHpMult,
                    patrolMinX = 350f,
                    patrolMaxX = 2150f,
                    baseY = by,
                    scoreValue = 90,
                    scrapDrop = 10
                )
                spawnText(bx, by - 20f, "DRONE DEPLOYED!", CoreDangerRed)
            }
        }
    }

    private fun applyGroundGravity(e: EnemyEntity, dt: Float) {
        e.vy = (e.vy + 780f * dt).coerceAtMost(600f)
        val prevBottom = e.y + e.height
        e.x = (e.x + e.vx * dt).coerceIn(20f, level.worldWidth - e.width - 20f)
        e.y += e.vy * dt
        e.onGround = false
        for (plat in level.platforms) {
            if (e.x + e.width > plat.x + 2f && e.x < plat.right - 2f) {
                if (e.vy >= 0f && prevBottom <= plat.y + 14f && e.y + e.height >= plat.y) {
                    e.y = plat.y - e.height
                    e.vy = 0f
                    e.onGround = true
                }
            }
        }
    }

    private fun spawnEnemyBolt(
        x: Float,
        y: Float,
        angle: Float,
        speed: Float,
        damage: Float,
        color: Color,
        radius: Float = 5.5f
    ) {
        projectiles += Projectile(
            x = x,
            y = y,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed,
            fromPlayer = false,
            damage = damage,
            radius = radius,
            color = color,
            coreColor = SolarGold,
            life = 1.9f
        )
        sound.play(RetroSoundEngine.Sfx.ENEMY_SHOT)
    }

    private fun updateDrills(dt: Float) {
        for (d in level.drills) {
            if (d.destroyed) continue
            d.pulsePhase += dt * 4.5f
            if (d.hitFlash > 0f) d.hitFlash -= dt
            d.sparkTimer -= dt
            if (d.sparkTimer <= 0f) {
                d.sparkTimer = 0.14f
                particles += Particle(
                    x = d.x + d.width / 2f + (rng.nextFloat() - 0.5f) * 26f,
                    y = d.y + d.height - 4f,
                    vx = (rng.nextFloat() - 0.5f) * 90f,
                    vy = -90f - rng.nextFloat() * 110f,
                    size = 4f + rng.nextFloat() * 4f,
                    color = if (rng.nextBoolean()) CoreDangerRed else SolarAmber,
                    life = 0.35f,
                    maxLife = 0.35f,
                    gravityScale = 0.4f
                )
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.life -= dt

            if (b.life <= 0f || b.x < 0f || b.x > level.worldWidth || b.y > level.groundY + 12f || b.y < LevelBuilder.WORLD_TOP - 80f) {
                if (b.y >= level.groundY) {
                    spawnBurst(b.x, level.groundY - 2f, 4, b.color, 90f)
                }
                it.remove()
                continue
            }

            if (b.fromPlayer) {
                // Check enemy hits
                for (e in level.enemies) {
                    if (!e.alive || b.hitIds.contains(e.id)) continue
                    if (b.x + b.radius >= e.x && b.x - b.radius <= e.x + e.width &&
                        b.y + b.radius >= e.y && b.y - b.radius <= e.y + e.height
                    ) {
                        damageEnemy(e, b.damage, b.x, b.y)
                        b.hitIds += e.id
                        if (!b.piercing) {
                            b.active = false
                            break
                        }
                    }
                }
                // Check mining drill hits
                if (b.active) {
                    for (d in level.drills) {
                        val drillKey = -1000 - d.id
                        if (d.destroyed || b.hitIds.contains(drillKey)) continue
                        if (b.x + b.radius >= d.x && b.x - b.radius <= d.x + d.width &&
                            b.y + b.radius >= d.y && b.y - b.radius <= d.y + d.height
                        ) {
                            damageDrill(d, b.damage, b.x, b.y)
                            b.hitIds += drillKey
                            if (!b.piercing) {
                                b.active = false
                                break
                            }
                        }
                    }
                }
            } else {
                // Check hit on Zreta
                if (player.invulnTimer <= 0f &&
                    b.x + b.radius >= player.x + 6f && b.x - b.radius <= player.x + player.width - 6f &&
                    b.y + b.radius >= player.y + 4f && b.y - b.radius <= player.y + player.height
                ) {
                    damagePlayer(b.damage, if (b.vx > 0f) 110f else -110f)
                    b.active = false
                } else {
                    // Check hit on following/holding Martian women (reduced damage when holding cover!)
                    for (r in level.refugees) {
                        if (!r.alive || r.state == RefugeeState.RESCUED || r.state == RefugeeState.WAITING) continue
                        if (b.x + b.radius >= r.x + 4f && b.x - b.radius <= r.x + r.width - 4f &&
                            b.y + b.radius >= r.y + 6f && b.y - b.radius <= r.y + r.height
                        ) {
                            val coverMult = if (r.state == RefugeeState.HOLDING) 0.45f else 0.7f
                            r.hp -= b.damage * coverMult
                            r.hitFlash = 0.14f
                            b.active = false
                            spawnBurst(b.x, b.y, 4, CoreDangerRed, 90f)
                            if (r.hp <= 0f) {
                                r.alive = false
                                triggerFailure("${r.name} WAS LOST IN THE CROSSFIRE!")
                            }
                            break
                        }
                    }
                }
            }

            if (!b.active) it.remove()
        }
    }

    private fun updateGrenades(dt: Float) {
        val it = grenades.iterator()
        while (it.hasNext()) {
            val g = it.next()
            g.vy += 820f * dt
            val prevY = g.y
            g.x = (g.x + g.vx * dt).coerceIn(12f, level.worldWidth - 12f)
            g.y += g.vy * dt
            g.fuse -= dt

            for (plat in level.platforms) {
                if (g.x >= plat.x && g.x <= plat.right && g.vy > 0f && prevY <= plat.y + 8f && g.y >= plat.y) {
                    g.y = plat.y - 4f
                    g.vy = -g.vy * 0.48f
                    g.vx *= 0.72f
                }
            }

            // Spark trail
            particles += Particle(
                x = g.x,
                y = g.y,
                vx = (rng.nextFloat() - 0.5f) * 30f,
                vy = -30f,
                size = 4f,
                color = PlasmaCyan,
                life = 0.16f,
                maxLife = 0.16f,
                gravityScale = 0f
            )

            // Detonate immediately on direct enemy contact or when fuse expires
            val hitEnemy = level.enemies.any {
                it.alive && hypot(it.x + it.width / 2f - g.x, it.y + it.height / 2f - g.y) < 42f
            }
            val hitDrill = level.drills.any {
                !it.destroyed && g.x in it.x..(it.x + it.width) && g.y in it.y..(it.y + it.height)
            }

            if (g.fuse <= 0f || hitEnemy || hitDrill) {
                detonateGrenade(g)
                it.remove()
            }
        }
    }

    private fun detonateGrenade(g: GrenadeEntity) {
        sound.play(RetroSoundEngine.Sfx.EXPLOSION)
        triggerShake(0.28f, 10f)
        spawnBurst(g.x, g.y, 26, PlasmaCyan, 290f)
        spawnBurst(g.x, g.y, 18, SolarAmber, 220f)
        spawnText(g.x, g.y - 24f, "EMP BLAST!", PlasmaCyanGlow)

        for (e in level.enemies) {
            if (!e.alive) continue
            val d = hypot(e.x + e.width / 2f - g.x, e.y + e.height / 2f - g.y)
            if (d <= g.blastRadius) {
                val falloff = 1f - (d / g.blastRadius) * 0.4f
                damageEnemy(e, g.damage * falloff, g.x, g.y)
                if (e.kind == EnemyKind.SCOUT_DRONE || e.kind == EnemyKind.SPIDER_BOT) {
                    e.stunTimer = 1.6f
                }
            }
        }
        for (drill in level.drills) {
            if (drill.destroyed) continue
            val d = hypot(drill.x + drill.width / 2f - g.x, drill.y + drill.height / 2f - g.y)
            if (d <= g.blastRadius + 30f) {
                damageDrill(drill, g.damage * 1.35f, g.x, g.y)
            }
        }
    }

    private fun damageEnemy(e: EnemyEntity, dmg: Float, hitX: Float, hitY: Float) {
        e.hp -= dmg
        e.hitFlash = 0.11f
        sound.play(RetroSoundEngine.Sfx.ENEMY_HIT)
        spawnBurst(hitX, hitY, 5, SolarGold, 130f)
        if (e.hp <= 0f) {
            e.alive = false
            enemiesDefeated += 1
            score += e.scoreValue
            val scrapGain = (e.scrapDrop * progress.difficulty.scrapBonusMult).toInt()
            scrapCollected += scrapGain
            sound.play(RetroSoundEngine.Sfx.EXPLOSION)
            val big = e.kind == EnemyKind.HEAVY_ENFORCER || e.kind == EnemyKind.BOSS_TITAN
            triggerShake(if (big) 0.35f else 0.12f, if (big) 11f else 4.5f)
            spawnBurst(e.x + e.width / 2f, e.y + e.height / 2f, if (big) 36 else 16, SolarAmber, if (big) 320f else 210f)
            spawnBurst(e.x + e.width / 2f, e.y + e.height / 2f, if (big) 22 else 10, CoreDangerRed, 180f)
            spawnText(e.x + e.width / 2f, e.y - 10f, "+${e.scoreValue}", SolarGold)

            // Random helpful drop from defeated mercenaries
            if (e.kind != EnemyKind.BOSS_TITAN && rng.nextFloat() < 0.28f) {
                val dropKind = when {
                    player.hp < player.maxHp * 0.55f -> PickupKind.MEDKIT
                    rng.nextFloat() < 0.45f -> PickupKind.FUEL_CELL
                    rng.nextFloat() < 0.75f -> PickupKind.SCATTER_AMMO
                    else -> PickupKind.SCRAP
                }
                level.pickups += PickupEntity(
                    id = nextDynamicId++,
                    kind = dropKind,
                    x = e.x + e.width / 2f,
                    y = (e.y + e.height - 20f).coerceAtMost(level.groundY - 22f),
                    value = if (dropKind == PickupKind.MEDKIT) 30 else if (dropKind == PickupKind.SCRAP) 18 else 8
                )
            }
        }
    }

    private fun damageDrill(d: MiningDrillEntity, dmg: Float, hitX: Float, hitY: Float) {
        d.hp -= dmg
        d.hitFlash = 0.1f
        sound.play(RetroSoundEngine.Sfx.ENEMY_HIT)
        spawnBurst(hitX, hitY, 5, MarsOchre, 140f)
        if (d.hp <= 0f) {
            d.destroyed = true
            drillsDestroyed += 1
            score += 450
            scrapCollected += 45
            sound.play(RetroSoundEngine.Sfx.EXPLOSION)
            triggerShake(0.38f, 12f)
            spawnBurst(d.x + d.width / 2f, d.y + d.height / 2f, 38, CoreDangerRed, 310f)
            spawnBurst(d.x + d.width / 2f, d.y + d.height / 2f, 24, SolarGold, 240f)
            spawnText(d.x + d.width / 2f, d.y - 18f, "${d.label} DESTROYED!", SanctuaryEmerald)
            val logNote = when (drillsDestroyed) {
                1 -> "DATA LOG: Jusk began core mining 2 yrs before Apocalypse!"
                2 -> "DATA LOG: VoltX batteries siphon Mars heat directly!"
                else -> "ALL 3 MINING RIGS DESTROYED!"
            }
            showBanner(logNote, 3.4f)
        }
    }

    private fun damagePlayer(dmg: Float, knockVx: Float) {
        if (player.invulnTimer > 0f || outcomeResult != null) return
        player.hp = (player.hp - dmg).coerceAtLeast(0f)
        player.hitFlash = 0.22f
        player.invulnTimer = 0.48f
        player.vx += knockVx
        sound.play(RetroSoundEngine.Sfx.PLAYER_HURT)
        triggerShake(0.16f, 6.5f)
        spawnBurst(player.x + player.width / 2f, player.y + player.height * 0.45f, 8, CoreDangerRed, 150f)
        spawnText(player.x + 22f, player.y - 12f, "-${dmg.toInt()}", CoreDangerRed)

        if (player.hp <= 0f) {
            triggerFailure("ZRETA'S SUIT INTEGRITY DEPLETED")
        }
    }

    private fun updatePickups(dt: Float) {
        val px = player.x + player.width / 2f
        val py = player.y + player.height / 2f
        for (item in level.pickups) {
            if (item.collected) continue
            item.bobPhase += dt * 4f
            if (hypot(item.x - px, item.y - py) < 52f) {
                item.collected = true
                sound.play(RetroSoundEngine.Sfx.PICKUP)
                when (item.kind) {
                    PickupKind.MEDKIT -> {
                        player.hp = (player.hp + item.value).coerceAtMost(player.maxHp)
                        // Also patch up any close following Martian women!
                        for (r in level.refugees) {
                            if (r.alive && r.state == RefugeeState.FOLLOWING) {
                                r.hp = (r.hp + 35f).coerceAtMost(r.maxHp)
                            }
                        }
                        spawnText(item.x, item.y - 14f, "+${item.value} HP", SanctuaryEmerald)
                    }
                    PickupKind.FUEL_CELL -> {
                        player.fuel = player.maxFuel
                        spawnText(item.x, item.y - 14f, "FUEL FULL!", PlasmaCyan)
                    }
                    PickupKind.SCATTER_AMMO -> {
                        player.scatterAmmo += item.value
                        if (player.activeWeapon == WeaponType.PULSE_PISTOL) {
                            player.activeWeapon = WeaponType.SCATTER_BLASTER
                        }
                        spawnText(item.x, item.y - 14f, "+${item.value} SCATTER", SolarAmber)
                    }
                    PickupKind.RAIL_AMMO -> {
                        player.railAmmo += item.value
                        player.activeWeapon = WeaponType.ION_RAILGUN
                        spawnText(item.x, item.y - 14f, "+${item.value} RAILGUN", Color(0xFFC084FC))
                    }
                    PickupKind.EMP_PACK -> {
                        player.grenades += item.value
                        spawnText(item.x, item.y - 14f, "+${item.value} EMP", PlasmaCyanGlow)
                    }
                    PickupKind.SCRAP -> {
                        scrapCollected += item.value
                        score += item.value * 5
                        spawnText(item.x, item.y - 14f, "+${item.value} SCRAP", SolarGold)
                    }
                    PickupKind.SHIP_CORE -> {
                        coresCollected += 1
                        score += 350
                        scrapCollected += 30
                        spawnBurst(item.x, item.y, 18, PlasmaCyan, 200f)
                        spawnText(item.x, item.y - 18f, "HYPER-CORE $coresCollected/4!", PlasmaCyanGlow)
                        showBanner("SHIP HYPER-CORE RECOVERED ($coresCollected/${mission.targetCount})", 2.4f)
                    }
                }
            }
        }
    }

    private fun updateParticlesAndTexts(dt: Float) {
        val pit = particles.iterator()
        while (pit.hasNext()) {
            val pt = pit.next()
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.vy += 420f * pt.gravityScale * dt
            pt.life -= dt
            if (pt.life <= 0f) pit.remove()
        }
        val tit = floatingTexts.iterator()
        while (tit.hasNext()) {
            val ft = tit.next()
            ft.y -= 36f * dt
            ft.life -= dt
            if (ft.life <= 0f) tit.remove()
        }
    }

    private fun updateAmbientSmoke() {
        // Gentle smoke rising from Zreta's crashed ship
        for (prop in level.props) {
            if (prop.type == PropType.CRASHED_SHIP && rng.nextFloat() < 0.16f) {
                particles += Particle(
                    x = prop.x + prop.width * 0.58f + (rng.nextFloat() - 0.5f) * 24f,
                    y = prop.y - prop.height * 0.58f,
                    vx = 18f + rng.nextFloat() * 20f,
                    vy = -48f - rng.nextFloat() * 35f,
                    size = 7f + rng.nextFloat() * 6f,
                    color = if (rng.nextFloat() < 0.25f) SolarAmber else Color(0xFF5A4542),
                    life = 0.9f,
                    maxLife = 0.9f,
                    gravityScale = -0.05f
                )
            } else if (prop.type == PropType.CAMPFIRE && rng.nextFloat() < 0.35f) {
                particles += Particle(
                    x = prop.x + prop.width * 0.5f + (rng.nextFloat() - 0.5f) * 14f,
                    y = prop.y - 14f,
                    vx = (rng.nextFloat() - 0.5f) * 20f,
                    vy = -55f - rng.nextFloat() * 35f,
                    size = 5f,
                    color = if (rng.nextBoolean()) SolarAmber else SanctuaryEmerald,
                    life = 0.5f,
                    maxLife = 0.5f,
                    gravityScale = -0.05f
                )
            }
        }
    }

    private fun updateBossArenaResupply(dt: Float) {
        if (mission.objectiveType != MissionObjectiveType.DEFEAT_CORE_TITAN) return
        bossResupplyTimer -= dt
        if (bossResupplyTimer <= 0f) {
            bossResupplyTimer = 15f
            val x = 420f + rng.nextFloat() * 1620f
            val kind = if (player.hp < player.maxHp * 0.6f) PickupKind.MEDKIT
            else if (rng.nextBoolean()) PickupKind.RAIL_AMMO else PickupKind.SCATTER_AMMO
            level.pickups += PickupEntity(
                id = nextDynamicId++,
                kind = kind,
                x = x,
                y = level.groundY - 26f,
                value = if (kind == PickupKind.MEDKIT) 45 else 8
            )
            spawnText(x, level.groundY - 48f, "SUPPLY DROP!", SanctuaryEmerald)
        }
    }

    private fun checkVictoryConditions() {
        val won = when (mission.objectiveType) {
            MissionObjectiveType.ESCORT_TO_CAVE ->
                rescuedCount >= mission.targetCount
            MissionObjectiveType.COLLECT_SHIP_CORES ->
                coresCollected >= mission.targetCount
            MissionObjectiveType.DESTROY_MINING_RIGS ->
                drillsDestroyed >= mission.targetCount
            MissionObjectiveType.DEFEAT_CORE_TITAN ->
                level.enemies.none { it.kind == EnemyKind.BOSS_TITAN && it.alive }
        }
        if (won) {
            val hpBonus = (player.hp * 4).toInt()
            val timeBonus = ((240 - worldTime.toInt()).coerceAtLeast(0)) * 3
            val finalScore = score + hpBonus + timeBonus + 500
            val rewardScrap = ((mission.rewardScrap + scrapCollected) * progress.difficulty.scrapBonusMult).toInt()
            val stars = when {
                player.hp >= player.maxHp * 0.55f && worldTime < 155f -> 3
                player.hp >= player.maxHp * 0.25f -> 2
                else -> 1
            }
            val newlyUnlockedCodex = if (!progress.isMissionCompleted(mission.index)) {
                CampaignRepository.codexEntries.firstOrNull { it.id == mission.unlocksCodexId }?.title
            } else null

            sound.play(RetroSoundEngine.Sfx.VICTORY)
            outcomeResult = MissionResult(
                missionIndex = mission.index,
                victory = true,
                stars = stars,
                score = finalScore,
                scrapEarned = rewardScrap,
                enemiesDefeated = enemiesDefeated,
                rescuedCount = rescuedCount,
                timeSeconds = worldTime.toInt(),
                unlockedCodexTitle = newlyUnlockedCodex
            )
        }
    }

    private fun triggerFailure(reason: String) {
        if (outcomeResult != null) return
        failureReason = reason
        sound.play(RetroSoundEngine.Sfx.DEFEAT)
        outcomeResult = MissionResult(
            missionIndex = mission.index,
            victory = false,
            stars = 0,
            score = score,
            scrapEarned = (scrapCollected / 2).coerceAtLeast(10), // salvage consolation!
            enemiesDefeated = enemiesDefeated,
            rescuedCount = rescuedCount,
            timeSeconds = worldTime.toInt()
        )
    }

    fun buildHudSnapshot(): HudSnapshot {
        val weaponAmmo = when (player.activeWeapon) {
            WeaponType.PULSE_PISTOL -> "INF"
            WeaponType.SCATTER_BLASTER -> player.scatterAmmo.toString()
            WeaponType.ION_RAILGUN -> player.railAmmo.toString()
        }
        val following = level.refugees.count { it.alive && it.state == RefugeeState.FOLLOWING }
        val waiting = level.refugees.count { it.alive && it.state == RefugeeState.WAITING }

        val (objLabel, objSub, dirHint) = when (mission.objectiveType) {
            MissionObjectiveType.ESCORT_TO_CAVE -> {
                val distMeters = ((level.safeZoneX - player.x) / 10f).toInt().coerceAtLeast(0)
                val nextWaiting = level.refugees.firstOrNull { it.alive && it.state == RefugeeState.WAITING }
                val sub = when {
                    waiting > 0 && following == 0 -> "FIND MARTIAN WOMAN ->"
                    following > 0 && waiting > 0 -> "FOLLOWING $following • CAVE ${distMeters}m"
                    else -> "LEAD TO SAFE CAVE (${distMeters}m)"
                }
                val hint = if (following > 0) 1
                else if (nextWaiting != null) (if (nextWaiting.x > player.x) 1 else -1)
                else 1
                Triple("RESCUED $rescuedCount/${mission.targetCount}", sub, hint)
            }
            MissionObjectiveType.COLLECT_SHIP_CORES -> {
                val nextCore = level.pickups.filter { !it.collected && it.kind == PickupKind.SHIP_CORE }
                    .minByOrNull { abs(it.x - player.x) }
                val hint = if (nextCore != null) (if (nextCore.x > player.x) 1 else -1) else 0
                Triple("CORES $coresCollected/${mission.targetCount}", "SALVAGE SHIP HYPER-CORES", hint)
            }
            MissionObjectiveType.DESTROY_MINING_RIGS -> {
                val nextRig = level.drills.filter { !it.destroyed }
                    .minByOrNull { abs(it.x - player.x) }
                val hint = if (nextRig != null) (if (nextRig.x > player.x) 1 else -1) else 0
                Triple("RIGS $drillsDestroyed/${mission.targetCount}", "DESTROY CORE DRILLS", hint)
            }
            MissionObjectiveType.DEFEAT_CORE_TITAN -> {
                val boss = level.enemies.firstOrNull { it.kind == EnemyKind.BOSS_TITAN && it.alive }
                val hint = if (boss != null) (if (boss.x > player.x) 1 else -1) else 0
                Triple("PHASE ${boss?.bossPhase ?: 3}/3", "ELDERS SAFE: $rescuedCount/2", hint)
            }
        }

        val boss = level.enemies.firstOrNull { it.kind == EnemyKind.BOSS_TITAN && it.alive }

        val dots = buildList {
            if (mission.objectiveType == MissionObjectiveType.ESCORT_TO_CAVE || level.refugees.isNotEmpty()) {
                add(RadarDot((level.safeZoneX / level.worldWidth).coerceIn(0f, 1f), RadarDotKind.SAFE_ZONE))
            }
            for (r in level.refugees) {
                if (r.alive && r.state != RefugeeState.RESCUED) {
                    add(RadarDot((r.x / level.worldWidth).coerceIn(0f, 1f), RadarDotKind.REFUGEE))
                }
            }
            for (p in level.pickups) {
                if (!p.collected && p.kind == PickupKind.SHIP_CORE) {
                    add(RadarDot((p.x / level.worldWidth).coerceIn(0f, 1f), RadarDotKind.OBJECTIVE))
                }
            }
            for (d in level.drills) {
                if (!d.destroyed) {
                    add(RadarDot((d.x / level.worldWidth).coerceIn(0f, 1f), RadarDotKind.OBJECTIVE))
                }
            }
            for (e in level.enemies) {
                if (!e.alive) continue
                add(
                    RadarDot(
                        (e.x / level.worldWidth).coerceIn(0f, 1f),
                        if (e.kind == EnemyKind.BOSS_TITAN) RadarDotKind.BOSS else RadarDotKind.ENEMY
                    )
                )
            }
            add(RadarDot((player.x / level.worldWidth).coerceIn(0f, 1f), RadarDotKind.PLAYER))
        }

        return HudSnapshot(
            hp = player.hp,
            maxHp = player.maxHp,
            fuel = player.fuel,
            maxFuel = player.maxFuel,
            score = score,
            scrapCollected = scrapCollected,
            activeWeapon = player.activeWeapon,
            weaponAmmoText = weaponAmmo,
            grenades = player.grenades,
            dashReadyFrac = (1f - player.dashCooldown / 1.65f).coerceIn(0f, 1f),
            objectiveType = mission.objectiveType,
            objectiveLabel = objLabel,
            objectiveSubLabel = objSub,
            refugeesFollowing = following,
            refugeesHolding = refugeesHoldingOrder,
            hasRefugees = level.refugees.any { it.alive && it.state != RefugeeState.RESCUED },
            bossHpFrac = boss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) },
            bossName = boss?.let { "JUSK-X CORE TITAN" },
            elapsedSeconds = worldTime.toInt(),
            bannerMessage = bannerText,
            radarDots = dots,
            playerNormX = (player.x / level.worldWidth).coerceIn(0f, 1f),
            worldDirectionHint = dirHint
        )
    }

    private fun triggerShake(duration: Float, intensity: Float) {
        shakeTimer = maxOf(shakeTimer, duration)
        shakeIntensity = maxOf(shakeIntensity, intensity)
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color, speed: Float) {
        for (i in 0 until count) {
            val a = rng.nextFloat() * PI.toFloat() * 2f
            val s = speed * (0.25f + rng.nextFloat() * 0.75f)
            val life = 0.2f + rng.nextFloat() * 0.35f
            particles += Particle(
                x = x,
                y = y,
                vx = cos(a) * s,
                vy = sin(a) * s - 35f,
                size = 3.5f + rng.nextFloat() * 5.5f,
                color = color,
                life = life,
                maxLife = life,
                gravityScale = 0.35f
            )
        }
    }

    private fun spawnText(x: Float, y: Float, text: String, color: Color) {
        floatingTexts += FloatingText(x, y, text, color)
    }

    private fun applyStickCurve(raw: Float, deadzone: Float): Float {
        val mag = abs(raw)
        if (mag <= deadzone) return 0f
        val norm = ((mag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
        val curved = 0.42f * norm + 0.58f * norm * norm
        return if (raw < 0f) -curved else curved
    }

    private fun lerpAngle(fromRad: Float, toRad: Float, t: Float): Float {
        val twoPi = (PI * 2.0).toFloat()
        var diff = (toRad - fromRad) % twoPi
        if (diff > PI.toFloat()) diff -= twoPi
        if (diff < -PI.toFloat()) diff += twoPi
        return fromRad + diff * t
    }

    private fun updateFacingFromAngle(p: PlayerState, angleRad: Float) {
        val c = cos(angleRad)
        // Small hysteresis deadband near straight up/down (-90° / +90°) prevents jittery flipping
        if (c > 0.08f) {
            p.facingRight = true
        } else if (c < -0.08f) {
            p.facingRight = false
        }
    }

    private fun moveTowards(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            target > current -> current + maxDelta
            else -> current - maxDelta
        }
    }
}
