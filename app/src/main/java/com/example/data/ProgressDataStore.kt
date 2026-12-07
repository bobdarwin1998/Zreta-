package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.zretaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zreta_mars_progress"
)

class ProgressDataStore(private val context: Context) {

    private object Keys {
        val SCRAP = intPreferencesKey("scrap")
        val TOTAL_RESCUED = intPreferencesKey("total_rescued")
        val TOTAL_ELIMINATIONS = intPreferencesKey("total_eliminations")
        val HIGHEST_UNLOCKED = intPreferencesKey("highest_unlocked_mission")
        val JETPACK_LEVEL = intPreferencesKey("jetpack_level")
        val WEAPON_LEVEL = intPreferencesKey("weapon_level")
        val ARMOR_LEVEL = intPreferencesKey("armor_level")
        val GRENADE_LEVEL = intPreferencesKey("grenade_level")
        val SHIP_REPAIR_TIER = intPreferencesKey("ship_repair_tier")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val AUTO_AIM_ENABLED = booleanPreferencesKey("auto_aim_enabled")
        val JOYSTICK_SENSITIVITY = floatPreferencesKey("joystick_sensitivity")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")

        fun starsKey(index: Int) = intPreferencesKey("mission_stars_$index")
        fun bestScoreKey(index: Int) = intPreferencesKey("mission_score_$index")
    }

    val progressFlow: Flow<PlayerProgress> = context.zretaDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val stars = mutableMapOf<Int, Int>()
            val scores = mutableMapOf<Int, Int>()
            for (i in 0 until CampaignRepository.missions.size) {
                prefs[Keys.starsKey(i)]?.let { if (it > 0) stars[i] = it }
                prefs[Keys.bestScoreKey(i)]?.let { if (it > 0) scores[i] = it }
            }
            val diffName = prefs[Keys.DIFFICULTY] ?: Difficulty.RANGER.name
            val difficulty = runCatching { Difficulty.valueOf(diffName) }.getOrDefault(Difficulty.RANGER)
            PlayerProgress(
                scrap = prefs[Keys.SCRAP] ?: 50,
                totalRescued = prefs[Keys.TOTAL_RESCUED] ?: 0,
                totalEliminations = prefs[Keys.TOTAL_ELIMINATIONS] ?: 0,
                highestUnlockedMission = prefs[Keys.HIGHEST_UNLOCKED] ?: 0,
                missionStars = stars,
                missionBestScores = scores,
                jetpackLevel = prefs[Keys.JETPACK_LEVEL] ?: 1,
                weaponLevel = prefs[Keys.WEAPON_LEVEL] ?: 1,
                armorLevel = prefs[Keys.ARMOR_LEVEL] ?: 1,
                grenadeLevel = prefs[Keys.GRENADE_LEVEL] ?: 1,
                shipRepairTier = prefs[Keys.SHIP_REPAIR_TIER] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                autoAimEnabled = prefs[Keys.AUTO_AIM_ENABLED] ?: false,
                joystickSensitivity = (prefs[Keys.JOYSTICK_SENSITIVITY] ?: 0.75f).coerceIn(0.35f, 1.40f),
                difficulty = difficulty,
                hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: false
            )
        }

    suspend fun markIntroSeen() {
        context.zretaDataStore.edit { it[Keys.HAS_SEEN_INTRO] = true }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.zretaDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setAutoAimEnabled(enabled: Boolean) {
        context.zretaDataStore.edit { it[Keys.AUTO_AIM_ENABLED] = enabled }
    }

    suspend fun setJoystickSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.35f, 1.40f)
        context.zretaDataStore.edit { it[Keys.JOYSTICK_SENSITIVITY] = clamped }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.zretaDataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    suspend fun recordMissionResult(result: MissionResult) {
        context.zretaDataStore.edit { prefs ->
            val currentScrap = prefs[Keys.SCRAP] ?: 50
            prefs[Keys.SCRAP] = currentScrap + result.scrapEarned
            prefs[Keys.TOTAL_ELIMINATIONS] = (prefs[Keys.TOTAL_ELIMINATIONS] ?: 0) + result.enemiesDefeated
            prefs[Keys.TOTAL_RESCUED] = (prefs[Keys.TOTAL_RESCUED] ?: 0) + result.rescuedCount

            val prevBest = prefs[Keys.bestScoreKey(result.missionIndex)] ?: 0
            if (result.score > prevBest) {
                prefs[Keys.bestScoreKey(result.missionIndex)] = result.score
            }

            if (result.victory) {
                val prevStars = prefs[Keys.starsKey(result.missionIndex)] ?: 0
                if (result.stars > prevStars) {
                    prefs[Keys.starsKey(result.missionIndex)] = result.stars
                }
                val prevUnlocked = prefs[Keys.HIGHEST_UNLOCKED] ?: 0
                val nextIndex = (result.missionIndex + 1).coerceAtMost(CampaignRepository.missions.lastIndex)
                if (nextIndex > prevUnlocked) {
                    prefs[Keys.HIGHEST_UNLOCKED] = nextIndex
                }
            }
        }
    }

    suspend fun purchaseUpgrade(type: UpgradeType): Boolean {
        var success = false
        context.zretaDataStore.edit { prefs ->
            val currentScrap = prefs[Keys.SCRAP] ?: 50
            val currentLevel = when (type) {
                UpgradeType.JETPACK -> prefs[Keys.JETPACK_LEVEL] ?: 1
                UpgradeType.WEAPON -> prefs[Keys.WEAPON_LEVEL] ?: 1
                UpgradeType.ARMOR -> prefs[Keys.ARMOR_LEVEL] ?: 1
                UpgradeType.GRENADES -> prefs[Keys.GRENADE_LEVEL] ?: 1
                UpgradeType.SHIP_REPAIR -> prefs[Keys.SHIP_REPAIR_TIER] ?: 0
            }
            if (currentLevel >= type.maxLevel) return@edit
            val tierIdx = if (type == UpgradeType.SHIP_REPAIR) currentLevel else (currentLevel - 1)
            val cost = type.baseCost + tierIdx * type.costStep
            if (currentScrap < cost) return@edit

            prefs[Keys.SCRAP] = currentScrap - cost
            when (type) {
                UpgradeType.JETPACK -> prefs[Keys.JETPACK_LEVEL] = currentLevel + 1
                UpgradeType.WEAPON -> prefs[Keys.WEAPON_LEVEL] = currentLevel + 1
                UpgradeType.ARMOR -> prefs[Keys.ARMOR_LEVEL] = currentLevel + 1
                UpgradeType.GRENADES -> prefs[Keys.GRENADE_LEVEL] = currentLevel + 1
                UpgradeType.SHIP_REPAIR -> prefs[Keys.SHIP_REPAIR_TIER] = currentLevel + 1
            }
            success = true
        }
        return success
    }
}
