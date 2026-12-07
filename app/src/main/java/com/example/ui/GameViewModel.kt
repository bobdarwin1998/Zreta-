package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroSoundEngine
import com.example.data.AppScreen
import com.example.data.CampaignRepository
import com.example.data.Difficulty
import com.example.data.MissionResult
import com.example.data.PlayerProgress
import com.example.data.ProgressDataStore
import com.example.data.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = ProgressDataStore(application.applicationContext)
    val soundEngine = RetroSoundEngine()

    val progress: StateFlow<PlayerProgress> = dataStore.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlayerProgress()
        )

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Title)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _upgradeFeedback = MutableStateFlow<String?>(null)
    val upgradeFeedback: StateFlow<String?> = _upgradeFeedback.asStateFlow()

    private var runNonceCounter = 1
    private var previousScreen: AppScreen = AppScreen.Title

    init {
        viewModelScope.launch {
            dataStore.progressFlow.collect { p ->
                soundEngine.enabled = p.soundEnabled
            }
        }
    }

    fun playClick() {
        soundEngine.play(RetroSoundEngine.Sfx.UI_CLICK)
    }

    fun goTitle() {
        playClick()
        _currentScreen.value = AppScreen.Title
    }

    fun goMissionSelect() {
        playClick()
        _currentScreen.value = AppScreen.MissionSelect
    }

    fun goHangar() {
        playClick()
        _upgradeFeedback.value = null
        _currentScreen.value = AppScreen.Hangar
    }

    fun goCodex() {
        playClick()
        _currentScreen.value = AppScreen.Codex
    }

    fun launchQuickPlay() {
        playClick()
        val p = progress.value
        val targetMission = p.highestUnlockedMission.coerceIn(0, CampaignRepository.missions.lastIndex)
        if (!p.hasSeenIntro) {
            previousScreen = AppScreen.Title
            _currentScreen.value = AppScreen.Cutscene(
                title = "PROLOGUE // 2037",
                lines = CampaignRepository.introCutsceneLines,
                nextMissionIndex = targetMission,
                isIntro = true
            )
        } else {
            startMissionWithBriefing(targetMission)
        }
    }

    fun watchIntroStory() {
        playClick()
        previousScreen = _currentScreen.value
        _currentScreen.value = AppScreen.Cutscene(
            title = "PROLOGUE // 2037",
            lines = CampaignRepository.introCutsceneLines,
            nextMissionIndex = null,
            isIntro = true
        )
    }

    fun startMissionWithBriefing(missionIndex: Int) {
        playClick()
        val mission = CampaignRepository.getMission(missionIndex)
        previousScreen = AppScreen.MissionSelect
        _currentScreen.value = AppScreen.Cutscene(
            title = "${mission.code} // ${mission.title}",
            lines = mission.briefingLines,
            nextMissionIndex = mission.index,
            isIntro = false
        )
    }

    fun startMissionDirect(missionIndex: Int) {
        playClick()
        _currentScreen.value = AppScreen.Playing(
            missionIndex = missionIndex.coerceIn(0, CampaignRepository.missions.lastIndex),
            runNonce = runNonceCounter++
        )
    }

    fun finishCutscene(cutscene: AppScreen.Cutscene) {
        playClick()
        if (cutscene.isIntro) {
            viewModelScope.launch { dataStore.markIntroSeen() }
        }
        val nextMission = cutscene.nextMissionIndex
        if (nextMission != null) {
            startMissionDirect(nextMission)
        } else {
            _currentScreen.value = previousScreen
        }
    }

    fun showVictoryCutsceneThenNext(completedMissionIndex: Int) {
        playClick()
        val completed = CampaignRepository.getMission(completedMissionIndex)
        val hasNext = completedMissionIndex + 1 < CampaignRepository.missions.size
        previousScreen = AppScreen.MissionSelect
        _currentScreen.value = AppScreen.Cutscene(
            title = "${completed.code} // DEBRIEF",
            lines = completed.victoryLines,
            nextMissionIndex = if (hasNext) completedMissionIndex + 1 else null,
            isIntro = false
        )
    }

    fun onMissionFinished(result: MissionResult) {
        viewModelScope.launch {
            dataStore.recordMissionResult(result)
        }
    }

    fun toggleSound() {
        val next = !progress.value.soundEnabled
        soundEngine.enabled = next
        if (next) soundEngine.play(RetroSoundEngine.Sfx.UI_CLICK)
        viewModelScope.launch { dataStore.setSoundEnabled(next) }
    }

    fun toggleAutoAim() {
        playClick()
        val next = !progress.value.autoAimEnabled
        viewModelScope.launch { dataStore.setAutoAimEnabled(next) }
    }

    fun setJoystickSensitivity(sensitivity: Float) {
        viewModelScope.launch { dataStore.setJoystickSensitivity(sensitivity) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        playClick()
        viewModelScope.launch { dataStore.setDifficulty(difficulty) }
    }

    fun purchaseUpgrade(type: UpgradeType) {
        viewModelScope.launch {
            val ok = dataStore.purchaseUpgrade(type)
            if (ok) {
                soundEngine.play(RetroSoundEngine.Sfx.RESCUE)
                _upgradeFeedback.value = "${type.title} UPGRADED!"
            } else {
                soundEngine.play(RetroSoundEngine.Sfx.PLAYER_HURT)
                _upgradeFeedback.value = "NOT ENOUGH SCRAP — SALVAGE MORE IN MISSIONS!"
            }
        }
    }

    fun navigateBack() {
        playClick()
        when (_currentScreen.value) {
            is AppScreen.Title -> Unit
            is AppScreen.MissionSelect,
            is AppScreen.Hangar,
            is AppScreen.Codex -> _currentScreen.value = AppScreen.Title
            is AppScreen.Cutscene -> _currentScreen.value = previousScreen
            is AppScreen.Playing -> _currentScreen.value = AppScreen.MissionSelect
        }
    }
}
