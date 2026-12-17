package com.games.crazyhighway

import android.app.Activity
import android.app.Application
import android.os.Handler
import android.os.Looper
import com.games.crazyhighway.ads.AdMobInterstitialAds
import com.games.crazyhighway.ads.AdMobRewardedAds
import com.games.crazyhighway.ads.AdsConsent
import com.games.crazyhighway.ads.InterstitialAds
import com.games.crazyhighway.ads.InterstitialPolicy
import com.games.crazyhighway.ads.RewardedAds
import com.games.crazyhighway.audio.MusicPlayer
import com.games.crazyhighway.audio.NoSoundEffects
import com.games.crazyhighway.audio.SoundEffects
import com.games.crazyhighway.audio.SoundPoolEffects
import com.games.crazyhighway.data.ProgressStore
import com.games.crazyhighway.data.currentDay
import com.games.crazyhighway.data.SharedPrefsProgressStore
import com.google.android.gms.ads.MobileAds
import kotlin.concurrent.thread

/** Aplicativo: guarda as dependências (injeção manual). */
class CrazyHighwayApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val interstitial = AdMobInterstitialAds(this, BuildConfig.ADMOB_INTERSTITIAL_ID)
        val rewarded = AdMobRewardedAds(this, BuildConfig.ADMOB_REWARDED_ID)
        container = AppContainer(
            progress = SharedPrefsProgressStore(this),
            interstitial = interstitial,
            rewarded = rewarded,
            consent = AdsConsent(this),
            sounds = SoundPoolEffects(this),
            music = MusicPlayer(this),
            startAds = {
                // Ordem: consentimento -> initialize fora da thread principal -> pré-carregar.
                thread(name = "ads-init") {
                    MobileAds.initialize(this) {}
                    Handler(Looper.getMainLooper()).post {
                        interstitial.enable()
                        rewarded.enable()
                    }
                }
            },
        )
    }
}

/** Dependências do app. */
class AppContainer(
    val progress: ProgressStore,
    val interstitial: InterstitialAds,
    val rewarded: RewardedAds,
    val consent: AdsConsent? = null,
    val sounds: SoundEffects = NoSoundEffects,
    val music: MusicPlayer? = null,
    private val startAds: () -> Unit = {},
) {
    val interstitialPolicy = InterstitialPolicy()

    /** Troca uma missão assistindo ao premiado (uma vez por dia). */
    fun swapMission(activity: Activity, index: Int) {
        rewarded.show(activity) { earned ->
            if (earned) {
                interstitialPolicy.onRewardedShown(android.os.SystemClock.elapsedRealtime())
                progress.swapMission(index, currentDay())
            }
        }
    }

    /** Baú diário: cones extras assistindo ao premiado (uma vez por dia). */
    fun openDailyChest(activity: Activity) {
        rewarded.show(activity) { earned ->
            if (earned) {
                interstitialPolicy.onRewardedShown(android.os.SystemClock.elapsedRealtime())
                progress.openDailyChest(currentDay())
            }
        }
    }

    /** Chamado pela Activity ao abrir: pede consentimento e depois liga os anúncios. */
    fun onActivityCreated(activity: Activity) {
        val c = consent
        if (c == null) startAds() else c.gather(activity) { startAds() }
    }
}
