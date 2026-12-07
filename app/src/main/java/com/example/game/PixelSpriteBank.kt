package com.example.game

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R

/**
 * Holds Zreta's extracted pixel-art sprite frames (from the user's attached sheet)
 * alongside cohesive 32-bit pixel-art sprites for Martian women, Zilonion mercenaries,
 * drones, AI spider-bots, the Core Titan boss, and cutscene portraits.
 * All bitmaps are drawn with FilterQuality.None for razor-sharp 32-bit edges.
 */
class PixelSpriteBank(resources: Resources) {

    // Zreta's base animation frames
    val zretaIdle: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_idle)
    val zretaRun1: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_run1)
    val zretaRun2: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_run2)
    val zretaJetTakeoff: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_takeoff)
    val zretaJetFly: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_fly)
    val zretaJetAim: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_aim)
    val zretaJetShoot: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_shoot)
    val zretaCrouch1: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_crouch1)
    val zretaCrouch2: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_crouch2)
    val zretaPortrait: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_portrait)

    // Zreta's 5-way directional aiming/shooting frames (mirrored left/right for full 8-way + 360° alignment)
    val zretaStandUp: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_stand_up)
    val zretaStandUpDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_stand_up_diag)
    val zretaStandFwd: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_stand_fwd)
    val zretaStandDownDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_stand_down_diag)
    val zretaStandDown: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_stand_down)
    val zretaCrouchUpDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_crouch_up_diag)
    val zretaCrouchDownDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_crouch_down_diag)
    val zretaJetUp: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_up)
    val zretaJetUpDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_up_diag)
    val zretaJetFwd: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_fwd)
    val zretaJetDownDiag: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_jet_down_diag)

    // Zreta's hit/recoil frames
    val zretaHurt: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_hurt)
    val zretaHurtJet: ImageBitmap = loadCrisp(resources, R.drawable.sprite_zreta_hurt_jet)

    // Martian Women Refugee sprites (3 tribe color variants × 3 poses: wave, run1, run2)
    val martianWave: List<ImageBitmap>
    val martianRun1: List<ImageBitmap>
    val martianRun2: List<ImageBitmap>

    // Enemy sprites
    val mercWalk1: ImageBitmap
    val mercWalk2: ImageBitmap
    val mercJet: ImageBitmap
    val heavyWalk1: ImageBitmap
    val heavyWalk2: ImageBitmap
    val droneFrame1: ImageBitmap
    val droneFrame2: ImageBitmap
    val spiderFrame1: ImageBitmap
    val spiderFrame2: ImageBitmap
    val bossTitan: ImageBitmap
    val bossTitanAngry: ImageBitmap

    // Cutscene portraits
    val lyraPortrait: ImageBitmap
    val zilonePortrait: ImageBitmap
    val shifuPortrait: ImageBitmap
    val archanaPortrait: ImageBitmap
    val kanPortrait: ImageBitmap
    val aiPortrait: ImageBitmap

    init {
        val palettes = listOf(
            // Variant 0: Emerald / Gold
            mapOf('A' to 0xFF2EE59D.toInt(), 'B' to 0xFF158A60.toInt(), 'C' to 0xFFFFC933.toInt()),
            // Variant 1: Magenta / Amber
            mapOf('A' to 0xFFE94B9E.toInt(), 'B' to 0xFF8F1F5C.toInt(), 'C' to 0xFFFFB300.toInt()),
            // Variant 2: Cobalt / Coral
            mapOf('A' to 0xFF38BDF8.toInt(), 'B' to 0xFF1D6A96.toInt(), 'C' to 0xFFFF7A59.toInt())
        )
        martianWave = palettes.map { buildMartianWoman(it, pose = 0) }
        martianRun1 = palettes.map { buildMartianWoman(it, pose = 1) }
        martianRun2 = palettes.map { buildMartianWoman(it, pose = 2) }

        mercWalk1 = buildMercenary(step = 0, jetpack = false)
        mercWalk2 = buildMercenary(step = 1, jetpack = false)
        mercJet = buildMercenary(step = 0, jetpack = true)
        heavyWalk1 = buildHeavyEnforcer(step = 0)
        heavyWalk2 = buildHeavyEnforcer(step = 1)
        droneFrame1 = buildScoutDrone(glowBright = false)
        droneFrame2 = buildScoutDrone(glowBright = true)
        spiderFrame1 = buildSpiderBot(step = 0)
        spiderFrame2 = buildSpiderBot(step = 1)
        bossTitan = buildBossTitan(angry = false)
        bossTitanAngry = buildBossTitan(angry = true)

        lyraPortrait = buildLyraPortrait()
        zilonePortrait = buildZilonePortrait()
        shifuPortrait = buildShifuPortrait()
        archanaPortrait = buildArchanaPortrait()
        kanPortrait = buildKanPortrait()
        aiPortrait = buildAiPortrait()
    }

    private fun loadCrisp(resources: Resources, resId: Int): ImageBitmap {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val bmp = BitmapFactory.decodeResource(resources, resId, opts)
        return bmp.asImageBitmap()
    }

    private fun renderGrid(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until row.length) {
                val ch = row[x]
                val color = palette[ch] ?: 0
                bmp.setPixel(x, y, color)
            }
        }
        return bmp.asImageBitmap()
    }

    private fun buildMartianWoman(robe: Map<Char, Int>, pose: Int): ImageBitmap {
        val pal = mutableMapOf(
            '.' to 0x00000000,
            'K' to 0xFF140B0E.toInt(), // crisp black outline
            'H' to 0xFF2B1321.toInt(), // dark plum-black hair
            'h' to 0xFF4F243B.toInt(), // hair highlight
            'S' to 0xFFD98A54.toInt(), // warm ochre-bronze Martian skin
            's' to 0xFFAD6236.toInt(), // skin shadow
            'E' to 0xFFFFFFFF.toInt(), // eye white
            'W' to 0xFFFFE4B5.toInt(), // head wrap jewel
            'F' to 0xFF5A2A1A.toInt()  // sandals/boots
        ).apply { putAll(robe) }

        val grid = when (pose) {
            0 -> listOf( // waving for help
                ".....KKKKK......",
                "....KHHHhhK.....",
                "...KHHWWWWKK....",
                "...KHHSSSSSK..KK",
                "...KHSSEKSK..KSK",
                "...KHSSSSsK..KSK",
                "....KKKSSK..KSSK",
                "...KCCKKKK.KSSK.",
                "..KAAACCAAKSSK..",
                "..KAAAAAAASSK...",
                "..KBAAAAABKK....",
                "..KBBCCBBBK.....",
                "..KAAAAAAAK.....",
                ".KAAAACCAAAK....",
                ".KBBBBBBBBBK....",
                "..KAAAAAAAK.....",
                "..KBBK..KBBK....",
                "...KSK..KSK.....",
                "...KSK..KSK.....",
                "...KFK..KFK.....",
                "..KFFK..KFFK....",
                "..KKKK..KKKK...."
            )
            1 -> listOf( // run stride 1
                ".....KKKKK......",
                "....KHHHhhK.....",
                "...KHHWWWWKK....",
                "...KHHSSSSSK....",
                "...KHSSEKSK.....",
                "...KHSSSSsK.....",
                "....KKKSSK......",
                "...KCCKKKK......",
                "..KAAACCAAKK....",
                ".KSSAAAAAASSK...",
                ".KKBAAAAABKK....",
                "..KBBCCBBBK.....",
                "..KAAAAAAAK.....",
                ".KAAAACCAAAK....",
                ".KBBBBBBBBBK....",
                "..KAAAKKAAAK....",
                ".KBBK....KBBK...",
                ".KSK......KSK...",
                "KSK.......KSK...",
                "KFK........KFK..",
                "KK.........KFFK.",
                "...........KKKK."
            )
            else -> listOf( // run stride 2
                ".....KKKKK......",
                "....KHHHhhK.....",
                "...KHHWWWWKK....",
                "...KHHSSSSSK....",
                "...KHSSEKSK.....",
                "...KHSSSSsK.....",
                "....KKKSSK......",
                "...KCCKKKK......",
                "..KAAACCAAK.....",
                "..KAAASSAAK.....",
                "..KBAASSABK.....",
                "..KBBCCBBBK.....",
                "..KAAAAAAAK.....",
                "..KAAACCAAK.....",
                "..KBBBBBBBK.....",
                "...KAAKKAAK.....",
                "...KBBK.KBBK....",
                "...KSK..KSK.....",
                "..KSK...KSK.....",
                "..KFK...KFK.....",
                "..KFFK.KFFK.....",
                "..KKKK.KKKK....."
            )
        }
        return renderGrid(grid, pal)
    }

    private fun buildMercenary(step: Int, jetpack: Boolean): ImageBitmap {
        val pal = mapOf(
            '.' to 0x00000000,
            'K' to 0xFF0E1117.toInt(),
            'W' to 0xFFE2E8F0.toInt(), // sleek Z-Corp white armor
            'w' to 0xFF94A3B8.toInt(), // armor shadow
            'D' to 0xFF334155.toInt(), // dark slate undersuit
            'R' to 0xFFFF1E42.toInt(), // glowing crimson visor/logo
            'r' to 0xFF991B1B.toInt(), // dark red trim
            'G' to 0xFF1E293B.toInt(), // gun metal
            'g' to 0xFF64748B.toInt(), // gun highlight
            'J' to 0xFFFF8C00.toInt(), // jetpack nozzle/trim
            'F' to 0xFFFFDF6B.toInt()  // flame
        )
        val rows = if (jetpack) listOf(
            ".....KKKKKK.....",
            "....KWWWWWWK....",
            "...KWWwRRRRRK...",
            "...KWWwRrrrrK...",
            "....KWWDDDDK....",
            ".KKKKKKWWKK.....",
            "KJDDKWWWWWWKK...",
            "KJDDKWWRRWWWDKKK",
            "KJJDKWWwwWWggggK",
            "KDDDKWWWWWWGGGGK",
            ".KFFKDDDDDDK..KK",
            ".KFFKWWwwWWK....",
            "..K.KWWKKWWK....",
            "....KDDK.KDDK...",
            "...KWWK...KWWK..",
            "...KWWK...KWWK..",
            "..KDDK.....KDDK.",
            "..KKK.......KKK."
        ) else if (step == 0) listOf(
            ".....KKKKKK.....",
            "....KWWWWWWK....",
            "...KWWwRRRRRK...",
            "...KWWwRrrrrK...",
            "....KWWDDDDK....",
            "...KKKKWWKK.....",
            "..KWWWWWWWWKK...",
            "..KWWwWRRWWWDKKK",
            "..KWWwWwwWWggggK",
            "...KWWWWWWWGGGGK",
            "...KDDDDDDDK..KK",
            "...KWWWwwWWK....",
            "...KWWK..KWWK...",
            "..KDDK....KDDK..",
            ".KWWK......KWWK.",
            ".KDDK......KDDK.",
            "KDDDK......KDDDK",
            "KKKK........KKKK"
        ) else listOf(
            ".....KKKKKK.....",
            "....KWWWWWWK....",
            "...KWWwRRRRRK...",
            "...KWWwRrrrrK...",
            "....KWWDDDDK....",
            "...KKKKWWKK.....",
            "..KWWWWWWWWKK...",
            "..KWWwWRRWWWDKKK",
            "..KWWwWwwWWggggK",
            "...KWWWWWWWGGGGK",
            "...KDDDDDDDK..KK",
            "...KWWWwwWWK....",
            "....KWWKKWWK....",
            "....KDDKKDDK....",
            "....KWWKKWWK....",
            "...KDDK..KDDK...",
            "...KDDDK.KDDDK..",
            "...KKKKK.KKKKK.."
        )
        return renderGrid(rows, pal)
    }

    private fun buildHeavyEnforcer(step: Int): ImageBitmap {
        val pal = mapOf(
            '.' to 0x00000000,
            'K' to 0xFF0A0C10.toInt(),
            'M' to 0xFF475569.toInt(), // gunmetal
            'L' to 0xFFCBD5E1.toInt(), // bright plate
            'D' to 0xFF1E293B.toInt(), // dark core
            'R' to 0xFFFF2E54.toInt(), // crimson glow
            'Y' to 0xFFFFB300.toInt()  // hazard stripe
        )
        val legs = if (step == 0) listOf(
            "..KMMMK....KMMMK....",
            "..KDDDK....KDDDK....",
            ".KLLLLK....KLLLLK...",
            ".KDDDDK....KDDDDK...",
            "KDDDDDK....KDDDDDK..",
            "KKKKKKK....KKKKKKK.."
        ) else listOf(
            "...KMMMK..KMMMK.....",
            "...KDDDK..KDDDK.....",
            "...KLLLLKKLLLLK.....",
            "...KDDDDKKDDDDK.....",
            "..KDDDDDK.KDDDDDK...",
            "..KKKKKKK.KKKKKKK..."
        )
        val top = listOf(
            "....KKKKKKKKKK......",
            "...KLLLLLLLLLLK.....",
            "..KLLMMRRRRRMMMK....",
            "..KLLMMRRRRRMMMK....",
            ".KKKKMMMMMMMMMKKK...",
            "KYYLLMMMMMMMMMLLYYK.",
            "KLLMMMMMMMMMMMMMLLK.",
            "KLLMMMRRMMMRRMMMLLKK",
            "KMMMMMMRRRRRMMMMDDDK",
            "KMMMMMRRMMMRRMMLLLLK",
            "KDDMMMMMMMMMMMMDDDDK",
            ".KDDMMYYYYYYMMMLLLLK",
            "..KDDDDDDDDDDDDKKKK.",
            "..KMMMMMMMMMMMMK...."
        )
        return renderGrid(top + legs, pal)
    }

    private fun buildScoutDrone(glowBright: Boolean): ImageBitmap {
        val pal = mapOf(
            '.' to 0x00000000,
            'K' to 0xFF0B0E14.toInt(),
            'W' to 0xFFE2E8F0.toInt(),
            'S' to 0xFF64748B.toInt(),
            'D' to 0xFF1E293B.toInt(),
            'R' to if (glowBright) 0xFFFF6B81.toInt() else 0xFFFF1E42.toInt(),
            'C' to if (glowBright) 0xFF00F0FF.toInt() else 0xFF0284C7.toInt()
        )
        val rows = listOf(
            ".....KKKKKK.....",
            "...KKWWWWWWKK...",
            ".KKWWSSSSSSWWKK.",
            "KWWSSDDDDDDSSWWK",
            "KSSDDDRRRRDDDSSK",
            "KSSDDDRRRRDDDSSK",
            ".KKWWDDDDDDWWKK.",
            "..KCCKKKKKKCCK..",
            "..KCCK.KK.KCCK..",
            "...KK......KK..."
        )
        return renderGrid(rows, pal)
    }

    private fun buildSpiderBot(step: Int): ImageBitmap {
        val pal = mapOf(
            '.' to 0x00000000,
            'K' to 0xFF09080B.toInt(),
            'D' to 0xFF27272A.toInt(),
            'M' to 0xFF52525B.toInt(),
            'R' to 0xFFFF2E54.toInt(),
            'O' to 0xFFFFB300.toInt()
        )
        val rows = if (step == 0) listOf(
            "....KKKKKKKK....",
            "..KKMMMMMMMMKK..",
            ".KMMDDDDDDDDMMK.",
            ".KMDDORRRRODDMK.",
            "KKMDDDDDDDDDDMKK",
            "KMKDDDDDDDDDDKMK",
            "KK.KKKKKKKKKK.KK",
            "K..K..K..K..K..K",
            "K.K...K..K...K.K",
            "KK...KK..KK...KK"
        ) else listOf(
            "....KKKKKKKK....",
            "..KKMMMMMMMMKK..",
            ".KMMDDDDDDDDMMK.",
            ".KMDDORRRRODDMK.",
            "KKMDDDDDDDDDDMKK",
            "KMKDDDDDDDDDDKMK",
            ".KKKKKKKKKKKKKK.",
            "..K..K....K..K..",
            ".K..K......K..K.",
            ".KK.KK....KK.KK."
        )
        return renderGrid(rows, pal)
    }

    private fun buildBossTitan(angry: Boolean): ImageBitmap {
        val pal = mapOf(
            '.' to 0x00000000,
            'K' to 0xFF090A0F.toInt(),
            'W' to 0xFFE2E8F0.toInt(),
            'S' to 0xFF64748B.toInt(),
            'D' to 0xFF1E293B.toInt(),
            'R' to if (angry) 0xFFFF6B81.toInt() else 0xFFFF1E42.toInt(),
            'G' to if (angry) 0xFFFFDF6B.toInt() else 0xFFFFB300.toInt(),
            'C' to 0xFF00F0FF.toInt()
        )
        val rows = listOf(
            "........KKKKKKKKKKKK........",
            "......KKWWWWWWWWWWWWKK......",
            "....KKWWSSSSSSSSSSSSWWKK....",
            "..KKWWSSDDDDDDDDDDDDSSWWKK..",
            ".KWWSSDDWWWWWWWWWWWWDDSSWWK.",
            "KWWSDDWWSSRRRRRRRRSSWWDDSSWK",
            "KSSDDWWSDRRGGGGGGGRRDSWWDSSK",
            "KSSDDWWSDRGWWWWWWGGRDSWWDSSK",
            "KSSDDWWSDRGWWWWWWGGRDSWWDSSK",
            "KSSDDWWSDRRGGGGGGGRRDSWWDSSK",
            "KWWSDDWWSSRRRRRRRRSSWWDDSSWK",
            "KWWSSDDWWWWDDDDDDWWWWDDSSWWK",
            ".KDDDDDWWDRRDDDDDRRDWWDDDDK.",
            "KKDDDDDWWDDDRRRRDDDWWDKDDKKK",
            "KGGKDDDDDDDDDRRDDDDDDDDDKGGK",
            "KGGKDDDDDDDDDRRDDDDDDDDDKGGK",
            "KDDKSSSWWDDDRRRRDDDWWDSSKDDK",
            ".KKKSSSWWDRRDDDDDRRDWWSSKKK.",
            "..KCCKKWWWWWWWWWWWWWWKKCCK..",
            "..KCCK.KKSSSSSSSSSSKK.KCCK..",
            "...KK...KCCK.KK.KCCK...KK...",
            "........KCCK....KCCK........"
        )
        return renderGrid(rows, pal)
    }

    private fun buildLyraPortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF211219.toInt(),
            'K' to 0xFF12080C.toInt(),
            'H' to 0xFF2B1321.toInt(),
            'h' to 0xFF6B304F.toInt(),
            'S' to 0xFFD98A54.toInt(),
            's' to 0xFFAD6236.toInt(),
            'E' to 0xFFFFFFFF.toInt(),
            'G' to 0xFF2EE59D.toInt(),
            'g' to 0xFF158A60.toInt(),
            'Y' to 0xFFFFC933.toInt()
        )
        return renderGrid(
            listOf(
                "....KKKKKKKK....",
                "...KHHHHhhhhK...",
                "..KHHGGGGGGHHK..",
                "..KHGYYYYYYGHK..",
                "..KHHSSSSSSHHK..",
                "..KHSSSSSSSSHK..",
                "..KHSESKKSESHK..",
                "..KHSSSSSSSSHK..",
                "..KHssSSSSssHK..",
                "..KHHssKKssHHK..",
                "...KHHsSSsHHK...",
                "..KGGGGYYGGGGK..",
                ".KGGGGGGGGGGGGK.",
                ".KgggGGGGGGgggK.",
                "KgggggYYYYgggggK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }

    private fun buildZilonePortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF141B24.toInt(),
            'K' to 0xFF0A0D12.toInt(),
            'H' to 0xFF332924.toInt(),
            'h' to 0xFF594940.toInt(),
            'S' to 0xFFF1C6A8.toInt(),
            's' to 0xFFCFA082.toInt(),
            'R' to 0xFFFF1E42.toInt(),
            'r' to 0xFFFF7A8F.toInt(),
            'W' to 0xFFE2E8F0.toInt(),
            'D' to 0xFF1E293B.toInt()
        )
        return renderGrid(
            listOf(
                "....KKKKKKKK....",
                "...KHHhhhhHHK...",
                "..KHHHHHHhHHHK..",
                "..KHHSSSSSSHHK..",
                "..KHSSSSSSSSHK..",
                "..KKRRRRRRRRKK..",
                "..KRRrKKKKrRRK..",
                "..KHSSSSSSSSHK..",
                "..KHSSsSSsSSHK..",
                "...KSSKKKKSSK...",
                "...KssSSSSssK...",
                "..KDDWWKKWWDDK..",
                ".KDDDWWWRWWDDDK.",
                ".KDDDDWRWWDDDDK.",
                "KDDDDDRWWWRDDDDK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }

    private fun buildAiPortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF0B1317.toInt(),
            'K' to 0xFF05080A.toInt(),
            'C' to 0xFF00F0FF.toInt(),
            'c' to 0xFF0284C7.toInt(),
            'R' to 0xFFFF2E54.toInt(),
            'D' to 0xFF1E293B.toInt()
        )
        return renderGrid(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "KccccccccccccccK",
                "KcDDDDDDDDDDDDcK",
                "KcDCCCCCCCCCCDcK",
                "KcDC........CDcK",
                "KcDC..RRRR..CDcK",
                "KcDC.RRRRRR.CDcK",
                "KcDC.RRCCRR.CDcK",
                "KcDC.RRRRRR.CDcK",
                "KcDC..RRRR..CDcK",
                "KcDC........CDcK",
                "KcDCCCCCCCCCCDcK",
                "KcD..C.CC.C..DcK",
                "KcDDDDDDDDDDDDcK",
                "KccccccccccccccK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }

    private fun buildShifuPortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF0E1A24.toInt(),
            'K' to 0xFF080C10.toInt(),
            'H' to 0xFF1F2937.toInt(),
            'h' to 0xFF64748B.toInt(),
            'S' to 0xFFE5B896.toInt(),
            's' to 0xFFC2906C.toInt(),
            'G' to 0xFF38BDF8.toInt(),
            'g' to 0xFFBAE6FD.toInt(),
            'J' to 0xFF0F766E.toInt(),
            'j' to 0xFF14B8A6.toInt(),
            'W' to 0xFFE2E8F0.toInt()
        )
        return renderGrid(
            listOf(
                "....KKKKKKKK....",
                "...KHHhhhhHHK...",
                "..KHHHHHHHHHHK..",
                "..KHhSSSSSShHK..",
                "..KHSSSSSSSSHK..",
                "..KGGGgKKgGGGK..",
                "..KGGgSKKSgGGK..",
                "..KHSSSSSSSSHK..",
                "..KHSSsKKsSSHK..",
                "...KSSssssSSK...",
                "...KhhSSSShhK...",
                "..KJJWWKKWWJJK..",
                ".KJJjWWjjWWjJJK.",
                ".KJJJWWWWWWJJJK.",
                "KJJJJjWWWWjJJJJK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }

    private fun buildArchanaPortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF161326.toInt(),
            'K' to 0xFF090710.toInt(),
            'H' to 0xFF1C1216.toInt(),
            'h' to 0xFF4A3138.toInt(),
            'S' to 0xFFD99E73.toInt(),
            's' to 0xFFB07850.toInt(),
            'E' to 0xFF111827.toInt(),
            'B' to 0xFFC084FC.toInt(),
            'W' to 0xFFF1F5F9.toInt(),
            'w' to 0xFFCBD5E1.toInt(),
            'T' to 0xFF0D9488.toInt()
        )
        return renderGrid(
            listOf(
                "....KKKKKKKK....",
                "...KHHhhhhHHK...",
                "..KHHHHHHHHHHK..",
                "..KHHSSSSSSHHK..",
                "..KHSssBBssSHK..",
                "..KHSSSSSSSSHK..",
                "..KHSEsKKsESHK..",
                "..KHSSSSSSSSHK..",
                "..KHssSSSSssHK..",
                "..KHHsSKKSsHHK..",
                "...KHsSSSSsHK...",
                "..KWWTTKKTTWWK..",
                ".KWWwTTTTTTwWWK.",
                ".KWWWwTTTTwWWWK.",
                "KWWWWWwTTwWWWWWK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }

    private fun buildKanPortrait(): ImageBitmap {
        val pal = mapOf(
            '.' to 0xFF1E1712.toInt(),
            'K' to 0xFF0A0806.toInt(),
            'H' to 0xFF1C1917.toInt(),
            'h' to 0xFF44403C.toInt(),
            'S' to 0xFFD69A6E.toInt(),
            's' to 0xFF9F6B46.toInt(),
            'E' to 0xFF0F172A.toInt(),
            'M' to 0xFF4D5D3B.toInt(),
            'm' to 0xFF2E3822.toInt(),
            'A' to 0xFFFFB300.toInt()
        )
        return renderGrid(
            listOf(
                "....KKKKKKKK....",
                "...KHHhhhhHHK...",
                "..KHHHHHHHHHHK..",
                "..KHSSSSSSSSHK..",
                "..KHSSSSSSSSHK..",
                "..KHSsEKKESsHK..",
                "..KHSSSSSSSSHK..",
                "..KHSSsSSsSSHK..",
                "..KHHssssssHHK..",
                "...KHssKKssHK...",
                "...KHHssssHHK...",
                "..KMMAAKKAAmMK..",
                ".KMMMMmAAmMMMMK.",
                ".KmmMMMMMMMMmmK.",
                "KmmmMMMAAmMMmmmK",
                "KKKKKKKKKKKKKKKK"
            ),
            pal
        )
    }
}
