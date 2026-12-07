package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProgress
import com.example.data.UpgradeType
import com.example.ui.components.RetroActionButton
import com.example.ui.components.RetroTopBar
import com.example.ui.components.SegmentedGaugeBar
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.CorpSteelDark
import com.example.ui.theme.CorpSteelLight
import com.example.ui.theme.CorpSteelMid
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsPanelElevated
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold

@Composable
fun HangarScreen(
    progress: PlayerProgress,
    feedbackMessage: String?,
    onPurchaseUpgrade: (UpgradeType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MarsVoid, Color(0xFF1F0C11), MarsVoid)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        RetroTopBar(
            title = "SHIP HANGAR",
            subtitle = "SALVAGE UPGRADES & HULL REPAIR",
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
            item {
                StarshipRepairVisualizer(repairPercent = progress.shipRepairPercent)
            }

            if (!feedbackMessage.isNullOrBlank()) {
                item {
                    val isOk = feedbackMessage.contains("UPGRADED")
                    val col = if (isOk) SanctuaryEmerald else CoreDangerRed
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(6.dp))
                            .background(col.copy(alpha = 0.16f))
                            .border(1.5.dp, col, CutCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = col
                        )
                    }
                }
            }

            items(UpgradeType.entries) { type ->
                UpgradeModuleCard(
                    type = type,
                    progress = progress,
                    onPurchase = { onPurchaseUpgrade(type) }
                )
            }
        }
    }
}

@Composable
private fun StarshipRepairVisualizer(repairPercent: Int) {
    val shape = CutCornerShape(10.dp)
    val frac = repairPercent / 100f
    val statusColor = when {
        repairPercent >= 100 -> SanctuaryEmerald
        repairPercent >= 40 -> PlasmaCyan
        else -> CoreDangerRed
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MarsPanelDark)
            .border(2.dp, statusColor.copy(alpha = 0.8f), shape)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VANGUARD-09 CRAFT",
                style = MaterialTheme.typography.titleMedium,
                color = MarsSandLight
            )
            Text(
                text = if (repairPercent >= 100) "FLIGHT READY!" else "DAMAGED • $repairPercent%",
                style = MaterialTheme.typography.labelMedium,
                color = statusColor
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(MarsVoid)
                .border(1.dp, MarsBorderRust)
        ) {
            // Blueprint grid lines
            var gx = 24f
            while (gx < size.width) {
                drawLine(PlasmaCyan.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                gx += 28f
            }
            var gy = 20f
            while (gy < size.height) {
                drawLine(PlasmaCyan.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), 1f)
                gy += 24f
            }

            // Ship tilts upright from -12° wreck -> 0° gleaming craft as repair increases!
            val tilt = -12f * (1f - frac)
            val cx = size.width * 0.5f
            val cy = size.height * 0.56f
            withTransform({ rotate(tilt, pivot = Offset(cx, cy)) }) {
                val hull = Path().apply {
                    moveTo(cx - 110f, cy + 8f)
                    lineTo(cx - 56f, cy - 34f)
                    lineTo(cx + 68f, cy - 26f)
                    lineTo(cx + 118f, cy + 4f)
                    lineTo(cx + 68f, cy + 24f)
                    lineTo(cx - 96f, cy + 24f)
                    close()
                }
                drawPath(hull, if (frac >= 0.6f) CorpSteelLight else CorpSteelMid)
                drawPath(hull, CorpSteelDark, style = Stroke(3f))
                // Thruster glow once repaired >= 40%
                if (frac >= 0.4f) {
                    drawCircle(PlasmaCyan.copy(alpha = 0.55f), 22f * frac, Offset(cx - 112f, cy + 14f))
                }
                // Cockpit glass
                drawRoundRect(
                    color = if (frac >= 0.2f) PlasmaCyan else Color(0xFF475569),
                    topLeft = Offset(cx + 22f, cy - 18f),
                    size = Size(48f, 20f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Damage crack lines fade as hull is repaired
                if (frac < 0.8f) {
                    drawLine(CoreDangerRed, Offset(cx - 12f, cy - 28f), Offset(cx + 6f, cy + 18f), 3f)
                }
                if (frac < 0.4f) {
                    drawLine(SolarAmber, Offset(cx - 55f, cy - 10f), Offset(cx - 32f, cy + 20f), 3f)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SegmentedGaugeBar(
            fraction = frac,
            fillColor = statusColor,
            label = "ORBITAL INTEGRITY",
            valueText = "$repairPercent / 100%",
            segments = 10,
            height = 12.dp
        )
    }
}

@Composable
private fun UpgradeModuleCard(
    type: UpgradeType,
    progress: PlayerProgress,
    onPurchase: () -> Unit
) {
    val level = progress.getUpgradeLevel(type)
    val isMax = level >= type.maxLevel
    val cost = progress.getUpgradeCost(type)
    val canAfford = !isMax && progress.scrap >= cost

    val (icon, accent, statLine) = when (type) {
        UpgradeType.JETPACK -> Triple(
            Icons.Filled.RocketLaunch,
            PlasmaCyan,
            "FUEL: ${progress.maxFuel.toInt()}  •  RECHARGE: ${progress.fuelRechargeRate.toInt()}/s"
        )
        UpgradeType.WEAPON -> Triple(
            Icons.Filled.Bolt,
            SolarAmber,
            "DMG: ${(progress.damageMultiplier * 100).toInt()}%  •  ROF: ${(progress.fireRateMultiplier * 100).toInt()}%"
        )
        UpgradeType.ARMOR -> Triple(
            Icons.Filled.Shield,
            SanctuaryEmerald,
            "MAX HP: ${progress.maxHp.toInt()}  •  REFUGEE AURA LV.$level"
        )
        UpgradeType.GRENADES -> Triple(
            Icons.Filled.Flare,
            Color(0xFFC084FC),
            "EMP PACKS: ${progress.startingGrenades}  •  RADIUS: ${progress.grenadeRadius.toInt()}m"
        )
        UpgradeType.SHIP_REPAIR -> Triple(
            Icons.Filled.Build,
            MarsOchre,
            "HULL REPAIRED: ${progress.shipRepairPercent}%"
        )
    }

    val shape = CutCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MarsPanelElevated)
            .border(1.5.dp, if (isMax) SanctuaryEmerald else accent.copy(alpha = 0.7f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CutCornerShape(6.dp))
                .background(MarsVoid)
                .border(1.5.dp, accent, CutCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MarsSandLight
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isMax) "MAX" else "LV.$level/${type.maxLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMax) SanctuaryEmerald else accent
                )
            }
            Text(
                text = type.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = statLine,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }

        Spacer(Modifier.width(8.dp))

        if (isMax) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Maxed",
                tint = SanctuaryEmerald,
                modifier = Modifier.size(30.dp)
            )
        } else {
            RetroActionButton(
                text = "$cost",
                subtitle = if (type == UpgradeType.SHIP_REPAIR) "REPAIR" else "UPGRADE",
                accentColor = if (canAfford) SolarGold else MarsBorderRust,
                containerColor = if (canAfford) Color(0xFF3E2908) else MarsPanelDark,
                enabled = canAfford,
                onClick = onPurchase,
                testTagName = "upgrade_${type.name.lowercase()}"
            )
        }
    }
}
