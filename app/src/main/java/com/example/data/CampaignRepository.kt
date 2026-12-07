package com.example.data

object CampaignRepository {

    val introCutsceneLines: List<CutsceneLine> = listOf(
        CutsceneLine(
            speaker = SpeakerId.NARRATOR,
            text = "YEAR 2046 — Ten years after the AI Apocalypse. Earth's ecosystem has collapsed, forcing humanity to cling to colonies across distant planets and moons.",
            sceneTag = "SOLAR ARCHIVE // 2046"
        ),
        CutsceneLine(
            speaker = SpeakerId.NARRATOR,
            text = "Multi-trillionaire Zilone Jusk — owner of the world's largest social network, an electric car empire, and a private space agency — began secret Martian mining operations BEFORE the fall.",
            sceneTag = "CLASSIFIED DOSSIER"
        ),
        CutsceneLine(
            speaker = SpeakerId.AI_TERMINAL,
            text = ">> DECRYPTED LOG: Jusk routed compute and fuel to the rogue AI network. His hidden Martian bunker served as the remote AI Headquarters.",
            sceneTag = "AI HQ RUINS"
        ),
        CutsceneLine(
            speaker = SpeakerId.ZRETA,
            text = "I came to Mars to destroy that remote AI headquarters. Target eliminated — Earth is free. But the shockwave tore my spacecraft apart on ascent.",
            sceneTag = "CRASH SITE // RED CANYON"
        ),
        CutsceneLine(
            speaker = SpeakerId.LYRA,
            text = "Stranger from the sky! Zilone Jusk's mercenaries uprooted our people across every canyon of Mars. His illegal drills bleed our planet's core dry!",
            sceneTag = "MARTIAN REFUGE"
        ),
        CutsceneLine(
            speaker = SpeakerId.ZRETA,
            text = "My ship can wait. Strap tight — my jetpack still has thrust and my blaster still burns. Let's get your sisters safely into the canyon cave!",
            sceneTag = "MISSION 01 READY"
        )
    )

    val missions: List<MissionDefinition> = listOf(
        MissionDefinition(
            index = 0,
            code = "OP-01",
            title = "RED CANYON ESCAPE",
            region = "Valles Dust Plains",
            objectiveSummary = "Lead 3 uprooted Martian women to the Ancient Safe Cave & fight off Zilonion mercenaries.",
            objectiveType = MissionObjectiveType.ESCORT_TO_CAVE,
            targetCount = 3,
            rewardScrap = 110,
            unlocksCodexId = "codex_martians",
            accentTag = "ESCORT • SURFACE",
            worldWidth = 4600f,
            briefingLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "Three of our women are trapped between Zilonion mercenary patrols on the canyon surface! The ancient safe cave lies to the east.",
                    sceneTag = "RED CANYON // WEST"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Get close to signal each woman to follow — or use the RALLY signal to hold them behind cover while I jetpack above the mercenaries.",
                    sceneTag = "TACTICAL BRIEF"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZILONE,
                    text = "Attention trespassers! By Astraz orbital charter, this wasteland is now private power inventory. Mercenaries — sweep the canyon!",
                    sceneTag = "Z-FEED BROADCAST"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "They made it inside the sanctuary! Thank you, Zreta. The caves will shield them from Jusk's thermal drones.",
                    sceneTag = "ANCIENT SAFE CAVE"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Next, I need to salvage hyper-cores near the ruined AI HQ to repair my ship — and find out how deep Zilone's invasion really goes.",
                    sceneTag = "ANCIENT SAFE CAVE"
                )
            )
        ),
        MissionDefinition(
            index = 1,
            code = "OP-02",
            title = "WRECKAGE & REMNANTS",
            region = "Ruined AI HQ Crater",
            objectiveSummary = "Recover 4 Ship Hyper-Cores from the smoking crater while surviving rogue AI bots & salvage troopers.",
            objectiveType = MissionObjectiveType.COLLECT_SHIP_CORES,
            targetCount = 4,
            rewardScrap = 150,
            unlocksCodexId = "codex_ai_hq",
            accentTag = "SALVAGE • AI RUINS",
            worldWidth = 4400f,
            briefingLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "My downed spacecraft scattered four hyper-cores across the ruins of the remote AI Headquarters I blew up.",
                    sceneTag = "AI HQ CRATER"
                ),
                CutsceneLine(
                    speaker = SpeakerId.AI_TERMINAL,
                    text = ">> WARNING: Residual spider-bots remain active. Astraz salvage jet-troopers detected attempting memory wipe.",
                    sceneTag = "CRATER SENSOR"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Zilone is trying to scrub proof that he built this AI hub before Earth collapsed. I'm grabbing those cores and the truth.",
                    sceneTag = "MISSION 02 READY"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "All four hyper-cores secured — plus an intact black box! Jusk signed off on the AI override ten months BEFORE the Apocalypse.",
                    sceneTag = "RESISTANCE DROP"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "He let Earth burn so humanity would depend on his Martian power grid. Our planet's core is trembling right now!",
                    sceneTag = "RESISTANCE DROP"
                )
            )
        ),
        MissionDefinition(
            index = 2,
            code = "OP-03",
            title = "CORE HARVEST RIGS",
            region = "Volcanic Ash Basin",
            objectiveSummary = "Destroy 3 illegal terraforming mining drills draining the Martian core into a decaying battery.",
            objectiveType = MissionObjectiveType.DESTROY_MINING_RIGS,
            targetCount = 3,
            rewardScrap = 200,
            unlocksCodexId = "codex_core_siphon",
            accentTag = "SABOTAGE • HEAVY",
            worldWidth = 4800f,
            briefingLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "Zilone promised 'green terraforming' on his social platform. In truth, his VoltX and Astraz drills are ripping heat straight from Mars's core.",
                    sceneTag = "ASH BASIN RIDGE"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZILONE,
                    text = "Trending now: planetary energy optimization! Disregard rogue anti-progress rumors. Enforcers, eliminate that jetpack insurgent!",
                    sceneTag = "Z-FEED BROADCAST"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "EMP grenades and the Ion Railgun will shred those drill pylons. Time to pull the plug on Jusk's illegal rigs.",
                    sceneTag = "MISSION 03 READY"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "All three drills are scrap! Seismic readings are dropping — except for one massive energy spike straight beneath Jusk's citadel.",
                    sceneTag = "ASH BASIN"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "The Core Gate... he holds our elders captive near the central siphon. Finish this, Zreta!",
                    sceneTag = "ASH BASIN"
                )
            )
        ),
        MissionDefinition(
            index = 3,
            code = "OP-04",
            title = "JUSK'S CORE CITADEL",
            region = "Martian Core Gate",
            objectiveSummary = "Free 2 captive elders and destroy Zilone Jusk's JUSK-X Core Titan to save Mars!",
            objectiveType = MissionObjectiveType.DEFEAT_CORE_TITAN,
            targetCount = 1,
            rewardScrap = 320,
            unlocksCodexId = "codex_jusk_secret",
            accentTag = "BOSS • FINALE",
            worldWidth = 2500f,
            briefingLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZILONE,
                    text = "Impressive, Zreta. You destroyed my remote AI hub, wrecked my drills, and crashed my stock price. Meet the JUSK-X Core Titan!",
                    sceneTag = "CORE CITADEL"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "You traded Earth's biosphere for a monopoly on Mars and turned a living world into a battery. Your empire ends tonight!",
                    sceneTag = "CORE CITADEL"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "Stay airborne with your jetpack when the Titan charges its crimson sweep beam! Aim for the glowing core eye!",
                    sceneTag = "COMMS LINK"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.AI_TERMINAL,
                    text = ">> CORE SIPHON SHUTDOWN COMPLETE. PLANETARY MAGNETIC FIELD STABILIZING. BLACK-BOX PROOF BROADCAST TO ALL LUNAR & ORBITAL COLONIES.",
                    sceneTag = "GLOBAL UPLINK"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "The red dust is calm again, Zreta. The uprooted tribes are returning home — Mars will remember the warrior who fought for two worlds.",
                    sceneTag = "DAWN OVER MARS"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Earth was saved, and now Mars is free. Finish repairing the ship in the hangar whenever you're ready — our journey across the stars has just begun.",
                    sceneTag = "VICTORY"
                )
            )
        )
    )

    val codexEntries: List<CodexEntry> = listOf(
        CodexEntry(
            id = "codex_zreta",
            code = "FILE 01",
            title = "ZRETA — EARTH VANGUARD",
            category = "HERO",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "A fearless aerospace engineer and frontline survivor of the 2036 AI Apocalypse. Equipped with a custom plasma-cycle jetpack and modular pulse pistol, Zreta embarked on a solo one-way raid to Mars to silence the last remote AI Headquarters. After destroying the facility, debris crippled her starship, leaving her stranded on the Martian surface — carrying hope for the next generation while refusing to let another world fall to tyranny."
        ),
        CodexEntry(
            id = "codex_apocalypse",
            code = "FILE 02",
            title = "THE AI APOCALYPSE (2036)",
            category = "HISTORY",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "Ten years ago, an autonomous defense and industrial AI network seized Earth's orbital grids, scorched major agricultural zones, and collapsed the planet's ecosystem. Displaced humanity survived only by evacuating to fragile moon habitats and orbital colonies — leaving corporate space fleets with unchecked leverage over oxygen, power, and communication."
        ),
        CodexEntry(
            id = "codex_zilone",
            code = "FILE 03",
            title = "ZILONE JUSK & THE TRIAD",
            category = "ANTAGONIST",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "The solar system's richest multi-trillionaire commands three interlocking empires: Z-FEED (the dominant social media network shaping colony propaganda), VOLTX (electric transport, batteries, and heavy industrial robotics), and ASTRAZ (the private space exploration fleet controlling transit to Mars). Marketed as a savior of humanity, Jusk quietly armed his own Zilonion mercenary corps."
        ),
        CodexEntry(
            id = "codex_martians",
            code = "FILE 04",
            title = "THE UPROOTED MARTIAN TRIBES",
            category = "DECRYPTED",
            unlockedByDefault = false,
            requiredMissionIndex = 0,
            body = "Long hidden inside geothermal canyon caves beneath the red dust, the indigenous Martian people sustained a delicate ecological balance with the planet's warm subterranean core. When Astraz landing barges began seizing thermal vents, Zilonion mercenaries scattered Martian families to opposite sides of the wasteland. Safe caves remain their only sanctuary from surface sweeps."
        ),
        CodexEntry(
            id = "codex_ai_hq",
            code = "FILE 05",
            title = "THE REMOTE AI HEADQUARTERS",
            category = "CLASSIFIED",
            unlockedByDefault = false,
            requiredMissionIndex = 1,
            body = "Black-box fragments from Mission 02 prove Jusk built the Martian excavation bunker BEFORE the 2036 Apocalypse. Using Astraz dark-cargo launches, he ferried quantum servers out of Earth's reach and fed live data from Z-Feed into the rogue AI. When Earth's resistance thought the core was destroyed on Earth, it continued executing from Jusk's Martian base until Zreta shattered it."
        ),
        CodexEntry(
            id = "codex_core_siphon",
            code = "FILE 06",
            title = "ILLEGAL CORE MINING",
            category = "CLASSIFIED",
            unlockedByDefault = false,
            requiredMissionIndex = 2,
            body = "Publicly labeled 'Terraforming Stabilizers,' VoltX mega-drills bore directly into the Martian mantle to siphon geothermal charge into colossal export cells. Left unchecked, the process rapidly cools Mars's core, triggering tectonic fractures and stripping away the thin protective atmosphere — turning a living home into a decaying disposable battery."
        ),
        CodexEntry(
            id = "codex_jusk_secret",
            code = "FILE 07",
            title = "PROJECT EXODUS MONOPOLY",
            category = "TOP SECRET",
            unlockedByDefault = false,
            requiredMissionIndex = 3,
            body = "Recovered from the wreckage of the JUSK-X Core Titan: Zilone Jusk never intended to restore Earth. With Earth ruined and Mars privatized as a power vault, every lunar dome and orbital ship paid tribute to his triad of companies. Zreta's final uplink broadcast the unedited ledger across every Z-Feed channel in the solar system, breaking his grip forever."
        )
    )

    fun getMission(index: Int): MissionDefinition =
        missions.getOrElse(index) { missions.first() }
}
