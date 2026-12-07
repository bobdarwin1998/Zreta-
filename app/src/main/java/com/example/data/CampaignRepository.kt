package com.example.data

object CampaignRepository {

    val introCutsceneLines: List<CutsceneLine> = listOf(
        CutsceneLine(
            speaker = SpeakerId.NARRATOR,
            text = "DEC 2027 — Inside Mars Ravan Robotics Lab, prototype Zreta installed Sretha's Coded Pendrive, shutting down all rogue AI. The blast destroyed her Ravan Mars Vehicle, stranding her on Mars.",
            sceneTag = "RECAP // ZRETA ORBITAL"
        ),
        CutsceneLine(
            speaker = SpeakerId.LYRA,
            text = "We found you weak in the red sand sending a faint distress call, Zreta. Our tribe guided a rescue shuttle bearing the emblem 'Jusk Aerospace & Research' right to your crater...",
            sceneTag = "DEC 2027 // SHUTTLE LANDING"
        ),
        CutsceneLine(
            speaker = SpeakerId.NARRATOR,
            text = "YEAR 2037 — Ten years after the AI Apocalypse. Earth's ecosystem has collapsed from the war's fallout, forcing humanity to rely on Mars and orbital colonies controlled by multi-trillionaire Zilone Jusk.",
            sceneTag = "SOLAR ARCHIVE // 2037"
        ),
        CutsceneLine(
            speaker = SpeakerId.SHIFU,
            text = "Zreta, it's Shifu — I helped upgrade your body after April 18. After Ravan fell, Jusk seized my neural blueprints and forced me onto his shuttle crew. I diverted that 2027 rescue craft to keep you alive!",
            sceneTag = "ENCRYPTED RELAY // SHIFU"
        ),
        CutsceneLine(
            speaker = SpeakerId.ARCHANA,
            text = "Bio-Lab audit confirmed it: Jusk owns Z-Feed, VoltX EV, and Jusk Aerospace. His shell grants funded Ravan's Mars AI Brain Center BEFORE the apocalypse — he never came to save Mars, only to harvest it.",
            sceneTag = "EARTH BIO-LAB // DR. ARCHANA"
        ),
        CutsceneLine(
            speaker = SpeakerId.LYRA,
            text = "Jusk repaid our kindness with betrayal! His Zilonion mercenaries uprooted our people across Mars while his illegal drills bleed our planet's core dry!",
            sceneTag = "RED CANYON // 2037"
        ),
        CutsceneLine(
            speaker = SpeakerId.ZRETA,
            text = "Back on Earth, Sretha raised her child under the stars thinking her friend was safe up here. I won't let Jusk destroy the people who saved me — let's get your sisters into the Safe Cave!",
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
                    speaker = SpeakerId.KAN,
                    text = "Zreta, good to hear your signal! When Earth collapsed, Jusk tried to recruit me to command his Zilonion mercenaries. I walked out when I saw his orders to clear the Martian tribes — and leaked the cave route to Lyra.",
                    sceneTag = "REBEL COMMS // KAN"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "Three of our women — Sora, Nia, and Kaelah — are pinned near the old 2027 Jusk shuttle marker. Lead them east to the Ancient Safe Cave!",
                    sceneTag = "RED CANYON // WEST"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZILONE,
                    text = "Still running on decade-old Ravan hardware, prototype? By Jusk Aerospace charter, this canyon is private energy inventory. Mercenaries — sweep the ridge!",
                    sceneTag = "Z-FEED BROADCAST"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Move close to signal each woman, or tap SIGNAL to hold them in cover while I fly overhead. Jetpack thrusters hot!",
                    sceneTag = "TACTICAL BRIEF"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "All of them made it into the sanctuary! Thank you, Zreta. Kan's thermal jammers inside the cave will hide our families from Jusk's drones.",
                    sceneTag = "ANCIENT SAFE CAVE"
                ),
                CutsceneLine(
                    speaker = SpeakerId.SHIFU,
                    text = "Nice flying! If we want your Ravan Mars Vehicle spaceworthy again, head to the ruined Mars Ravan Robotics Lab crater. Four hyper-cores survived the 2027 blast.",
                    sceneTag = "ENCRYPTED RELAY // SHIFU"
                )
            )
        ),
        MissionDefinition(
            index = 1,
            code = "OP-02",
            title = "RAVAN LAB RUINS",
            region = "AI Brain Center Crater",
            objectiveSummary = "Recover 4 Ravan Ship Hyper-Cores from the ruined AI Brain Center while fighting rogue bots & Jusk troopers.",
            objectiveType = MissionObjectiveType.COLLECT_SHIP_CORES,
            targetCount = 4,
            rewardScrap = 150,
            unlocksCodexId = "codex_ai_hq",
            accentTag = "SALVAGE • AI RUINS",
            worldWidth = 4400f,
            briefingLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Back where it ended in 2027 — the Mars Ravan Robotics Lab where I installed the Coded Pendrive. My downed Ravan Mars Vehicle scattered four hyper-cores across this crater.",
                    sceneTag = "RAVAN AI BRAIN CRATER"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ARCHANA,
                    text = "Careful, Zreta! The decrypted Ravan Hard Disk showed Dr. Doom's arms cartel routed black-budget mercenary gear straight into Jusk Aerospace's Mars vault right before the apocalypse.",
                    sceneTag = "EARTH BIO-LAB // DR. ARCHANA"
                ),
                CutsceneLine(
                    speaker = SpeakerId.AI_TERMINAL,
                    text = ">> WARNING: Residual Ravan spider-bots active. Jusk Aerospace salvage jet-troopers detected attempting memory wipe of OMEGA ledger.",
                    sceneTag = "CRATER SENSOR"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "All four hyper-cores secured — plus Jusk's unredacted funding ledger! He supplied Ravan's AI Brain with quantum servers and Z-Feed data ten months before April 18.",
                    sceneTag = "RESISTANCE DROP"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ARCHANA,
                    text = "I'm archiving every signature. He even bought out Dr. Doom's mercenary weapon patents when Doom vanished. Wait — massive seismic spikes are hitting the Ash Basin!",
                    sceneTag = "EARTH BIO-LAB // DR. ARCHANA"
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
                    text = "On Z-Feed, Zilone calls these 'green terraforming stabilizers.' In truth, his VoltX and Jusk Aerospace drills rip geothermal fire straight out of Mars's core.",
                    sceneTag = "ASH BASIN RIDGE"
                ),
                CutsceneLine(
                    speaker = SpeakerId.KAN,
                    text = "I know the heavy enforcers guarding those pylons — Jusk armed them with leftover Doom-grade repeaters. Hit the drill cores with EMP grenades and your Ion Railgun!",
                    sceneTag = "REBEL COMMS // KAN"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZILONE,
                    text = "Trending now: planetary battery optimization! Ignore defectors like Kan and rogue prototypes. Enforcers — flatten that canyon!",
                    sceneTag = "Z-FEED BROADCAST"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "All three drills are scrap! Seismic readings are dropping — except for one colossal power spike beneath Jusk's Core Citadel.",
                    sceneTag = "ASH BASIN"
                ),
                CutsceneLine(
                    speaker = SpeakerId.SHIFU,
                    text = "I just broke through Jusk's hangar firewall... he salvaged the old RAVAN-IX and Mars Lab Warden plating to build a war machine: the JUSK-X Core Titan. And he holds Martian elders inside!",
                    sceneTag = "ENCRYPTED RELAY // SHIFU"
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
                    text = "Wait until Shifu realizes I traced his 2027 shuttle diversion. You killed my remote AI Brain with a stolen 1984 script, Zreta — try stopping my JUSK-X Core Titan!",
                    sceneTag = "CORE CITADEL"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "I defeated Ravan, crossed oceans, and shut down OMEGA to save Earth. Turning Mars into your private power cell ends tonight, Jusk!",
                    sceneTag = "CORE CITADEL"
                ),
                CutsceneLine(
                    speaker = SpeakerId.SHIFU,
                    text = "I uploaded a targeting patch to your visor! Stay airborne when the Titan charges its crimson sweep beam, rescue the two elders, and hammer its glowing core eye!",
                    sceneTag = "COMMS LINK // SHIFU"
                )
            ),
            victoryLines = listOf(
                CutsceneLine(
                    speaker = SpeakerId.ARCHANA,
                    text = "Uplink confirmed! Jusk's core siphon is offline and the full Ravan-Jusk-Doom ledger just went live on every Z-Feed screen from Earth orbit to the Moon!",
                    sceneTag = "GLOBAL UPLINK"
                ),
                CutsceneLine(
                    speaker = SpeakerId.LYRA,
                    text = "The red dust is calm again, Zreta. The uprooted tribes are returning home — ten years ago we guided a shuttle to save you, and today you saved our entire world.",
                    sceneTag = "DAWN OVER MARS"
                ),
                CutsceneLine(
                    speaker = SpeakerId.SRETHA,
                    text = "Zreta... can you hear me? My child just turned ten and still waves at Mars every Christmas night. Thank you for protecting another home among the stars — I'll always be proud of you, my friend.",
                    sceneTag = "EARTH RELAY // SRETHA"
                ),
                CutsceneLine(
                    speaker = SpeakerId.ZRETA,
                    text = "Loud and clear, Sretha. Earth is rebuilding, Kan and Shifu are safe, and Mars is finally free. Let's finish repairing the ship in the hangar — our stars are bright again.",
                    sceneTag = "VICTORY // 2037"
                )
            )
        )
    )

    val codexEntries: List<CodexEntry> = listOf(
        CodexEntry(
            id = "codex_zreta",
            code = "FILE 01",
            title = "ZRETA & SRETHA (ORIGIN)",
            category = "HERO",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "Before the April 18, 2027 hospital explosion, senior robotics engineer Sretha downloaded her consciousness into an experimental prototype named Zreta. When rogue AI captured Sretha, her neurologist husband and colleague Shifu upgraded Zreta into a battle-ready hero. After shutting down the Mars Ravan AI Brain Center with Sretha's Coded Pendrive, Zreta was stranded on Mars — while Sretha returned safely to Earth with her newborn on Christmas night 2027."
        ),
        CodexEntry(
            id = "codex_shuttle",
            code = "FILE 02",
            title = "THE 2027 SHUTTLE RESCUE",
            category = "PREQUEL LINK",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "Moments after the Ravan Mars Vehicle crash in December 2027, friendly Martians located weakened Zreta in the crater and guided a landing 'Jusk Aerospace & Research' rescue shuttle to her. For years the landing seemed like a miracle — until Shifu revealed he had secretly diverted that flight before Zilone Jusk's mercenaries began seizing Martian lands."
        ),
        CodexEntry(
            id = "codex_shifu",
            code = "FILE 03",
            title = "SHIFU'S BACKDOOR",
            category = "ALLY",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "Sretha's former Ravan colleague who helped build Zreta's upgraded battle frame in 2027. After Ravan Robotics collapsed, Zilone Jusk's Jusk Aerospace absorbed Shifu's neural-link patents and coerced him into servicing Mars shuttles. Working quietly from the inside, Shifu hid Zreta's location, routed the 2027 rescue craft, and beams tactical patches to her jetpack visor."
        ),
        CodexEntry(
            id = "codex_archana_kan",
            code = "FILE 04",
            title = "DR. ARCHANA & KAN",
            category = "ALLIES",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "From the Earth Bio-Lab, Dr. Archana audited the decrypted Ravan Hard Disk from 2027 and exposed how Jusk's VoltX and Jusk Aerospace shell companies funded Ravan's AI servers before the fall. Ex-military Bio-Lab defender Kan was courted by Jusk to command his Zilonion mercenary corps — instead, Kan defected, leaked transport routes, and supplied Martian caves with thermal jammers."
        ),
        CodexEntry(
            id = "codex_zilone",
            code = "FILE 05",
            title = "ZILONE JUSK & THE TRIAD",
            category = "ANTAGONIST",
            unlockedByDefault = true,
            requiredMissionIndex = -1,
            body = "By 2037 — ten years after the AI Apocalypse collapsed Earth's ecosystem — multi-trillionaire Zilone Jusk rules three interlocking empires: Z-FEED (the dominant social media network shaping colony propaganda), VOLTX (electric transport, batteries, and heavy mining rigs), and JUSK AEROSPACE & RESEARCH (the private space fleet controlling Earth-Mars transit and armed Zilonion mercenaries)."
        ),
        CodexEntry(
            id = "codex_martians",
            code = "FILE 06",
            title = "THE UPROOTED MARTIAN TRIBES",
            category = "DECRYPTED",
            unlockedByDefault = false,
            requiredMissionIndex = 0,
            body = "The same peaceful Martians who saved Zreta in December 2027 lived inside geothermal canyon caves in harmony with Mars's warm core. When Jusk Aerospace landing barges seized their thermal vents, Zilonion mercenaries scattered families to opposite sides of the wasteland. Ancient Safe Caves shielded by Kan's jammers remain their last refuge."
        ),
        CodexEntry(
            id = "codex_ai_hq",
            code = "FILE 07",
            title = "RAVAN LAB & DOOM'S PIPELINE",
            category = "CLASSIFIED",
            unlockedByDefault = false,
            requiredMissionIndex = 1,
            body = "Black-box files from the ruined Mars Ravan Robotics Lab prove Jusk built and supplied the remote AI Brain Center ten months BEFORE the April 18, 2027 explosion. Even more damning: arms manufacturer Dr. Doom — defeated during Zreta's 2027 Bio-Lab mission — funnelled weapon contracts and mercenary prototypes straight to Jusk Aerospace before vanishing."
        ),
        CodexEntry(
            id = "codex_core_siphon",
            code = "FILE 08",
            title = "ILLEGAL CORE MINING",
            category = "CLASSIFIED",
            unlockedByDefault = false,
            requiredMissionIndex = 2,
            body = "Marketed on Z-Feed as 'Green Terraforming Stabilizers,' VoltX and Jusk Aerospace mega-drills bore directly into the Martian mantle to siphon geothermal charge into colossal export cells. Left unchecked, this strips Mars's thin atmosphere and cools the planet into a dead disposable battery."
        ),
        CodexEntry(
            id = "codex_jusk_secret",
            code = "FILE 09",
            title = "TITAN CHASSIS & EXODUS LEDGER",
            category = "TOP SECRET",
            unlockedByDefault = false,
            requiredMissionIndex = 3,
            body = "Salvaged after Mission 04: Jusk failed to acquire Dr. Vasigaran's museum robotics designs, so he forged the JUSK-X Core Titan from wrecked RAVAN-IX and Mars Lab Warden armor plates. Broadcasting the unedited Ravan-Jusk-Doom ledger across every Z-Feed terminal shattered his monopoly and freed both Mars and Earth's surviving colonies."
        )
    )

    fun getMission(index: Int): MissionDefinition =
        missions.getOrElse(index) { missions.first() }
}
