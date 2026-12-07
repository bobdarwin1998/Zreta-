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
}
