package com.example.game

import com.example.data.Difficulty

data class BuiltLevel(
    val missionIndex: Int,
    val worldWidth: Float,
    val groundY: Float,
    val safeZoneX: Float, // center/entry x of safe cave or extraction zone
    val safeZoneWidth: Float,
    val spawnX: Float,
    val spawnY: Float,
    val platforms: List<PlatformRect>,
    val props: List<TerrainProp>,
    val enemies: MutableList<EnemyEntity>,
    val refugees: MutableList<RefugeeEntity>,
    val drills: MutableList<MiningDrillEntity>,
    val pickups: MutableList<PickupEntity>,
    val skyTheme: SkyTheme
)

enum class SkyTheme {
    RED_CANYON,
    AI_CRATER,
    ASH_BASIN,
    CORE_CITADEL
}

object LevelBuilder {

    const val GROUND_Y = 580f
    const val WORLD_TOP = -220f

    fun build(missionIndex: Int, difficulty: Difficulty): BuiltLevel = when (missionIndex) {
        0 -> buildMission1RedCanyon(difficulty)
        1 -> buildMission2AiCrater(difficulty)
        2 -> buildMission3MiningRigs(difficulty)
        else -> buildMission4CoreCitadel(difficulty)
    }

    private fun buildMission1RedCanyon(diff: Difficulty): BuiltLevel {
        val w = 4600f
        val g = GROUND_Y
        val hm = diff.enemyHpMult

        val platforms = listOf(
            // Main continuous Martian surface floor
            PlatformRect(0f, g, 4120f, 360f, PlatformStyle.MARS_ROCK),
            // Safe cave sanctuary floor
            PlatformRect(4120f, g, 520f, 360f, PlatformStyle.CAVE_FLOOR),

            // Low step rocks & jetpack tactical ledges (oneWay so refugees & Zreta pass smoothly!)
            PlatformRect(480f, g - 115f, 220f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(880f, g - 160f, 250f, 26f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(1180f, g - 255f, 210f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(1420f, g - 110f, 240f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),

            // Mid canyon mercenary watchtower
            PlatformRect(1840f, g - 150f, 300f, 26f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(1910f, g - 280f, 180f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(2320f, g - 130f, 220f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(2620f, g - 220f, 260f, 26f, PlatformStyle.CANYON_BRIDGE, oneWay = true),

            // East Astraz outpost before the Safe Cave
            PlatformRect(3060f, g - 145f, 340f, 26f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(3180f, g - 275f, 210f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(3560f, g - 160f, 250f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(3860f, g - 235f, 190f, 26f, PlatformStyle.CANYON_BRIDGE, oneWay = true)
        )

        val props = listOf(
            TerrainProp(60f, g, 240f, 120f, PropType.CRASHED_SHIP),
            TerrainProp(320f, g, 190f, 118f, PropType.JUSK_SHUTTLE),
            TerrainProp(540f, g, 42f, 56f, PropType.RED_CRYSTAL),
            TerrainProp(740f, g, 72f, 44f, PropType.CRATE_STACK),
            TerrainProp(1120f, g, 120f, 150f, PropType.BILLBOARD_ZFEED),
            TerrainProp(1680f, g, 46f, 64f, PropType.RED_CRYSTAL),
            TerrainProp(2240f, g, 126f, 154f, PropType.BILLBOARD_VOLTX),
            TerrainProp(2520f, g, 68f, 42f, PropType.CRATE_STACK),
            TerrainProp(2960f, g, 44f, 58f, PropType.RED_CRYSTAL),
            TerrainProp(3440f, g, 126f, 156f, PropType.BILLBOARD_ASTRAZ),
            TerrainProp(4050f, g, 48f, 34f, PropType.CAMPFIRE),
            TerrainProp(4140f, g, 420f, 290f, PropType.SAFE_CAVE)
        )

        var eid = 1
        val enemies = mutableListOf(
            // First patrol near Sora
            merc(eid++, 930f, g, 780f, 1180f, hm),
            merc(eid++, 1240f, g - 255f, 1185f, 1360f, hm),
            drone(eid++, 1490f, g - 230f, 1250f, 1740f, hm),

            // Mid watchtower guarding Nia
            merc(eid++, 1770f, g, 1600f, 2040f, hm),
            jetMerc(eid++, 2020f, g - 220f, 1780f, 2280f, hm),
            merc(eid++, 2360f, g, 2180f, 2600f, hm),
            drone(eid++, 2710f, g - 290f, 2450f, 2980f, hm),

            // East outpost guarding Kaelah
            merc(eid++, 3090f, g, 2920f, 3360f, hm),
            jetMerc(eid++, 3320f, g - 240f, 3040f, 3550f, hm),
            heavy(eid++, 3580f, g, 3400f, 3860f, hm),

            // Final intercept right before the Safe Cave
            drone(eid++, 3880f, g - 240f, 3620f, 4080f, hm),
            merc(eid++, 3960f, g, 3720f, 4090f, hm)
        )

        val refugees = mutableListOf(
            RefugeeEntity(1, "SORA", 0, 560f, g - 66f, hp = 140f, maxHp = 140f),
            RefugeeEntity(2, "NIA", 1, 1980f, g - 66f, hp = 140f, maxHp = 140f),
            RefugeeEntity(3, "KAELAH", 2, 3260f, g - 66f, hp = 140f, maxHp = 140f)
        )

        var pid = 1
        val pickups = mutableListOf(
            PickupEntity(pid++, PickupKind.SCRAP, 580f, g - 155f, 15),
            PickupEntity(pid++, PickupKind.SCATTER_AMMO, 990f, g - 200f, 10),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 1280f, g - 295f, 60),
            PickupEntity(pid++, PickupKind.MEDKIT, 1540f, g - 150f, 45),
            PickupEntity(pid++, PickupKind.SCRAP, 2000f, g - 320f, 20),
            PickupEntity(pid++, PickupKind.EMP_PACK, 2410f, g - 170f, 2),
            PickupEntity(pid++, PickupKind.RAIL_AMMO, 2740f, g - 260f, 5),
            PickupEntity(pid++, PickupKind.MEDKIT, 3190f, g - 185f, 45),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 3280f, g - 315f, 70),
            PickupEntity(pid++, PickupKind.SCATTER_AMMO, 3660f, g - 200f, 10),
            PickupEntity(pid++, PickupKind.SCRAP, 3950f, g - 275f, 25)
        )

        return BuiltLevel(
            missionIndex = 0,
            worldWidth = w,
            groundY = g,
            safeZoneX = 4260f,
            safeZoneWidth = 300f,
            spawnX = 280f,
            spawnY = g - 82f,
            platforms = platforms,
            props = props,
            enemies = enemies,
            refugees = refugees,
            drills = mutableListOf(),
            pickups = pickups,
            skyTheme = SkyTheme.RED_CANYON
        )
    }

    private fun buildMission2AiCrater(diff: Difficulty): BuiltLevel {
        val w = 4400f
        val g = GROUND_Y
        val hm = diff.enemyHpMult

        val platforms = listOf(
            PlatformRect(0f, g, w, 360f, PlatformStyle.MARS_ROCK),
            PlatformRect(520f, g - 130f, 240f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(860f, g - 240f, 260f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(1280f, g - 140f, 260f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(1660f, g - 210f, 240f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(1940f, g - 310f, 250f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(2360f, g - 150f, 280f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(2780f, g - 245f, 230f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(3060f, g - 135f, 290f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(3460f, g - 250f, 240f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(3780f, g - 190f, 300f, 24f, PlatformStyle.CORP_STEEL, oneWay = true)
        )

        val props = listOf(
            TerrainProp(70f, g, 230f, 118f, PropType.CRASHED_SHIP),
            TerrainProp(1060f, g, 160f, 240f, PropType.RUINED_AI_TOWER),
            TerrainProp(1840f, g, 126f, 150f, PropType.BILLBOARD_ASTRAZ),
            TerrainProp(2540f, g, 180f, 260f, PropType.RUINED_AI_TOWER),
            TerrainProp(3360f, g, 120f, 150f, PropType.BILLBOARD_ZFEED),
            TerrainProp(4120f, g, 90f, 140f, PropType.EXTRACTION_BEACON)
        )

        var eid = 1
        val enemies = mutableListOf(
            spider(eid++, 740f, g, 540f, 980f, hm),
            drone(eid++, 980f, g - 310f, 760f, 1200f, hm),
            merc(eid++, 1340f, g, 1160f, 1580f, hm),
            spider(eid++, 1740f, g, 1520f, 2000f, hm),
            jetMerc(eid++, 2050f, g - 240f, 1800f, 2320f, hm),
            drone(eid++, 2280f, g - 290f, 2000f, 2560f, hm),
            heavy(eid++, 2680f, g, 2460f, 2940f, hm),
            spider(eid++, 3040f, g, 2820f, 3320f, hm),
            jetMerc(eid++, 3240f, g - 210f, 2980f, 3520f, hm),
            drone(eid++, 3660f, g - 270f, 3400f, 3960f, hm),
            heavy(eid++, 3920f, g, 3680f, 4180f, hm),
            spider(eid++, 4080f, g, 3820f, 4280f, hm)
        )

        var pid = 1
        val pickups = mutableListOf(
            // 4 Mission-critical Ship Hyper-Cores
            PickupEntity(pid++, PickupKind.SHIP_CORE, 980f, g - 285f, 1),
            PickupEntity(pid++, PickupKind.SHIP_CORE, 2060f, g - 355f, 1),
            PickupEntity(pid++, PickupKind.SHIP_CORE, 3190f, g - 180f, 1),
            PickupEntity(pid++, PickupKind.SHIP_CORE, 3930f, g - 235f, 1),

            // Support drops
            PickupEntity(pid++, PickupKind.SCATTER_AMMO, 620f, g - 170f, 12),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 1380f, g - 180f, 65),
            PickupEntity(pid++, PickupKind.MEDKIT, 1760f, g - 250f, 50),
            PickupEntity(pid++, PickupKind.RAIL_AMMO, 2480f, g - 190f, 6),
            PickupEntity(pid++, PickupKind.EMP_PACK, 2880f, g - 285f, 2),
            PickupEntity(pid++, PickupKind.MEDKIT, 3560f, g - 290f, 50),
            PickupEntity(pid++, PickupKind.SCRAP, 1180f, g - 45f, 20),
            PickupEntity(pid++, PickupKind.SCRAP, 2650f, g - 45f, 25),
            PickupEntity(pid++, PickupKind.SCRAP, 4160f, g - 50f, 30)
        )

        return BuiltLevel(
            missionIndex = 1,
            worldWidth = w,
            groundY = g,
            safeZoneX = 4160f,
            safeZoneWidth = 140f,
            spawnX = 240f,
            spawnY = g - 82f,
            platforms = platforms,
            props = props,
            enemies = enemies,
            refugees = mutableListOf(),
            drills = mutableListOf(),
            pickups = pickups,
            skyTheme = SkyTheme.AI_CRATER
        )
    }

    private fun buildMission3MiningRigs(diff: Difficulty): BuiltLevel {
        val w = 4800f
        val g = GROUND_Y
        val hm = diff.enemyHpMult

        val platforms = listOf(
            PlatformRect(0f, g, w, 360f, PlatformStyle.MARS_ROCK),
            PlatformRect(560f, g - 140f, 230f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(960f, g - 220f, 260f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(1260f, g - 290f, 260f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(1740f, g - 160f, 260f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(2140f, g - 240f, 250f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(2560f, g - 165f, 220f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(2780f, g - 300f, 250f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(3260f, g - 150f, 270f, 26f, PlatformStyle.MARS_ROCK, oneWay = true),
            PlatformRect(3660f, g - 235f, 260f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(4080f, g - 295f, 300f, 24f, PlatformStyle.CORP_STEEL, oneWay = true)
        )

        val props = listOf(
            TerrainProp(380f, g, 48f, 68f, PropType.RED_CRYSTAL),
            TerrainProp(840f, g, 128f, 156f, PropType.BILLBOARD_VOLTX),
            TerrainProp(1940f, g, 72f, 44f, PropType.CRATE_STACK),
            TerrainProp(2380f, g, 128f, 156f, PropType.BILLBOARD_ZFEED),
            TerrainProp(3480f, g, 52f, 70f, PropType.RED_CRYSTAL),
            TerrainProp(3880f, g, 128f, 156f, PropType.BILLBOARD_ASTRAZ)
        )

        val drills = mutableListOf(
            MiningDrillEntity(1, "VOLTX RIG-A", 1360f, g - 148f, hp = 240f * hm, maxHp = 240f * hm),
            MiningDrillEntity(2, "JUSK RIG-B", 2860f, g - 148f, hp = 290f * hm, maxHp = 290f * hm),
            MiningDrillEntity(3, "CORE RIG-X", 4220f, g - 148f, hp = 340f * hm, maxHp = 340f * hm)
        )

        var eid = 1
        val enemies = mutableListOf(
            // Rig A defense
            merc(eid++, 860f, g, 680f, 1160f, hm),
            drone(eid++, 1220f, g - 260f, 1020f, 1560f, hm),
            jetMerc(eid++, 1520f, g - 210f, 1280f, 1740f, hm),
            heavy(eid++, 1640f, g, 1420f, 1860f, hm),

            // Rig B defense
            spider(eid++, 2180f, g, 1940f, 2480f, hm),
            merc(eid++, 2560f, g, 2380f, 2820f, hm),
            drone(eid++, 2760f, g - 280f, 2500f, 3080f, hm),
            jetMerc(eid++, 2980f, g - 230f, 2720f, 3240f, hm),
            heavy(eid++, 3120f, g, 2880f, 3360f, hm),

            // Rig X defense
            spider(eid++, 3620f, g, 3380f, 3920f, hm),
            drone(eid++, 3980f, g - 290f, 3720f, 4340f, hm),
            jetMerc(eid++, 4160f, g - 240f, 3920f, 4520f, hm),
            heavy(eid++, 4400f, g, 4120f, 4620f, hm),
            merc(eid++, 4520f, g, 4260f, 4680f, hm)
        )

        var pid = 1
        val pickups = mutableListOf(
            PickupEntity(pid++, PickupKind.RAIL_AMMO, 660f, g - 180f, 6),
            PickupEntity(pid++, PickupKind.EMP_PACK, 1080f, g - 260f, 2),
            PickupEntity(pid++, PickupKind.MEDKIT, 1860f, g - 200f, 55),
            PickupEntity(pid++, PickupKind.SCATTER_AMMO, 2240f, g - 280f, 12),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 2660f, g - 205f, 80),
            PickupEntity(pid++, PickupKind.EMP_PACK, 2900f, g - 340f, 2),
            PickupEntity(pid++, PickupKind.MEDKIT, 3380f, g - 190f, 55),
            PickupEntity(pid++, PickupKind.RAIL_AMMO, 3780f, g - 275f, 7),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 4200f, g - 335f, 80),
            PickupEntity(pid++, PickupKind.SCRAP, 1480f, g - 45f, 25),
            PickupEntity(pid++, PickupKind.SCRAP, 3000f, g - 45f, 30)
        )

        return BuiltLevel(
            missionIndex = 2,
            worldWidth = w,
            groundY = g,
            safeZoneX = 4220f,
            safeZoneWidth = 180f,
            spawnX = 220f,
            spawnY = g - 82f,
            platforms = platforms,
            props = props,
            enemies = enemies,
            refugees = mutableListOf(),
            drills = drills,
            pickups = pickups,
            skyTheme = SkyTheme.ASH_BASIN
        )
    }

    private fun buildMission4CoreCitadel(diff: Difficulty): BuiltLevel {
        val w = 2500f
        val g = GROUND_Y
        val hm = diff.enemyHpMult

        val platforms = listOf(
            PlatformRect(0f, g, w, 360f, PlatformStyle.CORP_STEEL),
            // Symmetrical jetpack combat ledges for thrilling boss dodging!
            PlatformRect(260f, g - 150f, 250f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(640f, g - 270f, 260f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(1100f, g - 180f, 300f, 24f, PlatformStyle.CORP_STEEL, oneWay = true),
            PlatformRect(1600f, g - 270f, 260f, 24f, PlatformStyle.CANYON_BRIDGE, oneWay = true),
            PlatformRect(1980f, g - 150f, 250f, 24f, PlatformStyle.CORP_STEEL, oneWay = true)
        )

        val props = listOf(
            TerrainProp(60f, g, 280f, 230f, PropType.SAFE_CAVE),
            TerrainProp(1190f, g, 126f, 156f, PropType.BILLBOARD_ASTRAZ),
            TerrainProp(1860f, g, 160f, 240f, PropType.RUINED_AI_TOWER)
        )

        val bossHp = 1150f * hm
        val enemies = mutableListOf(
            EnemyEntity(
                id = 900,
                kind = EnemyKind.BOSS_TITAN,
                x = 1720f,
                y = g - 290f,
                width = 168f,
                height = 132f,
                hp = bossHp,
                maxHp = bossHp,
                patrolMinX = 620f,
                patrolMaxX = 2160f,
                baseY = g - 290f,
                scoreValue = 1800,
                scrapDrop = 120
            ),
            drone(901, 1340f, g - 330f, 800f, 1800f, hm),
            merc(902, 1520f, g, 1100f, 1900f, hm)
        )

        // Two optional captive elders near center/east that Zreta can escort back to the left refuge alcove!
        val refugees = mutableListOf(
            RefugeeEntity(10, "ELDER TALA", 0, 960f, g - 66f, hp = 180f, maxHp = 180f),
            RefugeeEntity(11, "ELDER MIRA", 2, 2120f, g - 66f, hp = 180f, maxHp = 180f)
        )

        var pid = 1
        val pickups = mutableListOf(
            PickupEntity(pid++, PickupKind.SCATTER_AMMO, 380f, g - 190f, 14),
            PickupEntity(pid++, PickupKind.RAIL_AMMO, 760f, g - 310f, 8),
            PickupEntity(pid++, PickupKind.MEDKIT, 1250f, g - 220f, 60),
            PickupEntity(pid++, PickupKind.EMP_PACK, 1730f, g - 310f, 3),
            PickupEntity(pid++, PickupKind.FUEL_CELL, 2100f, g - 190f, 90),
            PickupEntity(pid++, PickupKind.MEDKIT, 300f, g - 45f, 50)
        )

        return BuiltLevel(
            missionIndex = 3,
            worldWidth = w,
            groundY = g,
            safeZoneX = 180f,
            safeZoneWidth = 220f,
            spawnX = 340f,
            spawnY = g - 82f,
            platforms = platforms,
            props = props,
            enemies = enemies,
            refugees = refugees,
            drills = mutableListOf(),
            pickups = pickups,
            skyTheme = SkyTheme.CORE_CITADEL
        )
    }

    private fun merc(id: Int, x: Float, floorY: Float, minX: Float, maxX: Float, hm: Float) =
        EnemyEntity(
            id = id,
            kind = EnemyKind.MERC_TROOPER,
            x = x,
            y = floorY - 68f,
            width = 46f,
            height = 68f,
            hp = 58f * hm,
            maxHp = 58f * hm,
            patrolMinX = minX,
            patrolMaxX = maxX,
            scoreValue = 110,
            scrapDrop = 14
        )

    private fun jetMerc(id: Int, x: Float, y: Float, minX: Float, maxX: Float, hm: Float) =
        EnemyEntity(
            id = id,
            kind = EnemyKind.MERC_JETPACK,
            x = x,
            y = y,
            width = 48f,
            height = 68f,
            hp = 72f * hm,
            maxHp = 72f * hm,
            patrolMinX = minX,
            patrolMaxX = maxX,
            baseY = y,
            scoreValue = 160,
            scrapDrop = 20
        )

    private fun heavy(id: Int, x: Float, floorY: Float, minX: Float, maxX: Float, hm: Float) =
        EnemyEntity(
            id = id,
            kind = EnemyKind.HEAVY_ENFORCER,
            x = x,
            y = floorY - 86f,
            width = 62f,
            height = 86f,
            hp = 165f * hm,
            maxHp = 165f * hm,
            patrolMinX = minX,
            patrolMaxX = maxX,
            scoreValue = 260,
            scrapDrop = 30
        )

    private fun drone(id: Int, x: Float, y: Float, minX: Float, maxX: Float, hm: Float) =
        EnemyEntity(
            id = id,
            kind = EnemyKind.SCOUT_DRONE,
            x = x,
            y = y,
            width = 54f,
            height = 38f,
            hp = 48f * hm,
            maxHp = 48f * hm,
            patrolMinX = minX,
            patrolMaxX = maxX,
            baseY = y,
            scoreValue = 130,
            scrapDrop = 16
        )

    private fun spider(id: Int, x: Float, floorY: Float, minX: Float, maxX: Float, hm: Float) =
        EnemyEntity(
            id = id,
            kind = EnemyKind.SPIDER_BOT,
            x = x,
            y = floorY - 40f,
            width = 54f,
            height = 40f,
            hp = 64f * hm,
            maxHp = 64f * hm,
            patrolMinX = minX,
            patrolMaxX = maxX,
            scoreValue = 140,
            scrapDrop = 18
        )
}
