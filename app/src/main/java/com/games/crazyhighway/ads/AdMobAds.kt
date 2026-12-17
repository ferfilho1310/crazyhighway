package com.games.crazyhighway.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tenta de novo depois de uma falha de carregamento, com espera crescente (até 2 min). */
private class Retry(private val action: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var attempt = 0

    fun failed() {
        attempt++
        val delayMs = (5_000L shl (attempt - 1).coerceAtMost(5)).coerceAtMost(120_000L)
        handler.postDelayed({ action() }, delayMs)
    }

    fun succeeded() {
        attempt = 0
    }
}

class AdMobInterstitialAds(
    private val context: Context,
    private val unitId: String,
) : InterstitialAds {
    private var ad: InterstitialAd? = null
    private var loading = false
    private var enabled = false
    private val retry = Retry { preload() }

    /** Chamado depois do consentimento e do MobileAds.initialize. */
    fun enable() {
        enabled = true
        preload()
    }

    override fun preload() {
        if (!enabled || ad != null || loading || unitId.isBlank()) return
        loading = true
        InterstitialAd.load(context, unitId, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(loaded: InterstitialAd) {
                ad = loaded
                loading = false
                retry.succeeded()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loading = false
                retry.failed()
            }
        })
    }

    override fun show(activity: Activity, onDone: (Boolean) -> Unit) {
        val current = ad
        if (current == null) {
            onDone(false)
            preload()
            return
        }
        ad = null
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                onDone(true)
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                onDone(false)
                preload()
            }
        }
        current.show(activity)
    }
}

class AdMobRewardedAds(
    private val context: Context,
    private val unitId: String,
) : RewardedAds {
    private var ad: RewardedAd? = null
    private var loading = false
    private var enabled = false
    private val retry = Retry { preload() }
    private val state = MutableStateFlow(false)
    override val ready: StateFlow<Boolean> = state.asStateFlow()

    fun enable() {
        enabled = true
        preload()
    }

    override fun preload() {
        if (!enabled || ad != null || loading || unitId.isBlank()) return
        loading = true
        RewardedAd.load(context, unitId, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) {
                ad = loaded
                loading = false
                state.value = true
                retry.succeeded()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loading = false
                retry.failed()
            }
        })
    }

    override fun show(activity: Activity, onDone: (Boolean) -> Unit) {
        val current = ad
        if (current == null) {
            onDone(false)
            preload()
            return
        }
        ad = null
        state.value = false
        var earned = false
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                onDone(earned)
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                onDone(false)
                preload()
            }
        }
        current.show(activity) { earned = true }
    }
}
