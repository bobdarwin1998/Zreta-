package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppScreen
import com.example.data.SpeakerId
import com.example.game.MarsCanvasRenderer
import com.example.game.PixelSpriteBank
import com.example.ui.components.RetroActionButton
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.MarsBorderRust
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsPanelDark
import com.example.ui.theme.MarsSandLight
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay

@Composable
fun StoryCutsceneScreen(
    cutscene: AppScreen.Cutscene,
    sprites: PixelSpriteBank,
    renderer: MarsCanvasRenderer,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (cutscene.lines.isEmpty()) {
        LaunchedEffect(cutscene) { onFinish() }
        return
    }

    var lineIndex by remember(cutscene) { mutableIntStateOf(0) }
    var finished by remember(cutscene) { mutableStateOf(false) }
    val currentLine = cutscene.lines.getOrElse(lineIndex) { cutscene.lines.last() }
    var visibleChars by remember(cutscene, lineIndex) { mutableIntStateOf(0) }

    fun finishOnce() {
        if (!finished) {
            finished = true
            onFinish()
        }
    }

    LaunchedEffect(cutscene, lineIndex) {
        visibleChars = 0
        val total = currentLine.text.length
        while (visibleChars < total) {
            delay(16L)
            visibleChars = (visibleChars + 2).coerceAtMost(total)
        }
    }

    var bgTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) bgTime += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
            }
        }
    }

    val speakerColor = when (currentLine.speaker) {
        SpeakerId.ZRETA -> PlasmaCyan
        SpeakerId.LYRA -> SanctuaryEmerald
        SpeakerId.ZILONE -> CoreDangerRed
        SpeakerId.SHIFU -> Color(0xFF38BDF8)
        SpeakerId.ARCHANA -> Color(0xFFC084FC)
        SpeakerId.KAN -> SolarAmber
        SpeakerId.SRETHA -> Color(0xFFFFD166)
        SpeakerId.AI_TERMINAL -> SolarAmber
        SpeakerId.NARRATOR -> MarsOchre
    }

    fun advance() {
        if (visibleChars < currentLine.text.length) {
            visibleChars = currentLine.text.length
        } else if (lineIndex < cutscene.lines.lastIndex) {
            lineIndex += 1
        } else {
            finishOnce()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MarsVoid)
            .clickable { advance() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderer.drawAnimatedTitleScene(
                this,
                bgTime,
                showHoveringZreta = currentLine.speaker == SpeakerId.ZRETA
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MarsVoid.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp)
                .widthIn(max = 680.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top transmission header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cutscene.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PlasmaCyan
                    )
                    Text(
                        text = currentLine.sceneTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber
                    )
                }
                RetroActionButton(
                    text = stringResource(R.string.btn_skip),
                    icon = Icons.Filled.FastForward,
                    accentColor = MarsOchre,
                    onClick = { finishOnce() },
                    testTagName = "cutscene_skip_button"
                )
            }

            // Progress pips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cutscene.lines.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .background(
                                when {
                                    idx < lineIndex -> SanctuaryEmerald
                                    idx == lineIndex -> speakerColor
                                    else -> MarsBorderRust.copy(alpha = 0.5f)
                                }
                            )
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // 32-Bit retro comic dialogue box
            val boxShape = CutCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(boxShape)
                    .background(MarsPanelDark.copy(alpha = 0.96f))
                    .border(2.5.dp, speakerColor, boxShape)
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Crisp pixel-art speaker portrait frame
                    val portraitShape = CutCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(portraitShape)
                            .background(MarsVoid)
                            .border(2.dp, speakerColor, portraitShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when (currentLine.speaker) {
                            SpeakerId.ZRETA -> Image(
                                bitmap = sprites.zretaPortrait,
                                contentDescription = stringResource(R.string.cd_zreta_hero),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.SRETHA -> Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    bitmap = sprites.zretaPortrait,
                                    contentDescription = currentLine.speaker.displayName,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    filterQuality = FilterQuality.None,
                                    colorFilter = ColorFilter.tint(Color(0x33FFD166))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x22FFD166))
                                )
                            }
                            SpeakerId.LYRA -> Image(
                                bitmap = sprites.lyraPortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.ZILONE -> Image(
                                bitmap = sprites.zilonePortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.SHIFU -> Image(
                                bitmap = sprites.shifuPortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.ARCHANA -> Image(
                                bitmap = sprites.archanaPortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.KAN -> Image(
                                bitmap = sprites.kanPortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.AI_TERMINAL -> Image(
                                bitmap = sprites.aiPortrait,
                                contentDescription = currentLine.speaker.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None
                            )
                            SpeakerId.NARRATOR -> Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = currentLine.speaker.displayName,
                                tint = MarsOchre,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentLine.speaker.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = speakerColor
                        )
                        Text(
                            text = currentLine.speaker.roleTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MarsSandLight.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "TRANSMISSION ${lineIndex + 1}/${cutscene.lines.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = speakerColor.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = currentLine.text.take(visibleChars),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .verticalScroll(rememberScrollState())
                )

                Spacer(Modifier.height(10.dp))

                val isLast = lineIndex == cutscene.lines.lastIndex && visibleChars >= currentLine.text.length
                val actionText = when {
                    isLast && cutscene.nextMissionIndex != null -> "DEPLOY TO MARS"
                    isLast -> stringResource(R.string.btn_continue)
                    else -> stringResource(R.string.btn_next)
                }
                RetroActionButton(
                    text = actionText,
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    accentColor = speakerColor,
                    containerColor = Color(0xFF1F1116),
                    onClick = { advance() },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "cutscene_next_button"
                )
            }
        }
    }
}
