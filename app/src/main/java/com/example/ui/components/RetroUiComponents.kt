package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.RadarDot
import com.example.game.RadarDotKind
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsPanelElevated
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.StarEmpty
import com.example.ui.theme.StarGold
import kotlin.math.hypot

@Composable
fun RetroActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = PlasmaCyan,
    containerColor: Color = MarsPanelElevated,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    testTagName: String = "retro_button"
) {
    val shape = CutCornerShape(8.dp)
    val effectiveAccent = if (enabled) accentColor else MarsBorderRust.copy(alpha = 0.5f)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            listOf(
                containerColor.copy(alpha = 0.96f),
                MarsVoid.copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.verticalGradient(listOf(MarsPanelDark.copy(alpha = 0.6f), MarsVoid.copy(alpha = 0.6f)))
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
            .clip(shape)
            .background(bgBrush)
            .border(2.dp, effectiveAccent, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTagName)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accentColor else contentColor.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(horizontalAlignment = if (icon != null) Alignment.Start else Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) accentColor.copy(alpha = 0.9f) else contentColor.copy(alpha = 0.35f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RetroTopBar(
    title: String,
    scrap: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MarsPanelDark.copy(alpha = 0.95f))
            .border(width = 1.dp, color = MarsBorderRust)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("top_bar_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = PlasmaCyan
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MarsOchre,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        ScrapPill(scrap = scrap)
    }
}

@Composable
fun ScrapPill(scrap: Int, modifier: Modifier = Modifier) {
    val shape = CutCornerShape(6.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MarsVoid.copy(alpha = 0.85f))
            .border(1.5.dp, SolarGold.copy(alpha = 0.85f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Build,
            contentDescription = null,
            tint = SolarGold,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$scrap",
            style = MaterialTheme.typography.labelMedium,
            color = SolarGold
        )
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 18.dp
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..3) {
            val earned = i <= stars
            Icon(
                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (earned) StarGold else StarEmpty,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun SegmentedGaugeBar(
    fraction: Float,
    fillColor: Color,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    segments: Int = 12,
    height: Dp = 10.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fillColor)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(2.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(Color(0xCC0D0507))
                .border(1.dp, fillColor.copy(alpha = 0.65f))
        ) {
            val pad = 2f
            val gap = 2f
            val segW = (size.width - pad * 2 - gap * (segments - 1)) / segments
            val filledCount = (clamped * segments)
            for (i in 0 until segments) {
                val x = pad + i * (segW + gap)
                val segAlpha = (filledCount - i).coerceIn(0f, 1f)
                drawRect(
                    color = if (segAlpha > 0.05f) fillColor.copy(alpha = 0.28f + 0.72f * segAlpha)
                    else Color(0xFF281216),
                    topLeft = Offset(x, pad),
                    size = Size(segW.coerceAtLeast(1f), (size.height - pad * 2).coerceAtLeast(1f))
                )
            }
        }
    }
}

@Composable
fun CompactTacticalRadar(
    dots: List<RadarDot>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .height(14.dp)
            .background(Color(0xB80E0609))
            .border(1.dp, MarsBorderRust)
    ) {
        val midY = size.height / 2f
        drawLine(MarsBorderRust.copy(alpha = 0.5f), Offset(4f, midY), Offset(size.width - 4f, midY), 1.5f)
        for (dot in dots) {
            val x = 6f + dot.normX * (size.width - 12f)
            when (dot.kind) {
                RadarDotKind.SAFE_ZONE -> {
                    drawRect(SanctuaryEmerald, Offset(x - 4f, 2f), Size(8f, size.height - 4f))
                }
                RadarDotKind.REFUGEE -> {
                    drawCircle(SanctuaryEmerald, 3.8f, Offset(x, midY))
                }
                RadarDotKind.OBJECTIVE -> {
                    drawRect(SolarAmber, Offset(x - 3f, midY - 3f), Size(6f, 6f))
                }
                RadarDotKind.ENEMY -> {
                    drawCircle(CoreDangerRed, 2.7f, Offset(x, midY))
                }
                RadarDotKind.BOSS -> {
                    drawCircle(CoreDangerRed, 5.2f, Offset(x, midY))
                    drawCircle(SolarGold, 2.2f, Offset(x, midY))
                }
                RadarDotKind.PLAYER -> {
                    drawCircle(PlasmaCyan, 4.4f, Offset(x, midY))
                    drawCircle(Color.White, 1.8f, Offset(x, midY))
                }
            }
        }
    }
}

/**
 * Independent multi-touch virtual joystick inspired by Mini Militia.
 * Left stick: push left/right to run, push UP past threshold to ignite jetpack, DOWN to crouch.
 * Right stick: drag in 360° to aim laser sight, drag past outer zone to fire continuously!
 */
@Composable
fun MiniMilitiaJoystick(
    size: Dp,
    accentColor: Color,
    isJetpackStick: Boolean,
    onChange: (x: Float, y: Float, active: Boolean, outerZone: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String
) {
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }
    var active by remember { mutableStateOf(false) }
    var outer by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .testTag(testTagName)
            .pointerInput(isJetpackStick) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val centerX = this.size.width / 2f
                    val centerY = this.size.height / 2f
                    val maxRadius = ((minOf(this.size.width, this.size.height) / 2f) * 0.72f).coerceAtLeast(1f)

                    fun updateFrom(pos: Offset) {
                        val dx = pos.x - centerX
                        val dy = pos.y - centerY
                        val dist = hypot(dx, dy)
                        val clamped = dist.coerceAtMost(maxRadius)
                        val nx = if (dist > 0.001f) (dx / dist) * (clamped / maxRadius) else 0f
                        val ny = if (dist > 0.001f) (dy / dist) * (clamped / maxRadius) else 0f
                        val isOuter = if (isJetpackStick) ny < -0.22f else (clamped / maxRadius) > 0.30f
                        knobX = nx
                        knobY = ny
                        active = true
                        outer = isOuter
                        onChange(nx, ny, true, isOuter)
                    }

                    updateFrom(down.position)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        updateFrom(change.position)
                        change.consume()
                    }
                    knobX = 0f
                    knobY = 0f
                    active = false
                    outer = false
                    onChange(0f, 0f, false, false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            if (this.size.minDimension <= 6f) return@Canvas
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = r * 0.70f

            // Outer translucent base pad
            drawCircle(
                color = Color(0x66120609),
                radius = r - 3f,
                center = center
            )
            // Outer ring highlight when thrusting / firing!
            val ringColor = when {
                active && outer -> if (isJetpackStick) PlasmaCyan else CoreDangerRed
                active -> accentColor
                else -> accentColor.copy(alpha = 0.45f)
            }
            drawCircle(
                color = ringColor,
                radius = r - 3f,
                center = center,
                style = Stroke(width = if (active && outer) 4f else 2.2f)
            )
            // Inner fire/thrust threshold ring
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = r * 0.46f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Crosshair ticks
            drawLine(accentColor.copy(alpha = 0.28f), Offset(center.x, 12f), Offset(center.x, 24f), 2f)
            drawLine(accentColor.copy(alpha = 0.28f), Offset(center.x, this.size.height - 24f), Offset(center.x, this.size.height - 12f), 2f)
            drawLine(accentColor.copy(alpha = 0.28f), Offset(12f, center.y), Offset(24f, center.y), 2f)
            drawLine(accentColor.copy(alpha = 0.28f), Offset(this.size.width - 24f, center.y), Offset(this.size.width - 12f, center.y), 2f)

            // Upper thrust arc hint on left stick
            if (isJetpackStick) {
                drawArc(
                    color = if (outer) PlasmaCyan else PlasmaCyan.copy(alpha = 0.35f),
                    startAngle = 215f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(7f, 7f),
                    size = Size(this.size.width - 14f, this.size.height - 14f),
                    style = Stroke(width = if (outer) 5f else 3f)
                )
            }

            // Draggable thumb knob
            val knobCenter = Offset(center.x + knobX * maxR, center.y + knobY * maxR)
            val knobRadius = r * 0.34f
            drawCircle(
                color = ringColor.copy(alpha = if (active) 0.45f else 0.22f),
                radius = knobRadius + 5f,
                center = knobCenter
            )
            drawCircle(
                color = Color(0xDD1F0D12),
                radius = knobRadius,
                center = knobCenter
            )
            drawCircle(
                color = ringColor,
                radius = knobRadius,
                center = knobCenter,
                style = Stroke(width = 2.6f)
            )
            drawCircle(
                color = if (active && outer) Color.White else ringColor,
                radius = knobRadius * 0.32f,
                center = knobCenter
            )
        }

        // Tiny subtle top label inside stick pad
        Text(
            text = if (isJetpackStick) "JET ▲" else "AIM / FIRE",
            style = MaterialTheme.typography.labelSmall,
            color = if (active && outer) Color.White else accentColor.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        )
    }
}

/**
 * Reusable retro slider + preset chips allowing players to tune dual-stick sensitivity
 * (movement speed, acceleration, jetpack responsiveness, and aim smoothing) live.
 */
@Composable
fun JoystickSensitivityControl(
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = sensitivity.coerceIn(0.35f, 1.40f)
    val percent = (clamped * 100f).toInt()
    val feelLabel = when {
        clamped < 0.60f -> "PRECISE"
        clamped <= 0.92f -> "BALANCED"
        else -> "AGILE"
    }
    val shape = CutCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MarsVoid.copy(alpha = 0.85f))
            .border(1.5.dp, PlasmaCyan.copy(alpha = 0.7f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "JOYSTICK SENSITIVITY",
                style = MaterialTheme.typography.labelSmall,
                color = PlasmaCyan
            )
            Text(
                text = "$percent% • $feelLabel",
                style = MaterialTheme.typography.labelSmall,
                color = SolarGold
            )
        }
        Slider(
            value = clamped,
            onValueChange = { onSensitivityChange(it.coerceIn(0.35f, 1.40f)) },
            valueRange = 0.35f..1.40f,
            colors = SliderDefaults.colors(
                thumbColor = PlasmaCyan,
                activeTrackColor = PlasmaCyan,
                inactiveTrackColor = MarsBorderRust.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("joystick_sensitivity_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val presets = listOf(
                Triple("LOW 50%", 0.50f, "sens_preset_low"),
                Triple("MED 75%", 0.75f, "sens_preset_med"),
                Triple("HIGH 115%", 1.15f, "sens_preset_high")
            )
            presets.forEach { (label, value, tag) ->
                val active = kotlin.math.abs(clamped - value) < 0.06f
                val chipShape = CutCornerShape(5.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(chipShape)
                        .background(if (active) PlasmaCyan.copy(alpha = 0.25f) else MarsPanelDark)
                        .border(1.dp, if (active) PlasmaCyan else MarsBorderRust, chipShape)
                        .clickable { onSensitivityChange(value) }
                        .testTag(tag)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) PlasmaCyan else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

