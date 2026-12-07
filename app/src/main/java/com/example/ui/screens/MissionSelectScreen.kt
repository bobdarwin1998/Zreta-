package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CampaignRepository
import com.example.data.Difficulty
import com.example.data.MissionDefinition
import com.example.data.PlayerProgress
import com.example.ui.components.RetroActionButton
import com.example.ui.components.RetroTopBar
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsCrimson
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsPanelElevated
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsTextMuted
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold

@Composable
fun MissionSelectScreen(
    progress: PlayerProgress,
    onSelectDifficulty: (Difficulty) -> Unit,
    onLaunchWithBriefing: (Int) -> Unit,
    onLaunchDirect: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(MarsVoid, Color(0xFF280B10), MarsVoid))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        RetroTopBar(
            title = "MARS SECTOR MAP",
            subtitle = "CAMPAIGN • ${progress.missionStars.values.sum()}/12 STARS",
            scrap = progress.scrap,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MarsOrbitMapBanner(progress = progress)
            }

            item {
                DifficultySelectorRow(
                    selected = progress.difficulty,
                    onSelect = onSelectDifficulty
                )
            }

            items(CampaignRepository.missions, key = { it.index }) { mission ->
                val unlocked = mission.index <= progress.highestUnlockedMission
                val stars = progress.missionStars[mission.index] ?: 0
                val bestScore = progress.missionBestScores[mission.index] ?: 0
                MissionCard(
                    mission = mission,
                    unlocked = unlocked,
                    stars = stars,
                    bestScore = bestScore,
                    onBriefingPlay = { onLaunchWithBriefing(mission.index) },
                    onQuickPlay = { onLaunchDirect(mission.index) }
                )
            }
        }
    }
}

@Composable
private fun MarsOrbitMapBanner(progress: PlayerProgress) {
    val shape = CutCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(shape)
            .background(MarsPanelDark)
            .border(1.5.dp, MarsBorderRust, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height * 0.56f
            val nodeXs = listOf(0.10f, 0.37f, 0.64f, 0.90f).map { size.width * it }
            // Stylized Martian horizon arc
            drawLine(
                color = MarsCrimson.copy(alpha = 0.45f),
                start = Offset(0f, size.height * 0.85f),
                end = Offset(size.width, size.height * 0.85f),
                strokeWidth = 2f
            )
            // Route dashed path between the 4 sector nodes
            for (i in 0 until nodeXs.lastIndex) {
                val cleared = progress.isMissionCompleted(i)
                drawLine(
                    color = if (cleared) SanctuaryEmerald else MarsBorderRust,
                    start = Offset(nodeXs[i], midY),
                    end = Offset(nodeXs[i + 1], midY),
                    strokeWidth = 3f,
                    pathEffect = if (cleared) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }
            nodeXs.forEachIndexed { idx, nx ->
                val unlocked = idx <= progress.highestUnlockedMission
                val cleared = progress.isMissionCompleted(idx)
                val col = when {
                    cleared -> SanctuaryEmerald
                    unlocked -> PlasmaCyan
                    else -> MarsBorderRust
                }
                if (unlocked) {
                    drawCircle(col.copy(alpha = 0.25f), 19f, Offset(nx, midY))
                }
                drawCircle(MarsVoid, 12f, Offset(nx, midY))
                drawCircle(col, 12f, Offset(nx, midY), style = Stroke(3f))
                if (cleared || unlocked) {
                    drawCircle(col, 5f, Offset(nx, midY))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("CANYON", style = MaterialTheme.typography.labelSmall, color = SanctuaryEmerald)
            Text("AI CRATER", style = MaterialTheme.typography.labelSmall, color = MarsOchre)
            Text("ASH RIGS", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
            Text("CITADEL", style = MaterialTheme.typography.labelSmall, color = CoreDangerRed)
        }
    }
}

@Composable
private fun DifficultySelectorRow(
    selected: Difficulty,
    onSelect: (Difficulty) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Difficulty.entries.forEach { diff ->
            val isSel = diff == selected
            val color = when (diff) {
                Difficulty.STORY -> SanctuaryEmerald
                Difficulty.RANGER -> PlasmaCyan
                Difficulty.APOCALYPSE -> CoreDangerRed
            }
            val shape = CutCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .background(if (isSel) color.copy(alpha = 0.22f) else MarsPanelDark)
                    .border(if (isSel) 2.dp else 1.dp, if (isSel) color else MarsBorderRust, shape)
                    .clickable { onSelect(diff) }
                    .testTag("difficulty_${diff.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = diff.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) color else MarsTextMuted
                    )
                    Text(
                        text = "${(diff.scrapBonusMult * 100).toInt()}% SCRAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) SolarGold else MarsTextMuted.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: MissionDefinition,
    unlocked: Boolean,
    stars: Int,
    bestScore: Int,
    onBriefingPlay: () -> Unit,
    onQuickPlay: () -> Unit
) {
    val shape = CutCornerShape(10.dp)
    val accent = when {
        !unlocked -> MarsBorderRust.copy(alpha = 0.55f)
        mission.index == 3 -> CoreDangerRed
        stars > 0 -> SanctuaryEmerald
        else -> PlasmaCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (unlocked) MarsPanelElevated.copy(alpha = 0.92f) else MarsPanelDark.copy(alpha = 0.65f))
            .border(if (unlocked) 2.dp else 1.dp, accent, shape)
            .padding(14.dp)
            .testTag("mission_card_${mission.index}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mission.code,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = mission.accentTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                    modifier = Modifier
                        .border(1.dp, SolarAmber.copy(alpha = 0.5f), CutCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (unlocked) {
                StarRatingRow(stars = stars)
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Mission locked",
                    tint = MarsTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = mission.title,
            style = MaterialTheme.typography.headlineMedium,
            color = if (unlocked) MarsSandLight else MarsTextMuted.copy(alpha = 0.6f)
        )
        Text(
            text = mission.region,
            style = MaterialTheme.typography.labelSmall,
            color = MarsOchre.copy(alpha = if (unlocked) 1f else 0.5f)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = mission.objectiveSummary,
            style = MaterialTheme.typography.bodyMedium,
            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MarsTextMuted.copy(alpha = 0.55f)
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "REWARD: +${mission.rewardScrap} SCRAP" + if (bestScore > 0) "  •  BEST: $bestScore" else "",
                style = MaterialTheme.typography.labelSmall,
                color = SolarGold.copy(alpha = if (unlocked) 1f else 0.5f)
            )
        }

        if (unlocked) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RetroActionButton(
                    text = "DEPLOY",
                    icon = Icons.Filled.PlayArrow,
                    accentColor = accent,
                    containerColor = Color(0xFF10313C),
                    onClick = onBriefingPlay,
                    modifier = Modifier.weight(1.3f),
                    testTagName = "deploy_mission_${mission.index}"
                )
                RetroActionButton(
                    text = "FAST START",
                    icon = Icons.Filled.RecordVoiceOver,
                    accentColor = MarsOchre,
                    onClick = onQuickPlay,
                    modifier = Modifier.weight(1f),
                    testTagName = "fast_start_mission_${mission.index}"
                )
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Complete OP-0${mission.index} to unlock this Martian sector.",
                style = MaterialTheme.typography.bodySmall,
                color = MarsTextMuted.copy(alpha = 0.65f)
            )
        }
    }
}
