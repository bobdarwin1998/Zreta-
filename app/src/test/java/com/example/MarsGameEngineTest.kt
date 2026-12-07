package com.example

import com.example.audio.RetroSoundEngine
import com.example.data.CampaignRepository
import com.example.data.Difficulty
import com.example.data.PlayerProgress
import com.example.game.ControlInput
import com.example.game.MarsGameEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class MarsGameEngineTest {

    private fun computeViewportWorld(widthPx: Float, heightPx: Float): Pair<Float, Float> {
        val isLandscape = widthPx > heightPx
        val targetVisibleHeight = if (isLandscape) 610f else 820f
        val minVisibleWidth = if (isLandscape) 680f else 480f
        val scaleByHeight = widthPx.let { heightPx / targetVisibleHeight }
        val scaleByWidth = widthPx / minVisibleWidth
        val viewScale = minOf(scaleByHeight, scaleByWidth).coerceIn(0.45f, 6.0f)
        val viewWorldW = (widthPx / viewScale).coerceAtLeast(1f)
        val viewWorldH = (heightPx / viewScale).coerceAtLeast(1f)
        return viewWorldW to viewWorldH
    }

    @Test
    fun allMissionsRunAcrossCommonAndExtremeViewportsWithoutCrashing() {
        val viewportsPx = listOf(
            1080f to 2400f, // Modern 20:9 phone portrait (previously crashed on frame 1!)
            1080f to 2340f, // 19.5:9 phone portrait
            1440f to 3200f, // QHD+ flagship portrait
            720f to 1280f,  // 16:9 phone portrait
            2400f to 1080f, // 20:9 phone landscape
            2560f to 1600f, // Tablet landscape
            1600f to 2560f, // Tablet portrait
            300f to 1600f,  // Extreme narrow split-screen
            100f to 100f    // Tiny multi-window
        )

        val sound = RetroSoundEngine().apply { enabled = false }

        for (mission in CampaignRepository.missions) {
            for ((wPx, hPx) in viewportsPx) {
                val (vw, vh) = computeViewportWorld(wPx, hPx)
                val progress = PlayerProgress(difficulty = Difficulty.RANGER)
                val engine = MarsGameEngine(mission, progress, sound)

                for (frame in 0 until 120) {
                    val input = when {
                        frame in 10..40 -> ControlInput(
                            moveX = 0.8f,
                            moveY = -0.8f,
                            aimX = 0.9f,
                            aimY = -0.1f,
                            aimActive = true,
                            fireHeld = true
                        )
                        frame in 41..70 -> ControlInput(
                            moveX = 0.6f,
                            moveY = 0f,
                            autoAimEnabled = true,
                            fireHeld = true
                        )
                        frame in 71..85 -> ControlInput(moveX = 0f, moveY = 0.8f) // crouch
                        else -> ControlInput()
                    }

                    if (frame == 15) engine.toggleRallyRefugees()
                    if (frame == 25) engine.triggerDash(input)
                    if (frame == 35) engine.cycleWeapon()
                    if (frame == 45) engine.throwGrenade()
                    if (frame == 55) engine.cycleWeapon()
                    if (frame == 65) engine.fireTapBurstAtWorld(engine.player.x + 250f, engine.player.y - 40f)

                    engine.step(1f / 60f, input, vw, vh)

                    assertTrue("cameraX finite for ${mission.code} ${wPx}x${hPx}", engine.cameraX.isFinite())
                    assertTrue("cameraY finite for ${mission.code} ${wPx}x${hPx}", engine.cameraY.isFinite())
                    assertTrue("player.x finite", engine.player.x.isFinite())
                    assertTrue("player.y finite", engine.player.y.isFinite())
                }

                val hud = engine.buildHudSnapshot()
                assertTrue(hud.maxHp > 0f)
                assertTrue(hud.maxFuel > 0f)
                assertTrue(hud.radarDots.isNotEmpty())
            }
        }
    }

    @Test
    fun engineHandlesRawTallWorldHeightAndInvalidViewportNumbers() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = MarsGameEngine(CampaignRepository.getMission(0), PlayerProgress(), sound)

        // Exact world height (1000f..2000f) that previously triggered empty-range coerceIn
        engine.step(0.016f, ControlInput(), 450f, 1000f)
        engine.step(0.016f, ControlInput(), 450f, 2000f)
        engine.step(0.016f, ControlInput(), 0f, 0f)
        engine.step(0.016f, ControlInput(), Float.NaN, Float.POSITIVE_INFINITY)

        assertTrue(engine.cameraX.isFinite())
        assertTrue(engine.cameraY.isFinite())
    }

    @Test
    fun joystickSensitivityScalesMovementSmoothlyAndDefaultIsControlled() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val mission = CampaignRepository.getMission(0)

        fun travelDistance(sensitivity: Float): Float {
            val engine = MarsGameEngine(mission, PlayerProgress(joystickSensitivity = sensitivity), sound)
            // Settle on ground first
            repeat(15) { engine.step(1f / 60f, ControlInput(joystickSensitivity = sensitivity), 1200f, 610f) }
            val startX = engine.player.x
            repeat(60) {
                engine.step(
                    1f / 60f,
                    ControlInput(moveX = 1.0f, joystickSensitivity = sensitivity),
                    1200f,
                    610f
                )
            }
            return engine.player.x - startX
        }

        val slowDist = travelDistance(0.45f)
        val defaultDist = travelDistance(0.75f)
        val fastDist = travelDistance(1.30f)

        assertTrue("Expected slow ($slowDist) < default ($defaultDist)", slowDist < defaultDist)
        assertTrue("Expected default ($defaultDist) < fast ($fastDist)", defaultDist < fastDist)
        assertTrue("Expected default 1s run ($defaultDist) to be calmer than old 285/s speed", defaultDist in 110f..205f)
    }

    @Test
    fun prequelCharactersAndCodexEntriesAreConnectedAndValid() {
        val allSpeakers = buildSet {
            CampaignRepository.introCutsceneLines.forEach { add(it.speaker) }
            CampaignRepository.missions.forEach { m ->
                m.briefingLines.forEach { add(it.speaker) }
                m.victoryLines.forEach { add(it.speaker) }
            }
        }
        assertTrue(com.example.data.SpeakerId.SHIFU in allSpeakers)
        assertTrue(com.example.data.SpeakerId.ARCHANA in allSpeakers)
        assertTrue(com.example.data.SpeakerId.KAN in allSpeakers)
        assertTrue(com.example.data.SpeakerId.SRETHA in allSpeakers)

        val codexIds = CampaignRepository.codexEntries.map { it.id }
        assertTrue(codexIds.size == codexIds.toSet().size)
        for (m in CampaignRepository.missions) {
            assertTrue("Missing codex id ${m.unlocksCodexId}", m.unlocksCodexId in codexIds)
        }
    }

    @Test
    fun directionalAimingSelectsMatchingPoseAndBulletSpawnsFromBarrelTip() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = MarsGameEngine(CampaignRepository.getMission(0), PlayerProgress(), sound)
        // Settle onto Martian ground
        repeat(15) { engine.step(1f / 60f, ControlInput(), 1200f, 610f) }

        val directions = listOf(
            Triple(0f, -1f, com.example.game.ZretaVisualPose.STAND_UP),
            Triple(0.7f, -0.7f, com.example.game.ZretaVisualPose.STAND_UP_DIAG),
            Triple(1f, 0f, com.example.game.ZretaVisualPose.STAND_FWD),
            Triple(0.7f, 0.7f, com.example.game.ZretaVisualPose.STAND_DOWN_DIAG),
            Triple(0f, 1f, com.example.game.ZretaVisualPose.STAND_DOWN),
            Triple(-0.7f, -0.7f, com.example.game.ZretaVisualPose.STAND_UP_DIAG),
            Triple(-1f, 0f, com.example.game.ZretaVisualPose.STAND_FWD)
        )

        for ((ax, ay, expectedPose) in directions) {
            engine.projectiles.clear()
            engine.player.isAiming = false
            engine.player.aimHoldTimer = 0f
            engine.player.fireCooldown = 0f
            engine.step(
                1f / 60f,
                ControlInput(aimX = ax, aimY = ay, aimActive = true, fireHeld = true),
                1200f,
                610f
            )
            val resolved = com.example.game.ZretaPoseResolver.resolve(engine.player)
            assertTrue("Expected $expectedPose for ($ax,$ay) got ${resolved.pose}", resolved.pose == expectedPose)

            val bullet = engine.projectiles.firstOrNull()
            assertTrue("Expected bullet spawned for ($ax,$ay)", bullet != null)
            if (bullet != null) {
                val (mx, my) = com.example.game.ZretaPoseResolver.muzzleWorldPos(engine.player)
                // After 1 frame of movement (dt = 1/60s), bullet started directly at (mx, my)
                val startX = bullet.x - bullet.vx * (1f / 60f)
                val startY = bullet.y - bullet.vy * (1f / 60f)
                assertTrue("Muzzle X mismatch: $startX vs $mx", kotlin.math.abs(startX - mx) < 1f)
                assertTrue("Muzzle Y mismatch: $startY vs $my", kotlin.math.abs(startY - my) < 1f)
            }
        }
    }
}
