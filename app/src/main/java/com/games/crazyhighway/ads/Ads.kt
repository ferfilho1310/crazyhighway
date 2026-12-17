package com.games.crazyhighway.ads

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Anúncio de tela cheia. [show] sempre chama [onDone], com ou sem anúncio. */
interface InterstitialAds {
    fun preload()
    fun show(activity: Activity, onDone: (shown: Boolean) -> Unit)
}

/** Anúncio premiado. [onDone] recebe true se o jogador ganhou a recompensa. */
interface RewardedAds {
    val ready: StateFlow<Boolean>
    fun preload()
    fun show(activity: Activity, onDone: (rewarded: Boolean) -> Unit)
}

/** Sem anúncios (previews, testes). */
object NoInterstitialAds : InterstitialAds {
    override fun preload() = Unit
    override fun show(activity: Activity, onDone: (Boolean) -> Unit) = onDone(false)
}

/** Premiado que recompensa na hora (previews, testes). */
class InstantRewardedAds : RewardedAds {
    private val state = MutableStateFlow(true)
    override val ready: StateFlow<Boolean> = state.asStateFlow()
    override fun preload() = Unit
    override fun show(activity: Activity, onDone: (Boolean) -> Unit) = onDone(true)
}
