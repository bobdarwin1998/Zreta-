package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.game.MarsCanvasRenderer
import com.example.game.PixelSpriteBank
import com.example.ui.GameViewModel
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.HangarScreen
import com.example.ui.screens.MissionSelectScreen
import com.example.ui.screens.StoryCutsceneScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.MarsVoid
import com.example.ui.theme.ZretaMarsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ZretaMarsTheme {
                ZretaMarsApp()
            }
        }
    }
}

@Composable
fun ZretaMarsApp(
    viewModel: GameViewModel = viewModel()
) {
    val context = LocalContext.current
    val sprites = remember(context) { PixelSpriteBank(context.resources) }
    val renderer = remember(sprites) { MarsCanvasRenderer(sprites) }

    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val upgradeFeedback by viewModel.upgradeFeedback.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MarsVoid)
    ) {
        when (val screen = currentScreen) {
            is AppScreen.Title -> TitleScreen(
                progress = progress,
                renderer = renderer,
                onPlayMission = { viewModel.launchQuickPlay() },
                onOpenMissions = { viewModel.goMissionSelect() },
                onOpenHangar = { viewModel.goHangar() },
                onOpenCodex = { viewModel.goCodex() },
                onWatchIntro = { viewModel.watchIntroStory() },
                onToggleSound = { viewModel.toggleSound() },
                onToggleAutoAim = { viewModel.toggleAutoAim() },
                onJoystickSensitivityChange = { viewModel.setJoystickSensitivity(it) }
            )

            is AppScreen.MissionSelect -> MissionSelectScreen(
                progress = progress,
                onSelectDifficulty = { viewModel.setDifficulty(it) },
                onLaunchWithBriefing = { viewModel.startMissionWithBriefing(it) },
                onLaunchDirect = { viewModel.startMissionDirect(it) },
                onBack = { viewModel.navigateBack() }
            )

            is AppScreen.Hangar -> HangarScreen(
                progress = progress,
                feedbackMessage = upgradeFeedback,
                onPurchaseUpgrade = { viewModel.purchaseUpgrade(it) },
                onBack = { viewModel.navigateBack() }
            )

            is AppScreen.Codex -> CodexScreen(
                progress = progress,
                onBack = { viewModel.navigateBack() }
            )

            is AppScreen.Cutscene -> StoryCutsceneScreen(
                cutscene = screen,
                sprites = sprites,
                renderer = renderer,
                onFinish = { viewModel.finishCutscene(screen) },
                onBack = { viewModel.navigateBack() }
            )

            is AppScreen.Playing -> GamePlayScreen(
                missionIndex = screen.missionIndex,
                runNonce = screen.runNonce,
                progress = progress,
                renderer = renderer,
                soundEngine = viewModel.soundEngine,
                onToggleSound = { viewModel.toggleSound() },
                onToggleAutoAim = { viewModel.toggleAutoAim() },
                onJoystickSensitivityChange = { viewModel.setJoystickSensitivity(it) },
                onMissionFinished = { viewModel.onMissionFinished(it) },
                onRetry = { viewModel.startMissionDirect(screen.missionIndex) },
                onVictoryContinue = { viewModel.showVictoryCutsceneThenNext(screen.missionIndex) },
                onOpenHangar = { viewModel.goHangar() },
                onExitToMenu = { viewModel.goMissionSelect() }
            )
        }
    }
}
