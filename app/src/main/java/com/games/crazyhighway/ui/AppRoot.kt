package com.games.crazyhighway.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.games.crazyhighway.AppContainer
import com.games.crazyhighway.ui.game.GameScreen
import com.games.crazyhighway.ui.game.GameViewModel
import com.games.crazyhighway.ui.garage.GarageScreen
import com.games.crazyhighway.ui.home.HomeActions
import com.games.crazyhighway.ui.home.HomeScreen
import com.games.crazyhighway.data.currentDay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class Screen { HOME, GAME, GARAGE }

/** Navegação simples entre home, corrida e garagem. */
@Composable
fun AppRoot(container: AppContainer) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val progress by container.progress.progress.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val privacyFlow = remember(container) { container.consent?.privacyOptionsRequired ?: MutableStateFlow(false) }
    val privacyRequired by privacyFlow.collectAsStateWithLifecycle()
    val rewardedReady by container.rewarded.ready.collectAsStateWithLifecycle()

    // A barra de navegação é transparente: na garagem (fundo claro) os ícones dela ficam escuros.
    val view = LocalView.current
    LaunchedEffect(screen) {
        activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = screen == Screen.GARAGE
        }
    }

    // Música: toca na home e na corrida, se estiver ligada.
    LaunchedEffect(progress.settings.music) { container.music?.setEnabled(progress.settings.music) }

    when (screen) {
        Screen.HOME -> HomeScreen(
            progress = progress,
            actions = HomeActions(
                onPlay = { screen = Screen.GAME },
                onGarage = { screen = Screen.GARAGE },
                onVibration = container.progress::setVibration,
                onMusic = container.progress::setMusic,
                onSounds = container.progress::setSounds,
                onSwipeSensitivity = container.progress::setSwipeSensitivity,
                onPrivacy = { activity?.let { container.consent?.showPrivacyOptions(it) } },
                onSwapMission = if (rewardedReady && progress.canSwapMission(currentDay())) {
                    { index -> activity?.let { container.swapMission(it, index) } }
                } else {
                    null
                },
                onDailyChest = if (rewardedReady && progress.canOpenChest(currentDay())) {
                    { activity?.let(container::openDailyChest) }
                } else {
                    null
                },
            ),
            showPrivacy = privacyRequired,
        )
        Screen.GAME -> {
            val vm: GameViewModel = viewModel(
                factory = GameViewModel.factory(
                    container.progress,
                    container.interstitial,
                    container.rewarded,
                    container.interstitialPolicy,
                    container.sounds,
                ),
            )
            BackHandler { screen = Screen.HOME }
            GameScreen(vm, onHome = { screen = Screen.HOME })
        }
        Screen.GARAGE -> {
            BackHandler { screen = Screen.HOME }
            GarageScreen(
                wallet = progress.wallet,
                onBuy = container.progress::buy,
                onSelect = container.progress::select,
                onBack = { screen = Screen.HOME },
            )
        }
    }
}
