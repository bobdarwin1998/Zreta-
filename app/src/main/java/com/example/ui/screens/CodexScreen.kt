package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CampaignRepository
import com.example.data.CodexEntry
import com.example.data.PlayerProgress
import com.example.ui.components.RetroTopBar
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsPanelElevated
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsTextMuted
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber

@Composable
fun CodexScreen(
    progress: PlayerProgress,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var expandedId by remember { mutableStateOf<String?>(CampaignRepository.codexEntries.first().id) }
    val unlockedCount = CampaignRepository.codexEntries.count { entry ->
        entry.unlockedByDefault || progress.isMissionCompleted(entry.requiredMissionIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MarsVoid, Color(0xFF1A0E16), MarsVoid)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        RetroTopBar(
            title = "LORE CODEX",
            subtitle = "DECRYPTED FILES • $unlockedCount/${CampaignRepository.codexEntries.size}",
            scrap = progress.scrap,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(CampaignRepository.codexEntries, key = { it.id }) { entry ->
                val isUnlocked = entry.unlockedByDefault || progress.isMissionCompleted(entry.requiredMissionIndex)
                val isExpanded = expandedId == entry.id
                CodexCard(
                    entry = entry,
                    unlocked = isUnlocked,
                    expanded = isExpanded,
                    onToggle = {
                        if (isUnlocked) {
                            expandedId = if (isExpanded) null else entry.id
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CodexCard(
    entry: CodexEntry,
    unlocked: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val accent = when (entry.category) {
        "HERO" -> PlasmaCyan
        "ANTAGONIST", "TOP SECRET" -> CoreDangerRed
        "DECRYPTED" -> SanctuaryEmerald
        "CLASSIFIED" -> SolarAmber
        else -> MarsOchre
    }
    val shape = CutCornerShape(8.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (unlocked) MarsPanelElevated else MarsPanelDark.copy(alpha = 0.65f))
            .border(1.5.dp, if (unlocked && expanded) accent else MarsBorderRust, shape)
            .clickable(enabled = unlocked, onClick = onToggle)
            .padding(14.dp)
            .testTag("codex_${entry.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) accent else MarsTextMuted
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (unlocked) entry.category else "ENCRYPTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) SolarAmber else MarsTextMuted.copy(alpha = 0.7f),
                        modifier = Modifier
                            .border(1.dp, (if (unlocked) accent else MarsBorderRust).copy(alpha = 0.6f), CutCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (unlocked) entry.title else "CLASSIFIED DATA FRAGMENT",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) MarsSandLight else MarsTextMuted.copy(alpha = 0.65f)
                )
            }

            if (unlocked) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = MarsTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (!unlocked) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Complete Mission OP-0${entry.requiredMissionIndex + 1} to decrypt this archive.",
                style = MaterialTheme.typography.bodySmall,
                color = MarsTextMuted.copy(alpha = 0.65f)
            )
        }

        AnimatedVisibility(visible = unlocked && expanded) {
            Column {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = entry.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
