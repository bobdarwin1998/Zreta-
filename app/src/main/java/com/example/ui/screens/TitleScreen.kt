package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CampaignRepository
import com.example.data.PlayerProgress
import com.example.game.MarsCanvasRenderer
import com.example.ui.components.JoystickSensitivityControl
import com.example.ui.components.RetroActionButton
import com.example.ui.components.ScrapPill
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsCrimson
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber

@Composable
fun TitleScreen(
    progress: PlayerProgress,
    renderer: MarsCanvasRenderer,
    onPlayMission: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenHangar: () -> Unit,
    onOpenCodex: () -> Unit,
    onWatchIntro: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleAutoAim: () -> Unit,
    onJoystickSensitivityChange: (Float) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    BackHandler(enabled = showSettings) { showSettings = false }
    var liveSensitivity by remember(progress.joystickSensitivity) {
        mutableFloatStateOf(progress.joystickSensitivity)
    }
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    animTime += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                last = now
            }
        }
    }

    val currentMission = CampaignRepository.getMission(progress.highestUnlockedMission)

    Box(modifier = Modifier.fillMaxSize().background(MarsVoid)) {
        // Live 32-bit Martian animated background with hovering Zreta sprite!
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderer.drawAnimatedTitleScene(this, animTime, showHoveringZreta = true)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val isWide = maxWidth > maxHeight && maxWidth > 560.dp

            // Top utility bar (offline badge, scrap, sound toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeShape = CutCornerShape(6.dp)
                Row(
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(MarsPanelDark.copy(alpha = 0.85f))
                        .border(1.dp, SanctuaryEmerald.copy(alpha = 0.7f), badgeShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        tint = SanctuaryEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.label_offline_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = SanctuaryEmerald
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScrapPill(scrap = progress.scrap)
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(MarsPanelDark.copy(alpha = 0.85f))
                            .border(1.dp, PlasmaCyan.copy(alpha = 0.7f), CutCornerShape(6.dp))
                            .testTag("title_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = PlasmaCyan
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(MarsPanelDark.copy(alpha = 0.85f))
                            .border(1.dp, MarsBorderRust, CutCornerShape(6.dp))
                            .testTag("title_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (progress.soundEnabled) PlasmaCyan else MarsOchre
                        )
                    }
                }
            }

            if (isWide) {
                // Landscape / Tablet canonical split layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 56.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        TitleHeaderBlock(alignCenter = false)
                        ShipRepairStrip(progress = progress)
                    }

                    Column(
                        modifier = Modifier.width(300.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuButtonsStack(
                            nextMissionSubtitle = "${currentMission.code}: ${currentMission.title}",
                            onPlayMission = onPlayMission,
                            onOpenMissions = onOpenMissions,
                            onOpenHangar = onOpenHangar,
                            onOpenCodex = onOpenCodex,
                            onWatchIntro = onWatchIntro
                        )
                    }
                }
            } else {
                // Portrait handheld layout — clear middle space showcases hovering Zreta sprite!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .align(Alignment.Center)
                        .padding(top = 56.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TitleHeaderBlock(alignCenter = true)

                    // Window showcasing the hovering animated Zreta sprite
                    Spacer(modifier = Modifier.weight(1f))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ShipRepairStrip(progress = progress)
                        MenuButtonsStack(
                            nextMissionSubtitle = "${currentMission.code}: ${currentMission.title}",
                            onPlayMission = onPlayMission,
                            onOpenMissions = onOpenMissions,
                            onOpenHangar = onOpenHangar,
                            onOpenCodex = onOpenCodex,
                            onWatchIntro = onWatchIntro
                        )
                        Text(
                            text = stringResource(R.string.label_controls_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MarsSandLight.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        if (showSettings) {
            val modalShape = CutCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xC00A0305))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .clip(modalShape)
                        .background(MarsPanelDark)
                        .border(2.dp, PlasmaCyan, modalShape)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_settings),
                        style = MaterialTheme.typography.titleLarge,
                        color = PlasmaCyan,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Missions launch automatically in Landscape mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MarsSandLight.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    JoystickSensitivityControl(
                        sensitivity = liveSensitivity,
                        onSensitivityChange = { next ->
                            liveSensitivity = next
                            onJoystickSensitivityChange(next)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RetroActionButton(
                            text = if (progress.autoAimEnabled) "AUTO-AIM: ON" else "AUTO-AIM: OFF",
                            icon = Icons.Filled.GpsFixed,
                            accentColor = if (progress.autoAimEnabled) SanctuaryEmerald else MarsOchre,
                            onClick = onToggleAutoAim,
                            modifier = Modifier.weight(1f),
                            testTagName = "settings_auto_aim_button"
                        )
                        RetroActionButton(
                            text = if (progress.soundEnabled) "SFX: ON" else "SFX: OFF",
                            icon = if (progress.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            accentColor = if (progress.soundEnabled) PlasmaCyan else MarsOchre,
                            onClick = onToggleSound,
                            modifier = Modifier.weight(1f),
                            testTagName = "settings_sound_button"
                        )
                    }
                    RetroActionButton(
                        text = stringResource(R.string.btn_done),
                        icon = Icons.Filled.Check,
                        accentColor = SanctuaryEmerald,
                        containerColor = Color(0xFF0E3B2B),
                        onClick = { showSettings = false },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "settings_done_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleHeaderBlock(alignCenter: Boolean) {
    val align = if (alignCenter) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (alignCenter) TextAlign.Center else TextAlign.Start
    Column(horizontalAlignment = align) {
        Text(
            text = "ZRETA'S",
            style = MaterialTheme.typography.displayLarge,
            color = PlasmaCyan,
            textAlign = textAlign
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "MARS ADVENTURE",
            style = MaterialTheme.typography.displayMedium,
            color = MarsSandLight,
            textAlign = textAlign
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .clip(CutCornerShape(4.dp))
                .background(CoreDangerRed.copy(alpha = 0.22f))
                .border(1.dp, MarsCrimson, CutCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.game_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = SolarAmber,
                textAlign = textAlign
            )
        }
    }
}

@Composable
private fun ShipRepairStrip(progress: PlayerProgress) {
    val totalStars = progress.missionStars.values.sum()
    val shape = CutCornerShape(6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MarsPanelDark.copy(alpha = 0.88f))
            .border(1.dp, MarsBorderRust, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "SHIP HULL: ${progress.shipRepairPercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = PlasmaCyan
            )
            Text(
                text = "RESCUED: ${progress.totalRescued}  •  STARS: $totalStars/12",
                style = MaterialTheme.typography.bodySmall,
                color = MarsSandLight.copy(alpha = 0.85f)
            )
        }
        Text(
            text = progress.difficulty.label,
            style = MaterialTheme.typography.labelSmall,
            color = SolarAmber,
            modifier = Modifier
                .border(1.dp, SolarAmber.copy(alpha = 0.7f), CutCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MenuButtonsStack(
    nextMissionSubtitle: String,
    onPlayMission: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenHangar: () -> Unit,
    onOpenCodex: () -> Unit,
    onWatchIntro: () -> Unit
) {
    RetroActionButton(
        text = stringResource(R.string.btn_play_mission),
        subtitle = nextMissionSubtitle,
        icon = Icons.Filled.PlayArrow,
        accentColor = PlasmaCyan,
        containerColor = Color(0xFF0A3A47),
        onClick = onPlayMission,
        modifier = Modifier.fillMaxWidth(),
        testTagName = "play_mission_button"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RetroActionButton(
            text = stringResource(R.string.btn_missions),
            icon = Icons.Filled.Map,
            accentColor = MarsOchre,
            onClick = onOpenMissions,
            modifier = Modifier.weight(1f),
            testTagName = "missions_button"
        )
        RetroActionButton(
            text = stringResource(R.string.btn_hangar),
            icon = Icons.Filled.Build,
            accentColor = SolarAmber,
            onClick = onOpenHangar,
            modifier = Modifier.weight(1f),
            testTagName = "hangar_button"
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RetroActionButton(
            text = stringResource(R.string.btn_codex),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            accentColor = SanctuaryEmerald,
            onClick = onOpenCodex,
            modifier = Modifier.weight(1f),
            testTagName = "codex_button"
        )
        RetroActionButton(
            text = stringResource(R.string.btn_story_intro),
            icon = Icons.Filled.Movie,
            accentColor = CoreDangerRed,
            onClick = onWatchIntro,
            modifier = Modifier.weight(1f),
            testTagName = "watch_intro_button"
        )
    }
}
