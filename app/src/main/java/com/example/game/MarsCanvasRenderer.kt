package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.CoreDangerRed
import com.example.ui.theme.CorpSteelDark
import com.example.ui.theme.CorpSteelLight
import com.example.ui.theme.CorpSteelMid
import com.example.ui.theme.MarsCrimson
import com.example.ui.theme.MarsOchre
import com.example.ui.theme.MarsRust
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.PlasmaCyanGlow
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class MarsCanvasRenderer(private val sprites: PixelSpriteBank) {

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
        textSize = 15f
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
        textSize = 15f
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
        color = android.graphics.Color.BLACK
    }

    private val hitFilter = ColorFilter.tint(Color.White.copy(alpha = 0.72f))

    /**
     * Renders the complete 32-bit Martian game world inside [DrawScope], scaling dynamically
     * to fit both portrait and landscape viewports cleanly.
     */
    fun drawWorld(
        scope: DrawScope,
        engine: MarsGameEngine,
        viewScale: Float
    ) = with(scope) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || !viewScale.isFinite() || viewScale <= 0f) return@with
        val t = engine.worldTime
        val camX = engine.cameraX
        val camY = engine.cameraY

        // 1. Sky & Parallax Backdrop (screen space)
        drawParallaxBackdrop(w, h, camX, t, engine.level.skyTheme)

        // Screen shake offset
        val shakeX = if (engine.shakeTimer > 0f) sin(t * 72f) * engine.shakeIntensity else 0f
        val shakeY = if (engine.shakeTimer > 0f) cos(t * 64f) * engine.shakeIntensity else 0f

        // 2. World Space Layer
        withTransform({
            scale(viewScale, viewScale, pivot = Offset.Zero)
            translate(left = -camX + shakeX, top = -camY + shakeY)
        }) {
            val viewWorldW = w / viewScale
            val minVisX = camX - 320f
            val maxVisX = camX + viewWorldW + 320f

            // Background props (crashed ship, billboards, safe cave archway, ruined towers)
            for (prop in engine.level.props) {
                if (prop.x + prop.width < minVisX || prop.x > maxVisX) continue
                drawProp(prop, t)
            }

            // Platforms & Martian sandstone surface
            for (plat in engine.level.platforms) {
                if (plat.right < minVisX || plat.x > maxVisX) continue
                drawPlatform(plat)
            }

            // Illegal terraforming mining drills (Mission 3)
            for (drill in engine.level.drills) {
                if (drill.x + drill.width < minVisX || drill.x > maxVisX) continue
                drawMiningDrill(drill, t)
            }

            // Pickups
            for (item in engine.level.pickups) {
                if (item.collected || item.x < minVisX || item.x > maxVisX) continue
                drawPickup(item, t)
            }

            // Martian Women Refugees
            for (r in engine.level.refugees) {
                if (!r.alive || r.state == RefugeeState.RESCUED) continue
                if (r.x + r.width < minVisX || r.x > maxVisX) continue
                drawRefugee(r, t)
            }

            // Enemies & Boss
            for (e in engine.level.enemies) {
                if (!e.alive || e.x + e.width < minVisX - 80f || e.x > maxVisX + 80f) continue
                drawEnemy(e, t)
            }

            // Zreta (Player Hero using real sliced sprite frames!)
            drawPlayer(engine.player, t)

            // Grenades
            for (g in engine.grenades) {
                drawCircle(PlasmaCyan.copy(alpha = 0.35f), 12f, Offset(g.x, g.y))
                drawCircle(CorpSteelDark, 6.5f, Offset(g.x, g.y))
                drawCircle(if ((t * 14f).toInt() % 2 == 0) PlasmaCyan else CoreDangerRed, 3.2f, Offset(g.x, g.y))
            }

            // Projectiles
            for (b in engine.projectiles) {
                drawProjectile(b)
            }

            // Pixel particles
            for (pt in engine.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val s = pt.size * (0.4f + 0.6f * alpha)
                drawRect(
                    color = pt.color.copy(alpha = alpha),
                    topLeft = Offset(pt.x - s / 2f, pt.y - s / 2f),
                    size = Size(s, s)
                )
            }

            // Floating arcade popups
            for (ft in engine.floatingTexts) {
                val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                drawPixelLabel(ft.x, ft.y, ft.text, ft.color.copy(alpha = alpha), sizeSp = 14f)
            }
        }

        // 3. Subtle foreground Martian dust motes & atmospheric edge vignette
        drawAtmosphericDust(w, h, camX, t, engine.level.skyTheme)
    }

    /** Standalone animated background for Title / Hangar screens. */
    fun drawAnimatedTitleScene(scope: DrawScope, time: Float, showHoveringZreta: Boolean = true) = with(scope) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@with
        val driftCam = time * 26f
        drawParallaxBackdrop(w, h, driftCam, time, SkyTheme.RED_CANYON)

        // Foreground rocky ridge
        val ridgeY = h * 0.80f
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, ridgeY + 24f)
            lineTo(w * 0.18f, ridgeY - 8f)
            lineTo(w * 0.42f, ridgeY + 14f)
            lineTo(w * 0.68f, ridgeY - 18f)
            lineTo(w * 0.88f, ridgeY + 6f)
            lineTo(w, ridgeY - 10f)
            lineTo(w, h)
            close()
        }
        drawPath(path, Color(0xFF47150E))
        drawLine(MarsOchre.copy(alpha = 0.55f), Offset(0f, ridgeY + 24f), Offset(w * 0.18f, ridgeY - 8f), 3f)
        drawLine(MarsOchre.copy(alpha = 0.55f), Offset(w * 0.42f, ridgeY + 14f), Offset(w * 0.68f, ridgeY - 18f), 3f)

        if (showHoveringZreta) {
            val bob = sin(time * 3.1f) * 12f
            val sprite = if (((time * 6f).toInt() % 2) == 0) sprites.zretaJetAim else sprites.zretaJetShoot
            val spriteH = (h * 0.25f).coerceIn(130f, 230f)
            val spriteW = spriteH * (sprite.width.toFloat() / sprite.height.toFloat())
            val cx = w * 0.5f - spriteW * 0.48f
            val cy = h * 0.40f + bob - spriteH * 0.5f

            // Glowing jetpack plasma aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PlasmaCyan.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(cx + spriteW * 0.18f, cy + spriteH * 0.66f),
                    radius = spriteH * 0.42f
                ),
                radius = spriteH * 0.42f,
                center = Offset(cx + spriteW * 0.18f, cy + spriteH * 0.66f)
            )
            // Trail sparks
            for (i in 0..7) {
                val p = ((time * 3.2f + i * 0.14f) % 1f)
                val sx = cx + spriteW * 0.14f - p * 34f + sin(i * 4f) * 8f
                val sy = cy + spriteH * 0.64f + p * 78f
                drawRect(
                    color = PlasmaCyanGlow.copy(alpha = (1f - p) * 0.85f),
                    topLeft = Offset(sx, sy),
                    size = Size(6f * (1f - p * 0.5f), 6f * (1f - p * 0.5f))
                )
            }
            drawImage(
                image = sprite,
                dstOffset = IntOffset(cx.roundToInt(), cy.roundToInt()),
                dstSize = IntSize(spriteW.roundToInt().coerceAtLeast(1), spriteH.roundToInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.None
            )
        }

        drawAtmosphericDust(w, h, driftCam, time, SkyTheme.RED_CANYON)
    }

    private fun DrawScope.drawParallaxBackdrop(
        w: Float,
        h: Float,
        camX: Float,
        t: Float,
        theme: SkyTheme
    ) {
        val skyColors = when (theme) {
            SkyTheme.RED_CANYON -> listOf(
                Color(0xFF14060A),
                Color(0xFF3A1016),
                Color(0xFF8C2D1B),
                Color(0xFFD66A33)
            )
            SkyTheme.AI_CRATER -> listOf(
                Color(0xFF0A0812),
                Color(0xFF23132B),
                Color(0xFF5D262B),
                Color(0xFFA84C2C)
            )
            SkyTheme.ASH_BASIN -> listOf(
                Color(0xFF160508),
                Color(0xFF470D16),
                Color(0xFF9C2320),
                Color(0xFFE07124)
            )
            SkyTheme.CORE_CITADEL -> listOf(
                Color(0xFF09070D),
                Color(0xFF2B0816),
                Color(0xFF631226),
                Color(0xFF380A14)
            )
        }
        drawRect(Brush.verticalGradient(skyColors), size = Size(w, h))

        // Crisp 32-bit pixel stars in upper sky
        for (i in 0..38) {
            val sx = ((i * 197.3f - camX * 0.02f) % w + w) % w
            val sy = (i * 73.1f) % (h * 0.42f)
            val twinkle = 0.45f + 0.55f * sin(t * 2.2f + i * 1.9f)
            val sz = if (i % 5 == 0) 3.5f else 2.2f
            drawRect(Color(0xFFFFEED9).copy(alpha = twinkle * 0.7f), Offset(sx, sy), Size(sz, sz))
        }

        // Phobos & Deimos (Mars's two moons!)
        val phobosX = w * 0.76f - (camX * 0.015f) % (w * 0.5f)
        val phobosY = h * 0.17f
        drawCircle(Color(0xFFE6B58A), 28f, Offset(phobosX, phobosY))
        drawCircle(Color(0xFFB37D59), 7f, Offset(phobosX - 9f, phobosY - 6f))
        drawCircle(Color(0xFFC48F68), 5f, Offset(phobosX + 10f, phobosY + 7f))
        drawCircle(Color(0xFFFFDFC2).copy(alpha = 0.35f), 38f, Offset(phobosX, phobosY))

        val deimosX = w * 0.22f - (camX * 0.01f) % (w * 0.3f)
        val deimosY = h * 0.23f
        drawCircle(Color(0xFFF5D0A9), 11f, Offset(deimosX, deimosY))

        // Distant ominous Core Siphon vertical beam (Zilone Jusk draining Mars!)
        val beamX = ((w * 0.62f - camX * 0.05f) % (w * 1.4f) + w * 1.4f) % (w * 1.4f)
        val beamPulse = 0.65f + 0.35f * sin(t * 4.5f)
        drawRect(
            color = CoreDangerRed.copy(alpha = 0.16f * beamPulse),
            topLeft = Offset(beamX - 24f, 0f),
            size = Size(48f, h * 0.85f)
        )
        drawRect(
            color = SolarAmber.copy(alpha = 0.32f * beamPulse),
            topLeft = Offset(beamX - 4f, 0f),
            size = Size(8f, h * 0.85f)
        )

        // Far parallax mesa silhouette
        drawMesaLayer(
            w = w,
            h = h,
            baseY = h * 0.58f,
            amp = h * 0.14f,
            scroll = camX * 0.12f,
            step = 140f,
            color = when (theme) {
                SkyTheme.CORE_CITADEL -> Color(0xFF280B14)
                else -> Color(0xFF4F1914)
            },
            seed = 1
        )

        // Mid parallax jagged canyon & distant mining silhouettes
        drawMesaLayer(
            w = w,
            h = h,
            baseY = h * 0.68f,
            amp = h * 0.11f,
            scroll = camX * 0.28f,
            step = 110f,
            color = when (theme) {
                SkyTheme.CORE_CITADEL -> Color(0xFF1D0810)
                else -> Color(0xFF39110D)
            },
            seed = 7
        )

        // Distant Z-Corp mining derrick silhouettes along mid ridge
        val spacing = 420f
        val offset = -((camX * 0.28f) % spacing)
        var dx = offset - spacing
        while (dx < w + spacing) {
            val baseY = h * 0.72f
            drawRect(Color(0xFF240B0B), Offset(dx + 18f, baseY - 68f), Size(12f, 68f))
            drawLine(Color(0xFF240B0B), Offset(dx, baseY), Offset(dx + 24f, baseY - 76f), 4f)
            drawLine(Color(0xFF240B0B), Offset(dx + 48f, baseY), Offset(dx + 24f, baseY - 76f), 4f)
            val blink = if (((t * 2f + dx).toInt() % 2) == 0) CoreDangerRed else Color(0xFF551118)
            drawCircle(blink, 3.5f, Offset(dx + 24f, baseY - 80f))
            dx += spacing
        }
    }

    private fun DrawScope.drawMesaLayer(
        w: Float,
        h: Float,
        baseY: Float,
        amp: Float,
        scroll: Float,
        step: Float,
        color: Color,
        seed: Int
    ) {
        val path = Path()
        val startIdx = (scroll / step).toInt() - 1
        val count = (w / step).toInt() + 4
        path.moveTo(-step, h)
        for (i in 0..count) {
            val idx = startIdx + i
            val sx = idx * step - scroll
            val hash = abs(sin(idx * 1.73f + seed * 11.3f))
            val plateau = if (hash > 0.55f) amp * 0.85f else if (hash > 0.28f) amp * 0.42f else amp * 0.1f
            path.lineTo(sx, baseY - plateau)
            path.lineTo(sx + step * 0.62f, baseY - plateau)
        }
        path.lineTo(w + step * 2, h)
        path.close()
        drawPath(path, color)
    }

    private fun DrawScope.drawPlatform(plat: PlatformRect) {
        when (plat.style) {
            PlatformStyle.MARS_ROCK -> {
                drawRect(Color(0xFF47150D), Offset(plat.x, plat.y), Size(plat.width, plat.height))
                // Sedimentary strata bands
                drawRect(MarsRust, Offset(plat.x, plat.y), Size(plat.width, 20f.coerceAtMost(plat.height)))
                drawRect(MarsCrimson, Offset(plat.x, plat.y), Size(plat.width, 9f.coerceAtMost(plat.height)))
                // Sunlit ochre top rim
                drawRect(MarsOchre, Offset(plat.x, plat.y), Size(plat.width, 4f))
                if (plat.height > 60f) {
                    drawRect(Color(0xFF360E09), Offset(plat.x, plat.y + 42f), Size(plat.width, 16f))
                    drawRect(Color(0xFF2A0A06), Offset(plat.x, plat.y + 92f), Size(plat.width, plat.height - 92f))
                    // Pixel rock pebbles along surface
                    var rx = plat.x + 28f
                    while (rx < plat.right - 20f) {
                        val hOff = ((rx.toInt() / 37) % 3) * 14f + 22f
                        drawRect(Color(0xFF6D2618), Offset(rx, plat.y + hOff), Size(18f, 6f))
                        drawRect(Color(0xFF2B0A07), Offset(rx + 60f, plat.y + hOff + 18f), Size(12f, 5f))
                        rx += 120f
                    }
                }
            }
            PlatformStyle.CAVE_FLOOR -> {
                drawRect(Color(0xFF1F2B28), Offset(plat.x, plat.y), Size(plat.width, plat.height))
                drawRect(Color(0xFF2D594B), Offset(plat.x, plat.y), Size(plat.width, 14f))
                drawRect(SanctuaryEmerald, Offset(plat.x, plat.y), Size(plat.width, 4f))
            }
            PlatformStyle.CANYON_BRIDGE -> {
                drawRect(Color(0xFF5D2A1A), Offset(plat.x, plat.y), Size(plat.width, plat.height))
                drawRect(MarsOchre, Offset(plat.x, plat.y), Size(plat.width, 5f))
                var bx = plat.x + 12f
                while (bx < plat.right - 12f) {
                    drawRect(Color(0xFF2E120A), Offset(bx, plat.y + 8f), Size(10f, plat.height - 12f))
                    bx += 32f
                }
            }
            PlatformStyle.CORP_STEEL -> {
                drawRect(CorpSteelDark, Offset(plat.x, plat.y), Size(plat.width, plat.height))
                drawRect(CorpSteelMid, Offset(plat.x, plat.y), Size(plat.width, 9f))
                drawRect(CorpSteelLight, Offset(plat.x, plat.y), Size(plat.width, 3f))
                // Yellow hazard stripes on ledge ends
                var hx = plat.x + 8f
                while (hx < plat.right - 16f) {
                    drawRect(SolarAmber.copy(alpha = 0.85f), Offset(hx, plat.y + 12f), Size(14f, 4f))
                    hx += 44f
                }
            }
        }
        drawRect(Color(0xFF140708), Offset(plat.x, plat.y), Size(plat.width, plat.height), style = Stroke(2f))
    }

    private fun DrawScope.drawProp(prop: TerrainProp, t: Float) {
        when (prop.type) {
            PropType.CRASHED_SHIP -> {
                val baseY = prop.y
                withTransform({
                    rotate(-14f, pivot = Offset(prop.x + prop.width * 0.5f, baseY - 24f))
                }) {
                    // Main silver-slate fuselage
                    val hull = Path().apply {
                        moveTo(prop.x + 12f, baseY - 28f)
                        lineTo(prop.x + 70f, baseY - 76f)
                        lineTo(prop.x + 190f, baseY - 68f)
                        lineTo(prop.x + 235f, baseY - 34f)
                        lineTo(prop.x + 185f, baseY - 12f)
                        lineTo(prop.x + 24f, baseY - 10f)
                        close()
                    }
                    drawPath(hull, CorpSteelMid)
                    drawPath(hull, Color(0xFF141820), style = Stroke(3f))
                    // Upper wing stripe
                    drawRect(CorpSteelLight, Offset(prop.x + 78f, baseY - 64f), Size(95f, 14f))
                    // Cracked cyan cockpit glass
                    drawRoundRect(
                        PlasmaCyan.copy(alpha = 0.65f),
                        Offset(prop.x + 148f, baseY - 58f),
                        Size(48f, 22f),
                        CornerRadius(4f, 4f)
                    )
                    // Scorch crack
                    drawLine(Color(0xFF180809), Offset(prop.x + 115f, baseY - 68f), Offset(prop.x + 132f, baseY - 22f), 4f)
                    // Blinking distress beacon
                    val blink = ((t * 3f).toInt() % 2) == 0
                    drawCircle(if (blink) CoreDangerRed else Color(0xFF551118), 5f, Offset(prop.x + 88f, baseY - 74f))
                }
                // Sand berm piled against wreckage
                drawOval(MarsRust, Offset(prop.x - 10f, baseY - 20f), Size(prop.width + 18f, 28f))
                drawPixelLabel(prop.x + prop.width * 0.5f, baseY - 94f, "RAVAN MARS VEHICLE", MarsOchre, 10.5f)
            }

            PropType.JUSK_SHUTTLE -> {
                val baseY = prop.y
                val cx = prop.x + prop.width * 0.5f
                // Landing struts
                drawLine(CorpSteelDark, Offset(cx - 48f, baseY - 20f), Offset(cx - 64f, baseY), 5f)
                drawLine(CorpSteelDark, Offset(cx + 48f, baseY - 20f), Offset(cx + 64f, baseY), 5f)
                drawRect(CorpSteelMid, Offset(cx - 72f, baseY - 4f), Size(18f, 4f))
                drawRect(CorpSteelMid, Offset(cx + 54f, baseY - 4f), Size(18f, 4f))
                // Upright white-slate Jusk Aerospace shuttle hull (2027 rescue craft)
                val body = Path().apply {
                    moveTo(cx - 58f, baseY - 18f)
                    lineTo(cx - 50f, baseY - 68f)
                    lineTo(cx - 16f, baseY - 100f)
                    lineTo(cx + 22f, baseY - 100f)
                    lineTo(cx + 58f, baseY - 64f)
                    lineTo(cx + 64f, baseY - 18f)
                    close()
                }
                drawPath(body, Color(0xFFD5DCE4))
                drawPath(body, Color(0xFF141820), style = Stroke(3f))
                // Crimson corporate stripe & side fins
                drawRect(CoreDangerRed, Offset(cx - 52f, baseY - 46f), Size(110f, 10f))
                drawRect(Color(0xFF1F2937), Offset(cx - 26f, baseY - 82f), Size(54f, 16f))
                drawRect(PlasmaCyan.copy(alpha = 0.7f), Offset(cx - 20f, baseY - 79f), Size(42f, 10f))
                // Status beacon
                val blink = ((t * 2.5f).toInt() % 2) == 0
                drawCircle(if (blink) SolarAmber else Color(0xFF553311), 4f, Offset(cx + 3f, baseY - 105f))
                drawPixelLabel(cx, baseY - 52f, "JUSK AERO", Color(0xFF0F172A), 8.2f)
                drawPixelLabel(cx, baseY - 114f, "JUSK AEROSPACE (2027)", CorpSteelLight, 8.8f)
            }

            PropType.SAFE_CAVE -> {
                val left = prop.x
                val top = prop.y - prop.height
                // Huge sandstone cliff dome
                val rock = Path().apply {
                    moveTo(left - 24f, prop.y)
                    lineTo(left + 16f, top + 60f)
                    lineTo(left + 90f, top)
                    lineTo(left + prop.width, top + 12f)
                    lineTo(left + prop.width + 40f, prop.y)
                    close()
                }
                drawPath(rock, Color(0xFF6B2819))
                drawPath(rock, Color(0xFF280B07), style = Stroke(4f))
                // Sunlit ledge highlights
                drawLine(MarsOchre, Offset(left + 16f, top + 60f), Offset(left + 90f, top), 5f)
                drawLine(MarsOchre, Offset(left + 90f, top), Offset(left + prop.width, top + 12f), 5f)

                // Dark inviting cavern opening
                val archLeft = left + 44f
                val archW = prop.width * 0.56f
                val archH = prop.height * 0.58f
                val archTop = prop.y - archH
                drawRoundRect(
                    color = Color(0xFF0A1412),
                    topLeft = Offset(archLeft, archTop),
                    size = Size(archW, archH + 4f),
                    cornerRadius = CornerRadius(archW * 0.45f, archW * 0.45f)
                )
                // Warm emerald sanctuary shield glow pulsing inside
                val pulse = 0.65f + 0.35f * sin(t * 3.8f)
                val glowRadius = (archW * 0.65f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(SanctuaryEmerald.copy(alpha = 0.42f * pulse), Color.Transparent),
                        center = Offset(archLeft + archW * 0.5f, prop.y - archH * 0.42f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(archLeft + archW * 0.5f, prop.y - archH * 0.42f)
                )
                // Bioluminescent emerald lantern crystals flanking archway
                drawCrystal(archLeft - 12f, prop.y, 18f, 36f, SanctuaryEmerald)
                drawCrystal(archLeft + archW - 6f, prop.y, 18f, 40f, SanctuaryEmerald)
                drawPixelLabel(
                    archLeft + archW * 0.5f,
                    archTop - 16f + sin(t * 4f) * 3f,
                    "SAFE CAVE",
                    SanctuaryEmerald,
                    16f
                )
            }

            PropType.EXTRACTION_BEACON -> {
                val cx = prop.x + prop.width / 2f
                val pulse = 0.5f + 0.5f * sin(t * 5f)
                drawRect(PlasmaCyan.copy(alpha = 0.16f + 0.14f * pulse), Offset(cx - 24f, prop.y - 340f), Size(48f, 340f))
                drawRect(CorpSteelDark, Offset(cx - 26f, prop.y - 22f), Size(52f, 22f))
                drawRect(PlasmaCyan, Offset(cx - 18f, prop.y - 16f), Size(36f, 8f))
                drawPixelLabel(cx, prop.y - 42f, "EXTRACT", PlasmaCyanGlow, 12f)
            }

            PropType.BILLBOARD_ZFEED, PropType.BILLBOARD_VOLTX, PropType.BILLBOARD_ASTRAZ -> {
                val label = when (prop.type) {
                    PropType.BILLBOARD_ZFEED -> "Z-FEED"
                    PropType.BILLBOARD_VOLTX -> "VOLTX EV"
                    else -> "JUSK AERO"
                }
                val sub = when (prop.type) {
                    PropType.BILLBOARD_ZFEED -> "OBEY THE TREND"
                    PropType.BILLBOARD_VOLTX -> "MARS CORE POWER"
                    else -> "RESEARCH & OPS"
                }
                val accent = when (prop.type) {
                    PropType.BILLBOARD_ZFEED -> PlasmaCyan
                    PropType.BILLBOARD_VOLTX -> SolarAmber
                    else -> CoreDangerRed
                }
                // Steel support poles
                drawRect(CorpSteelDark, Offset(prop.x + 20f, prop.y - 95f), Size(8f, 95f))
                drawRect(CorpSteelDark, Offset(prop.x + prop.width - 28f, prop.y - 95f), Size(8f, 95f))
                // Tilted cracked sign board
                withTransform({
                    rotate(3.5f, pivot = Offset(prop.x + prop.width / 2f, prop.y - 115f))
                }) {
                    drawRect(Color(0xFF151C26), Offset(prop.x, prop.y - 148f), Size(prop.width, 62f))
                    drawRect(accent, Offset(prop.x, prop.y - 148f), Size(prop.width, 62f), style = Stroke(3f))
                    drawPixelLabel(prop.x + prop.width / 2f, prop.y - 120f, label, accent, 14f)
                    drawPixelLabel(prop.x + prop.width / 2f, prop.y - 101f, sub, CorpSteelLight, 8.5f)
                }
            }

            PropType.RED_CRYSTAL -> {
                drawCrystal(prop.x, prop.y, prop.width * 0.55f, prop.height, Color(0xFFFF4D6D))
                drawCrystal(prop.x + prop.width * 0.35f, prop.y, prop.width * 0.45f, prop.height * 0.72f, MarsOchre)
            }

            PropType.RUINED_AI_TOWER -> {
                val bx = prop.x
                val by = prop.y
                drawRect(Color(0xFF1C1F2B), Offset(bx + 24f, by - prop.height), Size(prop.width - 48f, prop.height))
                drawRect(Color(0xFF0E1017), Offset(bx + 24f, by - prop.height), Size(prop.width - 48f, prop.height), style = Stroke(3f))
                // Jagged broken top
                drawRect(Color(0xFF3B4358), Offset(bx + 36f, by - prop.height + 24f), Size(22f, prop.height - 40f))
                val glow = 0.4f + 0.6f * abs(sin(t * 6f + bx))
                drawRect(CoreDangerRed.copy(alpha = glow), Offset(bx + prop.width * 0.5f - 8f, by - prop.height + 46f), Size(16f, 28f))
                drawLine(CorpSteelMid, Offset(bx + prop.width * 0.5f, by - prop.height), Offset(bx + prop.width * 0.5f + 16f, by - prop.height - 34f), 4f)
                drawPixelLabel(bx + prop.width * 0.5f, by - prop.height - 42f, "RAVAN AI LAB", CoreDangerRed.copy(alpha = 0.85f), 10f)
            }

            PropType.CAMPFIRE -> {
                val cx = prop.x + prop.width * 0.5f
                drawRect(Color(0xFF4A2511), Offset(cx - 16f, prop.y - 8f), Size(32f, 8f))
                val fl = 14f + sin(t * 14f) * 4f
                drawCircle(SanctuaryEmerald.copy(alpha = 0.35f), 26f, Offset(cx, prop.y - 12f))
                drawCircle(SolarAmber, fl * 0.6f, Offset(cx, prop.y - 12f))
                drawCircle(SolarGold, fl * 0.32f, Offset(cx, prop.y - 10f))
            }

            PropType.CRATE_STACK -> {
                drawCrate(prop.x, prop.y - 26f, 30f, 26f)
                drawCrate(prop.x + 32f, prop.y - 26f, 30f, 26f)
                drawCrate(prop.x + 15f, prop.y - 52f, 30f, 26f)
            }
        }
    }

    private fun DrawScope.drawCrate(x: Float, y: Float, w: Float, h: Float) {
        drawRect(Color(0xFF4B5563), Offset(x, y), Size(w, h))
        drawRect(Color(0xFF1F2937), Offset(x, y), Size(w, h), style = Stroke(2f))
        drawLine(SolarAmber, Offset(x + 4f, y + 4f), Offset(x + w - 4f, y + h - 4f), 2f)
    }

    private fun DrawScope.drawCrystal(x: Float, baseY: Float, w: Float, h: Float, color: Color) {
        val path = Path().apply {
            moveTo(x, baseY)
            lineTo(x + w * 0.15f, baseY - h * 0.65f)
            lineTo(x + w * 0.5f, baseY - h)
            lineTo(x + w * 0.88f, baseY - h * 0.6f)
            lineTo(x + w, baseY)
            close()
        }
        drawPath(path, color)
        drawPath(path, Color.White.copy(alpha = 0.35f), style = Stroke(1.5f))
    }

    private fun DrawScope.drawMiningDrill(d: MiningDrillEntity, t: Float) {
        val cx = d.x + d.width / 2f
        if (d.destroyed) {
            // Smoking destroyed rubble stump
            drawRect(CorpSteelDark, Offset(d.x + 8f, d.y + d.height - 34f), Size(d.width - 16f, 34f))
            drawRect(Color(0xFF111827), Offset(d.x + 8f, d.y + d.height - 34f), Size(d.width - 16f, 34f), style = Stroke(2.5f))
            drawPixelLabel(cx, d.y + d.height - 44f, "OFFLINE", SanctuaryEmerald, 11f)
            return
        }

        val pulse = 0.6f + 0.4f * sin(d.pulsePhase)
        // Energy siphon beam shooting up & down into Mars core!
        drawRect(CoreDangerRed.copy(alpha = 0.22f * pulse), Offset(cx - 20f, d.y - 360f), Size(40f, 360f + d.height + 60f))
        drawRect(SolarAmber.copy(alpha = 0.65f * pulse), Offset(cx - 5f, d.y - 360f), Size(10f, 360f + d.height + 60f))

        // Tower frame
        val bodyColor = if (d.hitFlash > 0f) Color.White else CorpSteelMid
        drawRect(CorpSteelDark, Offset(d.x + 4f, d.y + 18f), Size(d.width - 8f, d.height - 32f))
        drawRect(bodyColor, Offset(d.x + 12f, d.y), Size(d.width - 24f, d.height - 20f))
        // Glowing core chamber
        drawRoundRect(
            if (d.hitFlash > 0f) Color.White else CoreDangerRed,
            Offset(cx - 14f, d.y + 34f),
            Size(28f, 56f),
            CornerRadius(4f, 4f)
        )
        drawRoundRect(SolarGold.copy(alpha = pulse), Offset(cx - 6f, d.y + 42f), Size(12f, 40f), CornerRadius(2f, 2f))
        // Spinning drill bit at bottom
        val bit = Path().apply {
            moveTo(cx - 22f, d.y + d.height - 24f)
            lineTo(cx + 22f, d.y + d.height - 24f)
            lineTo(cx + sin(t * 32f) * 3f, d.y + d.height + 4f)
            close()
        }
        drawPath(bit, CorpSteelLight)
        drawRect(Color.Black, Offset(d.x + 12f, d.y), Size(d.width - 24f, d.height - 20f), style = Stroke(3f))

        // Label & HP bar
        drawHealthBar(cx, d.y - 16f, 76f, d.hp / d.maxHp, CoreDangerRed)
        drawPixelLabel(cx, d.y - 26f, d.label, SolarAmber, 11f)
    }

    private fun DrawScope.drawPickup(item: PickupEntity, t: Float) {
        val by = item.y + sin(item.bobPhase) * 6f
        val (bg, fg, tag) = when (item.kind) {
            PickupKind.MEDKIT -> Triple(Color(0xFF14532D), SanctuaryEmerald, "+HP")
            PickupKind.FUEL_CELL -> Triple(Color(0xFF0C4A6E), PlasmaCyan, "FUEL")
            PickupKind.SCATTER_AMMO -> Triple(Color(0xFF78350F), SolarAmber, "SCT")
            PickupKind.RAIL_AMMO -> Triple(Color(0xFF4C1D95), Color(0xFFD8B4FE), "ION")
            PickupKind.EMP_PACK -> Triple(Color(0xFF164E63), PlasmaCyanGlow, "EMP")
            PickupKind.SCRAP -> Triple(Color(0xFF713F12), SolarGold, "SCRAP")
            PickupKind.SHIP_CORE -> Triple(Color(0xFF083344), PlasmaCyan, "CORE")
        }
        val radius = if (item.kind == PickupKind.SHIP_CORE) 24f else 17f
        val pulse = 0.55f + 0.45f * sin(t * 5f + item.id)
        drawCircle(fg.copy(alpha = 0.25f * pulse), radius + 10f, Offset(item.x, by))
        if (item.kind == PickupKind.SHIP_CORE) {
            // Glowing hexagonal ship hyper-core!
            drawRect(bg, Offset(item.x - 16f, by - 16f), Size(32f, 32f))
            drawRect(fg, Offset(item.x - 16f, by - 16f), Size(32f, 32f), style = Stroke(3f))
            drawCircle(Color.White, 7f * (0.8f + 0.2f * pulse), Offset(item.x, by))
        } else {
            drawRoundRect(bg, Offset(item.x - 13f, by - 11f), Size(26f, 22f), CornerRadius(3f, 3f))
            drawRoundRect(fg, Offset(item.x - 13f, by - 11f), Size(26f, 22f), CornerRadius(3f, 3f), style = Stroke(2f))
            drawCircle(fg, 4.5f, Offset(item.x, by))
        }
        drawPixelLabel(item.x, by - 18f, tag, fg, 9.5f)
    }

    private fun DrawScope.drawRefugee(r: RefugeeEntity, t: Float) {
        val variant = r.variant.coerceIn(0, sprites.martianWave.lastIndex)
        val sprite = when {
            r.state == RefugeeState.WAITING -> sprites.martianWave[variant]
            abs(r.vx) > 25f -> if (((r.animTimer * 8f).toInt() % 2) == 0) sprites.martianRun1[variant] else sprites.martianRun2[variant]
            else -> sprites.martianRun2[variant]
        }
        val drawH = r.height
        val drawW = drawH * (sprite.width.toFloat() / sprite.height.toFloat())
        val cx = r.x + r.width / 2f

        // Ground shadow
        drawOval(Color.Black.copy(alpha = 0.35f), Offset(cx - 16f, r.y + r.height - 5f), Size(32f, 9f))

        // Subtle emerald sanctuary ring when following
        if (r.state == RefugeeState.FOLLOWING) {
            drawCircle(SanctuaryEmerald.copy(alpha = 0.2f), 26f, Offset(cx, r.y + r.height * 0.55f))
        }

        drawFlippedSprite(
            image = sprite,
            cx = cx,
            bottomY = r.y + r.height,
            drawW = drawW,
            drawH = drawH,
            facingRight = r.facingRight,
            colorFilter = if (r.hitFlash > 0f) hitFilter else null
        )

        // Status badge & mini HP bar
        val (badge, col) = when (r.state) {
            RefugeeState.WAITING -> "HELP!" to SolarGold
            RefugeeState.FOLLOWING -> r.name to SanctuaryEmerald
            RefugeeState.HOLDING -> "HOLD" to SolarAmber
            RefugeeState.RESCUED -> "SAFE" to SanctuaryEmerald
        }
        if (r.hp < r.maxHp) {
            drawHealthBar(cx, r.y - 10f, 38f, r.hp / r.maxHp, SanctuaryEmerald)
        }
        val bob = if (r.state == RefugeeState.WAITING) sin(t * 6f + r.id) * 4f else 0f
        drawPixelLabel(cx, r.y - 16f + bob, badge, col, 10.5f)
    }

    private fun DrawScope.drawEnemy(e: EnemyEntity, t: Float) {
        val cx = e.x + e.width / 2f
        val cy = e.y + e.height / 2f

        // Boss laser beam telegraph & active sweep
        if (e.kind == EnemyKind.BOSS_TITAN) {
            if (e.bossLaserCharge > 0f) {
                val endX = cx + cos(e.bossLaserAngle) * 1000f
                val endY = cy + sin(e.bossLaserAngle) * 1000f
                drawLine(
                    color = SolarAmber.copy(alpha = 0.7f),
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
                val chargeRadius = 22f * (1f - e.bossLaserCharge).coerceIn(0.08f, 1f)
                drawCircle(CoreDangerRed.copy(alpha = 0.65f), chargeRadius, Offset(cx, cy))
            } else if (e.bossLaserFire > 0f) {
                val endX = cx + cos(e.bossLaserAngle) * 1000f
                val endY = cy + sin(e.bossLaserAngle) * 1000f
                drawLine(CoreDangerRed.copy(alpha = 0.45f), Offset(cx, cy), Offset(endX, endY), 34f, StrokeCap.Round)
                drawLine(CoreDangerRed, Offset(cx, cy), Offset(endX, endY), 18f, StrokeCap.Round)
                drawLine(SolarGold, Offset(cx, cy), Offset(endX, endY), 7f, StrokeCap.Round)
            }
        }

        val frameTick = ((e.animTimer * 7f).toInt() % 2) == 0
        val sprite = when (e.kind) {
            EnemyKind.MERC_TROOPER -> if (abs(e.vx) > 15f && frameTick) sprites.mercWalk1 else sprites.mercWalk2
            EnemyKind.MERC_JETPACK -> sprites.mercJet
            EnemyKind.HEAVY_ENFORCER -> if (abs(e.vx) > 10f && frameTick) sprites.heavyWalk1 else sprites.heavyWalk2
            EnemyKind.SCOUT_DRONE -> if (frameTick) sprites.droneFrame1 else sprites.droneFrame2
            EnemyKind.SPIDER_BOT -> if (frameTick) sprites.spiderFrame1 else sprites.spiderFrame2
            EnemyKind.BOSS_TITAN -> if (e.bossPhase >= 3 || e.bossLaserCharge > 0f) sprites.bossTitanAngry else sprites.bossTitan
        }

        val drawH = e.height * 1.06f
        val drawW = drawH * (sprite.width.toFloat() / sprite.height.toFloat())

        if (e.kind == EnemyKind.MERC_TROOPER || e.kind == EnemyKind.HEAVY_ENFORCER || e.kind == EnemyKind.SPIDER_BOT) {
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(cx - e.width * 0.4f, e.y + e.height - 5f), Size(e.width * 0.8f, 9f))
        }

        // EMP stun electric aura
        if (e.stunTimer > 0f) {
            drawCircle(PlasmaCyan.copy(alpha = 0.35f), e.width * 0.6f, Offset(cx, cy))
        }

        drawFlippedSprite(
            image = sprite,
            cx = cx,
            bottomY = e.y + e.height,
            drawW = drawW,
            drawH = drawH,
            facingRight = if (e.kind == EnemyKind.BOSS_TITAN) true else e.facingRight,
            colorFilter = if (e.hitFlash > 0f) hitFilter else null
        )

        if (e.kind != EnemyKind.BOSS_TITAN && e.hp < e.maxHp) {
            drawHealthBar(cx, e.y - 10f, e.width.coerceAtLeast(40f), e.hp / e.maxHp, CoreDangerRed)
        }
        if (e.stunTimer > 0f) {
            drawPixelLabel(cx, e.y - 18f, "STUNNED", PlasmaCyan, 9.5f)
        }
    }

    private fun DrawScope.drawPlayer(p: PlayerState, t: Float) {
        val cx = p.x + p.width / 2f
        val bottomY = p.y + p.height

        // Ground shadow (shrinks with altitude)
        val shadowAlpha = if (p.onGround) 0.42f else 0.16f
        drawOval(Color.Black.copy(alpha = shadowAlpha), Offset(cx - 19f, bottomY - 5f), Size(38f, 10f))

        // Resolve exact directional pose, torso centering, and muzzle barrel tip (shared with bullet spawning!)
        val metrics = ZretaPoseResolver.resolve(p)
        val sprite: ImageBitmap = when (metrics.pose) {
            ZretaVisualPose.IDLE -> sprites.zretaIdle
            ZretaVisualPose.RUN -> if (((p.animTimer * 8.5f).toInt() % 2) == 0) sprites.zretaRun1 else sprites.zretaRun2
            ZretaVisualPose.JET_TAKEOFF -> sprites.zretaJetTakeoff
            ZretaVisualPose.JET_FLY -> sprites.zretaJetFly
            ZretaVisualPose.HURT -> sprites.zretaHurt
            ZretaVisualPose.HURT_JET -> sprites.zretaHurtJet
            ZretaVisualPose.STAND_UP -> sprites.zretaStandUp
            ZretaVisualPose.STAND_UP_DIAG -> sprites.zretaStandUpDiag
            ZretaVisualPose.STAND_FWD -> sprites.zretaStandFwd
            ZretaVisualPose.STAND_DOWN_DIAG -> sprites.zretaStandDownDiag
            ZretaVisualPose.STAND_DOWN -> sprites.zretaStandDown
            ZretaVisualPose.CROUCH_UP_DIAG -> sprites.zretaCrouchUpDiag
            ZretaVisualPose.CROUCH_FWD -> if (((t * 4f).toInt() % 2) == 0) sprites.zretaCrouch1 else sprites.zretaCrouch2
            ZretaVisualPose.CROUCH_DOWN_DIAG -> sprites.zretaCrouchDownDiag
            ZretaVisualPose.JET_UP -> sprites.zretaJetUp
            ZretaVisualPose.JET_UP_DIAG -> sprites.zretaJetUpDiag
            ZretaVisualPose.JET_AIM_FWD -> sprites.zretaJetAim
            ZretaVisualPose.JET_SHOOT_FWD -> sprites.zretaJetFwd
            ZretaVisualPose.JET_DOWN_DIAG -> sprites.zretaJetDownDiag
        }

        // Preserve uniform pixel scale relative to standing idle frame (164px native height -> 88 world units)
        val scalePerPx = 88f / sprites.zretaIdle.height.toFloat()
        val drawW = sprite.width * scalePerPx
        val drawH = sprite.height * scalePerPx

        // Pin torso consistently over hitbox center across every aiming angle so Zreta never jitters!
        val dir = if (p.facingRight) 1f else -1f
        val torsoShift = metrics.torsoShiftForward * dir

        // Jetpack plasma glow under nozzle (also renders live exhaust when hovering & shooting straight down!)
        if (p.isThrusting || p.dashActiveTimer > 0f) {
            val nozX = cx - 15f * dir
            val nozY = bottomY - 30f
            val glowR = if (p.dashActiveTimer > 0f) 46f else 30f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(PlasmaCyan.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(nozX, nozY),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(nozX, nozY)
            )
            if (metrics.pose == ZretaVisualPose.STAND_DOWN) {
                val flameH = 14f + abs(sin(t * 28f)) * 9f
                drawOval(
                    color = PlasmaCyanGlow,
                    topLeft = Offset(nozX - 4.5f, nozY - 4f),
                    size = Size(9f, flameH)
                )
            }
        }

        // Dash shimmer ring
        if (p.dashActiveTimer > 0f) {
            drawCircle(PlasmaCyanGlow.copy(alpha = 0.4f), 46f, Offset(cx, bottomY - drawH * 0.5f), style = Stroke(3f))
        }

        // Exact gun barrel tip in world coordinates (identical to bullet spawn origin!)
        val muzzleX = cx + metrics.muzzleForward * dir
        val muzzleY = bottomY - metrics.muzzleUpFromBottom

        // Mini Militia 360-degree laser sight & glowing target reticle directly out of the gun barrel!
        val sightDist = if (p.isAiming) 165f else 68f
        val retX = muzzleX + cos(p.aimAngleRad) * sightDist
        val retY = muzzleY + sin(p.aimAngleRad) * sightDist
        if (p.isAiming || p.isFiring) {
            drawLine(
                color = PlasmaCyan.copy(alpha = 0.48f),
                start = Offset(muzzleX, muzzleY),
                end = Offset(retX, retY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
            drawCircle(PlasmaCyan, 9f, Offset(retX, retY), style = Stroke(2f))
            drawCircle(if (p.isFiring) SolarAmber else PlasmaCyanGlow, 2.5f, Offset(retX, retY))
        }

        // Invulnerability blink after hit
        val blinkSkip = p.invulnTimer > 0f && p.dashActiveTimer <= 0f && ((t * 24f).toInt() % 2 == 0)
        if (!blinkSkip) {
            drawFlippedSprite(
                image = sprite,
                cx = cx + torsoShift,
                bottomY = bottomY,
                drawW = drawW,
                drawH = drawH,
                facingRight = p.facingRight,
                colorFilter = if (p.hitFlash > 0f) hitFilter else null
            )
        }

        // Crisp dynamic plasma flash directly over the active barrel tip when firing
        if (p.muzzleFlashTimer > 0f) {
            val flashColor = when (p.activeWeapon) {
                com.example.data.WeaponType.PULSE_PISTOL -> PlasmaCyanGlow
                com.example.data.WeaponType.SCATTER_BLASTER -> SolarGold
                com.example.data.WeaponType.ION_RAILGUN -> Color(0xFFD8B4FE)
            }
            val fAlpha = (p.muzzleFlashTimer / 0.09f).coerceIn(0f, 1f)
            val fRad = (if (p.activeWeapon == com.example.data.WeaponType.SCATTER_BLASTER) 14f else 10f) * (0.6f + 0.4f * fAlpha)
            drawCircle(flashColor.copy(alpha = 0.55f * fAlpha), fRad, Offset(muzzleX, muzzleY))
            drawCircle(Color.White.copy(alpha = 0.9f * fAlpha), fRad * 0.42f, Offset(muzzleX, muzzleY))
        }
    }

    private fun DrawScope.drawFlippedSprite(
        image: ImageBitmap,
        cx: Float,
        bottomY: Float,
        drawW: Float,
        drawH: Float,
        facingRight: Boolean,
        colorFilter: ColorFilter? = null
    ) {
        val safeW = drawW.roundToInt().coerceAtLeast(1)
        val safeH = drawH.roundToInt().coerceAtLeast(1)
        val left = (cx - drawW / 2f).roundToInt()
        val top = (bottomY - drawH).roundToInt()
        if (facingRight) {
            drawImage(
                image = image,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(safeW, safeH),
                filterQuality = FilterQuality.None,
                colorFilter = colorFilter
            )
        } else {
            withTransform({
                scale(-1f, 1f, pivot = Offset(cx, bottomY - drawH / 2f))
            }) {
                drawImage(
                    image = image,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(safeW, safeH),
                    filterQuality = FilterQuality.None,
                    colorFilter = colorFilter
                )
            }
        }
    }

    private fun DrawScope.drawProjectile(b: Projectile) {
        val tailScale = if (b.piercing) 0.036f else 0.018f
        val tailX = b.x - b.vx * tailScale
        val tailY = b.y - b.vy * tailScale
        drawLine(b.color.copy(alpha = 0.55f), Offset(tailX, tailY), Offset(b.x, b.y), b.radius * 2.4f, StrokeCap.Round)
        drawLine(b.coreColor, Offset(tailX * 0.35f + b.x * 0.65f, tailY * 0.35f + b.y * 0.65f), Offset(b.x, b.y), b.radius * 1.0f, StrokeCap.Round)
    }

    private fun DrawScope.drawHealthBar(cx: Float, topY: Float, width: Float, frac: Float, fillColor: Color) {
        val clamped = frac.coerceIn(0f, 1f)
        drawRect(Color(0xCC0D0608), Offset(cx - width / 2f - 1f, topY - 1f), Size(width + 2f, 7f))
        drawRect(fillColor, Offset(cx - width / 2f, topY), Size(width * clamped, 5f))
    }

    private fun DrawScope.drawPixelLabel(x: Float, y: Float, text: String, color: Color, sizeSp: Float) {
        labelPaint.textSize = sizeSp
        labelPaint.color = color.toArgb()
        outlinePaint.textSize = sizeSp
        outlinePaint.alpha = (color.alpha * 255).toInt().coerceIn(0, 255)
        drawContext.canvas.nativeCanvas.drawText(text, x, y, outlinePaint)
        drawContext.canvas.nativeCanvas.drawText(text, x, y, labelPaint)
    }

    private fun DrawScope.drawAtmosphericDust(
        w: Float,
        h: Float,
        camX: Float,
        t: Float,
        theme: SkyTheme
    ) {
        val dustColor = if (theme == SkyTheme.CORE_CITADEL) CoreDangerRed else MarsOchre
        for (i in 0..18) {
            val dx = (((i * 157f - t * (32f + (i % 4) * 14f) - camX * 0.5f) % w) + w) % w
            val dy = (i * 89f + sin(t + i) * 18f) % h
            drawRect(dustColor.copy(alpha = 0.24f), Offset(dx, dy), Size(4f, 2f))
        }
        // Subtle cinematic vignette border
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.25f),
                0.15f to Color.Transparent,
                0.85f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.35f)
            ),
            size = Size(w, h)
        )
    }
}
