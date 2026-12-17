package com.games.crazyhighway.ui.game

import android.app.Activity
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.games.crazyhighway.ads.InterstitialAds
import com.games.crazyhighway.ads.InterstitialPolicy
import com.games.crazyhighway.ads.RewardedAds
import com.games.crazyhighway.audio.NoSoundEffects
import com.games.crazyhighway.audio.SoundEffects
import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.data.ProgressStore
import com.games.crazyhighway.data.swipeStepDpFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Mantém a corrida viva, expõe o estado do HUD e decide os anúncios. */
class GameViewModel(
    private val progress: ProgressStore,
    private val interstitial: InterstitialAds,
    private val rewarded: RewardedAds,
    private val policy: InterstitialPolicy,
    private val sounds: SoundEffects = NoSoundEffects,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) : ViewModel() {
    val controller = GameController(
        car = CarCatalog.byId(progress.progress.value.wallet.selected),
        onFinish = { stats, counted -> progress.finishRun(stats, counted) },
        onBonusCones = { amount -> progress.addBonusCones(amount) },
        missions = { progress.progress.value.missions },
        onStart = { progress.startRun() },
    )

    private val _ui = MutableStateFlow(controller.state)
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    val rewardedReady: StateFlow<Boolean> = rewarded.ready

    val vibration: Boolean get() = progress.progress.value.settings.vibration

    /** Quanto arrastar (dp) para trocar de faixa, conforme a sensibilidade escolhida. */
    val swipeStepDp: Int get() = swipeStepDpFor(progress.progress.value.settings.swipeSensitivity)

    private var showingAd = false

    fun frame(dt: Float) {
        val wasOver = controller.state.phase == GamePhase.OVER
        controller.frame(dt)
        val bits = controller.takeSounds()
        if (bits != 0 && progress.progress.value.settings.sounds) sounds.play(bits)
        if (!wasOver && controller.state.phase == GamePhase.OVER) {
            // Deixa os anúncios prontos enquanto o jogador olha o resultado.
            rewarded.preload()
            interstitial.preload()
        }
        publish()
    }

    fun press(direction: Int) = controller.press(direction)

    fun pause() {
        controller.pause()
        publish()
    }

    fun resume() {
        controller.resume()
        publish()
    }

    /** Começa uma corrida nova com o carro escolhido na garagem. */
    fun restart() {
        controller.restart(car = CarCatalog.byId(progress.progress.value.wallet.selected))
        publish()
    }

    /** Continuar depois de bater, assistindo ao premiado. */
    fun revive(activity: Activity) {
        if (showingAd || !controller.canRevive) return
        showingAd = true
        rewarded.show(activity) { earned ->
            showingAd = false
            if (earned) {
                policy.onRewardedShown(clock())
                controller.revive()
            }
            publish()
        }
    }

    /** Dobrar os cones da corrida, assistindo ao premiado. */
    fun doubleCones(activity: Activity) {
        if (showingAd) return
        showingAd = true
        rewarded.show(activity) { earned ->
            showingAd = false
            if (earned) {
                policy.onRewardedShown(clock())
                controller.doubleCones()
            }
            publish()
        }
    }

    /**
     * Saída do game over ("Jogar de novo" ou "Início"). É o único momento em que
     * o anúncio de tela cheia pode aparecer, seguindo a [InterstitialPolicy].
     */
    fun leaveGameOver(activity: Activity?, then: () -> Unit) {
        if (showingAd) return
        val seconds = controller.sim.stats.seconds
        policy.onGameOver(seconds)
        val now = clock()
        if (activity != null && policy.shouldShow(now)) {
            showingAd = true
            interstitial.show(activity) { shown ->
                showingAd = false
                if (shown) policy.onShown(clock())
                then()
            }
        } else {
            then()
        }
    }

    private fun publish() {
        val s = controller.state
        if (s != _ui.value) _ui.value = s
    }

    companion object {
        fun factory(
            progress: ProgressStore,
            interstitial: InterstitialAds,
            rewarded: RewardedAds,
            policy: InterstitialPolicy,
            sounds: SoundEffects,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { GameViewModel(progress, interstitial, rewarded, policy, sounds) }
        }
    }
}
