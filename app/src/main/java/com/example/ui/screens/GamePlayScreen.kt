package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.RetroSoundEngine
import com.example.data.CampaignRepository
import com.example.data.MissionResult
import com.example.data.PlayerProgress
import com.example.game.ControlInput
import com.example.game.HudSnapshot
import com.example.game.MarsCanvasRenderer
import com.example.game.MarsGameEngine
import com.example.ui.components.CompactTacticalRadar
import com.example.ui.components.JoystickSensitivityControl
import com.example.ui.components.MiniMilitiaJoystick
import com.example.ui.components.RetroActionButton
import com.example.ui.components.SegmentedGaugeBar
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.PlasmaCyanGlow
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private class MutableInputHolder {
    var moveX = 0f
    var moveY = 0f
    var aimX = 0f
    var aimY = 0f
    var aimActive = false
    var fireHeld = false
    var autoAim = false
    var joystickSensitivity = 0.75f

    fun snapshot() = ControlInput(
        moveX = moveX,
        moveY = moveY,
        aimX = aimX,
        aimY = aimY,
        aimActive = aimActive,
        fireHeld = fireHeld,
        autoAimEnabled = autoAim,
        joystickSensitivity = joystickSensitivity
    )
}

@Composable
fun GamePlayScreen(
    missionIndex: Int,
    runNonce: Int,
    progress: PlayerProgress,
    renderer: MarsCanvasRenderer,
    soundEngine: RetroSoundEngine,
    onToggleSound: () -> Unit,
    onToggleAutoAim: () -> Unit,
    onJoystickSensitivityChange: (Float) -> Unit,
    onMissionFinished: (MissionResult) -> Unit,
    onRetry: () -> Unit,
    onVictoryContinue: () -> Unit,
    onOpenHangar: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    // Lock active combat missions to landscape mode, restoring adaptive orientation when exiting.
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }

    val mission = remember(missionIndex) { CampaignRepository.getMission(missionIndex) }
    val engine = remember(missionIndex, runNonce) {
        MarsGameEngine(mission, progress, soundEngine)
    }
    val inputHolder = remember(missionIndex, runNonce) { MutableInputHolder() }
    var liveSensitivity by remember(progress.joystickSensitivity) {
        mutableFloatStateOf(progress.joystickSensitivity)
    }
    inputHolder.autoAim = progress.autoAimEnabled
    inputHolder.joystickSensitivity = liveSensitivity

    var frameTick by remember { mutableLongStateOf(0L) }
    var hud by remember(missionIndex, runNonce) { mutableStateOf(engine.buildHudSnapshot()) }
    var paused by remember(missionIndex, runNonce) { mutableStateOf(false) }
    var reportedOutcome by remember(missionIndex, runNonce) { mutableStateOf(false) }
    var outcome by remember(missionIndex, runNonce) { mutableStateOf<MissionResult?>(null) }

    engine.isPaused = paused

    BackHandler {
        if (outcome != null) {
            onExitToMenu()
        } else {
            paused = !paused
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MarsVoid)
    ) {
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val canvasHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val isLandscape = maxWidth > maxHeight

        // Responsive world zoom: keeps generous side-scrolling visibility across phones, tall 20:9 displays, foldables, and tablets
        val targetVisibleHeight = if (isLandscape) 610f else 820f
        val minVisibleWidth = if (isLandscape) 680f else 480f
        val scaleByHeight = canvasHeightPx / targetVisibleHeight
        val scaleByWidth = canvasWidthPx / minVisibleWidth
        val viewScale = minOf(scaleByHeight, scaleByWidth).coerceIn(0.45f, 6.0f)
        val viewWorldW = (canvasWidthPx / viewScale).coerceAtLeast(1f)
        val viewWorldH = (canvasHeightPx / viewScale).coerceAtLeast(1f)

        // Fixed-timestep 60fps simulation loop
        LaunchedEffect(engine, viewWorldW, viewWorldH) {
            var lastNanos = 0L
            var hudAccum = 0f
            while (true) {
                withFrameNanos { now ->
                    if (lastNanos != 0L) {
                        val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                        engine.step(dt, inputHolder.snapshot(), viewWorldW, viewWorldH)
                        hudAccum += dt
                        if (hudAccum >= 0.06f) {
                            hudAccum = 0f
                            hud = engine.buildHudSnapshot()
                        }
                        val res = engine.outcomeResult
                        if (res != null && !reportedOutcome) {
                            reportedOutcome = true
                            outcome = res
                            hud = engine.buildHudSnapshot()
                            onMissionFinished(res)
                        }
                    }
                    lastNanos = now
                    frameTick = now
                }
            }
        }

        // 1. Live 32-bit Mars Action Canvas (also supports tap-anywhere burst fire!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(engine, viewScale) {
                    detectTapGestures { offset ->
                        val wx = engine.cameraX + offset.x / viewScale
                        val wy = engine.cameraY + offset.y / viewScale
                        engine.fireTapBurstAtWorld(wx, wy)
                    }
                }
        ) {
            // Read frameTick inside draw block to invalidate smoothly every vsync
            val tick = frameTick
            if (tick >= 0L) {
                renderer.drawWorld(this, engine, viewScale)
            }
        }

        // 2. Top Tactical HUD (respects camera notch / status bar insets)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left cluster: Zreta HP & Jetpack Fuel gauges
                Column(
                    modifier = Modifier
                        .widthIn(min = 128.dp, max = 180.dp)
                        .weight(1f, fill = false)
                        .clip(CutCornerShape(6.dp))
                        .background(MarsVoid.copy(alpha = 0.72f))
                        .border(1.dp, MarsBorderRust, CutCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SegmentedGaugeBar(
                        fraction = hud.hp / hud.maxHp.coerceAtLeast(1f),
                        fillColor = if (hud.hp < hud.maxHp * 0.3f) CoreDangerRed else SanctuaryEmerald,
                        label = "HP",
                        valueText = "${hud.hp.toInt()}/${hud.maxHp.toInt()}",
                        segments = 10,
                        height = 8.dp
                    )
                    val safeMaxFuel = hud.maxFuel.coerceAtLeast(1f)
                    SegmentedGaugeBar(
                        fraction = hud.fuel / safeMaxFuel,
                        fillColor = PlasmaCyan,
                        label = "JET FUEL",
                        valueText = "${(hud.fuel / safeMaxFuel * 100f).toInt()}%",
                        segments = 10,
                        height = 8.dp
                    )
                }

                Spacer(Modifier.width(6.dp))

                // Center cluster: Objective tracker + Score/Scrap
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CutCornerShape(6.dp))
                        .background(MarsVoid.copy(alpha = 0.74f))
                        .border(1.dp, SolarAmber.copy(alpha = 0.7f), CutCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = hud.objectiveLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = SanctuaryEmerald,
                        maxLines = 1
                    )
                    Text(
                        text = hud.objectiveSubLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MarsSandLight,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "PTS ${hud.score} • +${hud.scrapCollected} SCRAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGold,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.width(6.dp))

                // Right cluster: Auto-Aim chip, Sound toggle, Pause
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudMiniIconButton(
                        icon = Icons.Filled.GpsFixed,
                        contentDescription = stringResource(R.string.cd_auto_aim),
                        active = progress.autoAimEnabled,
                        activeColor = SanctuaryEmerald,
                        onClick = onToggleAutoAim,
                        testTagName = "hud_auto_aim_button"
                    )
                    if (isLandscape) {
                        HudMiniIconButton(
                            icon = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            active = progress.soundEnabled,
                            activeColor = PlasmaCyan,
                            onClick = onToggleSound,
                            testTagName = "hud_sound_button"
                        )
                    }
                    HudMiniIconButton(
                        icon = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        active = paused,
                        activeColor = SolarAmber,
                        onClick = { paused = !paused },
                        testTagName = "hud_pause_button"
                    )
                }
            }

            // Compact horizontal mini-radar strip
            CompactTacticalRadar(
                dots = hud.radarDots,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )

            // Boss HP bar (Mission 4)
            val bossFrac = hud.bossHpFrac
            val bossName = hud.bossName
            if (bossFrac != null && bossName != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .background(MarsVoid.copy(alpha = 0.85f))
                        .border(1.5.dp, CoreDangerRed, CutCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    SegmentedGaugeBar(
                        fraction = bossFrac,
                        fillColor = CoreDangerRed,
                        label = bossName,
                        valueText = "${(bossFrac * 100).toInt()}%",
                        segments = 18,
                        height = 10.dp
                    )
                }
            }

            // Dynamic event banner message
            val banner = hud.bannerMessage
            if (!banner.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CutCornerShape(4.dp))
                        .background(MarsPanelDark.copy(alpha = 0.86f))
                        .border(1.dp, PlasmaCyan.copy(alpha = 0.75f), CutCornerShape(4.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelSmall,
                        color = PlasmaCyanGlow,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 3. Bottom Ergonomic Mini Militia Dual-Stick Controls + Tactical Action Strip
        if (outcome == null && !paused) {
            val stickSize = if (isLandscape) 122.dp else 130.dp
            val actionStrip: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hud.hasRefugees) {
                        TacticalChipButton(
                            label = if (hud.refugeesHolding) "FOLLOW" else "HOLD",
                            sub = "SIGNAL",
                            icon = Icons.Filled.Campaign,
                            accent = if (hud.refugeesHolding) SolarAmber else SanctuaryEmerald,
                            onClick = { engine.toggleRallyRefugees() },
                            testTagName = "action_rally_button"
                        )
                    }
                    TacticalChipButton(
                        label = "DASH",
                        sub = if (hud.dashReadyFrac >= 0.99f) "READY" else "${(hud.dashReadyFrac * 100).toInt()}%",
                        icon = Icons.Filled.RocketLaunch,
                        accent = if (hud.dashReadyFrac >= 0.99f) PlasmaCyan else MarsBorderRust,
                        onClick = { engine.triggerDash(inputHolder.snapshot()) },
                        testTagName = "action_dash_button"
                    )
                    TacticalChipButton(
                        label = hud.activeWeapon.shortCode,
                        sub = hud.weaponAmmoText,
                        icon = Icons.Filled.SwapHoriz,
                        accent = SolarAmber,
                        onClick = { engine.cycleWeapon() },
                        testTagName = "action_weapon_button"
                    )
                    TacticalChipButton(
                        label = "EMP",
                        sub = "x${hud.grenades}",
                        icon = Icons.Filled.Flare,
                        accent = if (hud.grenades > 0) Color(0xFFC084FC) else MarsBorderRust,
                        onClick = { engine.throwGrenade() },
                        testTagName = "action_grenade_button"
                    )
                }
            }

            if (isLandscape) {
                // Wide landscape ergonomic bar: sticks anchored in corners, action chips neatly centered between them
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    MiniMilitiaJoystick(
                        size = stickSize,
                        accentColor = PlasmaCyan,
                        isJetpackStick = true,
                        onChange = { x, y, _, _ ->
                            inputHolder.moveX = x
                            inputHolder.moveY = y
                        },
                        testTagName = "left_jetpack_joystick"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        actionStrip()
                    }
                    MiniMilitiaJoystick(
                        size = stickSize,
                        accentColor = SolarAmber,
                        isJetpackStick = false,
                        onChange = { x, y, active, outer ->
                            inputHolder.aimX = x
                            inputHolder.aimY = y
                            inputHolder.aimActive = active
                            inputHolder.fireHeld = outer
                        },
                        testTagName = "right_aim_joystick"
                    )
                }
            } else {
                // Fallback stacked layout during transient portrait measurements
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    actionStrip()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        MiniMilitiaJoystick(
                            size = stickSize,
                            accentColor = PlasmaCyan,
                            isJetpackStick = true,
                            onChange = { x, y, _, _ ->
                                inputHolder.moveX = x
                                inputHolder.moveY = y
                            },
                            testTagName = "left_jetpack_joystick"
                        )
                        MiniMilitiaJoystick(
                            size = stickSize,
                            accentColor = SolarAmber,
                            isJetpackStick = false,
                            onChange = { x, y, active, outer ->
                                inputHolder.aimX = x
                                inputHolder.aimY = y
                                inputHolder.aimActive = active
                                inputHolder.fireHeld = outer
                            },
                            testTagName = "right_aim_joystick"
                        )
                    }
                }
            }
        }

        // 4. Pause Overlay (includes live Joystick Sensitivity tuning)
        if (paused && outcome == null) {
            GameOverlayCard(
                title = stringResource(R.string.label_paused),
                subtitle = "${mission.code} • ${mission.title}",
                accent = SolarAmber
            ) {
                JoystickSensitivityControl(
                    sensitivity = liveSensitivity,
                    onSensitivityChange = { next ->
                        liveSensitivity = next
                        inputHolder.joystickSensitivity = next
                        onJoystickSensitivityChange(next)
                    }
                )
                Spacer(Modifier.height(4.dp))
                RetroActionButton(
                    text = stringResource(R.string.btn_resume),
                    icon = Icons.Filled.PlayArrow,
                    accentColor = PlasmaCyan,
                    containerColor = Color(0xFF0A3A47),
                    onClick = { paused = false },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "pause_resume_button"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RetroActionButton(
                        text = if (progress.soundEnabled) "SFX: ON" else "SFX: OFF",
                        icon = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        accentColor = MarsOchre,
                        onClick = onToggleSound,
                        modifier = Modifier.weight(1f),
                        testTagName = "pause_sound_button"
                    )
                    RetroActionButton(
                        text = if (progress.autoAimEnabled) "AIM: AUTO" else "AIM: MAN",
                        icon = Icons.Filled.GpsFixed,
                        accentColor = if (progress.autoAimEnabled) SanctuaryEmerald else MarsOchre,
                        onClick = onToggleAutoAim,
                        modifier = Modifier.weight(1f),
                        testTagName = "pause_auto_aim_button"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RetroActionButton(
                        text = "RETRY",
                        icon = Icons.Filled.Refresh,
                        accentColor = SolarAmber,
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        testTagName = "pause_restart_button"
                    )
                    RetroActionButton(
                        text = "MENU",
                        icon = Icons.Filled.Home,
                        accentColor = CoreDangerRed,
                        onClick = onExitToMenu,
                        modifier = Modifier.weight(1f),
                        testTagName = "pause_exit_button"
                    )
                }
            }
        }

        // 5. Mission Outcome (Victory / Defeat) Overlay
        val finalResult = outcome
        if (finalResult != null) {
            if (finalResult.victory) {
                GameOverlayCard(
                    title = stringResource(R.string.label_victory),
                    subtitle = "${mission.code} • ${mission.title}",
                    accent = SanctuaryEmerald
                ) {
                    StarRatingRow(stars = finalResult.stars, starSize = 34.dp)
                    Spacer(Modifier.height(10.dp))
                    StatSummaryGrid(result = finalResult)
                    if (finalResult.unlockedCodexTitle != null) {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(SanctuaryEmerald.copy(alpha = 0.16f))
                                .border(1.dp, SanctuaryEmerald, CutCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "CODEX UNLOCKED: ${finalResult.unlockedCodexTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SanctuaryEmerald,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val hasNext = mission.index + 1 < CampaignRepository.missions.size
                    RetroActionButton(
                        text = if (hasNext) "STORY & NEXT MISSION" else "WATCH FINALE",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        accentColor = SanctuaryEmerald,
                        containerColor = Color(0xFF0E3B2B),
                        onClick = onVictoryContinue,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "victory_continue_button"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RetroActionButton(
                            text = "HANGAR",
                            icon = Icons.Filled.Build,
                            accentColor = SolarGold,
                            onClick = onOpenHangar,
                            modifier = Modifier.weight(1f),
                            testTagName = "victory_hangar_button"
                        )
                        RetroActionButton(
                            text = "REPLAY",
                            icon = Icons.Filled.Refresh,
                            accentColor = PlasmaCyan,
                            onClick = onRetry,
                            modifier = Modifier.weight(1f),
                            testTagName = "victory_replay_button"
                        )
                    }
                }
            } else {
                GameOverlayCard(
                    title = stringResource(R.string.label_defeat),
                    subtitle = engine.failureReason,
                    accent = CoreDangerRed
                ) {
                    StatSummaryGrid(result = finalResult)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Salvage recovered: +${finalResult.scrapEarned} SCRAP kept for Ship Hangar upgrades!",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolarGold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    RetroActionButton(
                        text = stringResource(R.string.btn_restart),
                        icon = Icons.Filled.Refresh,
                        accentColor = PlasmaCyan,
                        containerColor = Color(0xFF0A3A47),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "defeat_retry_button"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RetroActionButton(
                            text = "UPGRADE",
                            icon = Icons.Filled.Build,
                            accentColor = SolarAmber,
                            onClick = onOpenHangar,
                            modifier = Modifier.weight(1f),
                            testTagName = "defeat_hangar_button"
                        )
                        RetroActionButton(
                            text = "MENU",
                            icon = Icons.Filled.Home,
                            accentColor = MarsOchre,
                            onClick = onExitToMenu,
                            modifier = Modifier.weight(1f),
                            testTagName = "defeat_menu_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMiniIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    val shape = CutCornerShape(6.dp)
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(if (active) activeColor.copy(alpha = 0.25f) else MarsVoid.copy(alpha = 0.72f))
            .border(1.5.dp, if (active) activeColor else MarsBorderRust, shape)
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeColor else MarsSandLight,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TacticalChipButton(
    label: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    val shape = CutCornerShape(6.dp)
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 62.dp, minHeight = 48.dp)
            .clip(shape)
            .background(MarsVoid.copy(alpha = 0.78f))
            .border(1.5.dp, accent, shape)
            .clickable(onClick = onClick)
            .testTag(testTagName)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MarsSandLight, maxLines = 1)
            Text(text = sub, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun GameOverlayCard(
    title: String,
    subtitle: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    val shape = CutCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A0305))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(shape)
                .background(MarsPanelDark)
                .border(2.5.dp, accent, shape)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MarsSandLight,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun StatSummaryGrid(result: MissionResult) {
    val shape = CutCornerShape(6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MarsVoid.copy(alpha = 0.8f))
            .border(1.dp, MarsBorderRust, shape)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatCell("SCORE", result.score.toString(), PlasmaCyan)
        StatCell("SCRAP", "+${result.scrapEarned}", SolarGold)
        StatCell("FOES", result.enemiesDefeated.toString(), CoreDangerRed)
        StatCell("TIME", "${result.timeSeconds}s", SanctuaryEmerald)
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MarsSandLight.copy(alpha = 0.75f))
    }
}
