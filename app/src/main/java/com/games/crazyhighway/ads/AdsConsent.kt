package com.games.crazyhighway.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consentimento com o UMP (exigido para anúncios na Europa, no Reino Unido e em
 * alguns estados dos EUA). Os anúncios só começam depois dele.
 */
class AdsConsent(context: Context) {
    private val info: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val started = AtomicBoolean(false)
    private val privacyRequired = MutableStateFlow(false)

    /** Mostrar o botão "Opções de privacidade" na home. */
    val privacyOptionsRequired: StateFlow<Boolean> = privacyRequired.asStateFlow()

    /** Pede/atualiza o consentimento e chama [onCanRequestAds] uma única vez, quando liberado. */
    fun gather(activity: Activity, onCanRequestAds: () -> Unit) {
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    refresh()
                    if (info.canRequestAds()) start(onCanRequestAds)
                }
            },
            { _ ->
                if (info.canRequestAds()) start(onCanRequestAds)
            },
        )
        // Consentimento de uma sessão anterior: já pode começar sem esperar a atualização.
        if (info.canRequestAds()) start(onCanRequestAds)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> refresh() }
    }

    private fun refresh() {
        privacyRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun start(onCanRequestAds: () -> Unit) {
        if (started.compareAndSet(false, true)) onCanRequestAds()
    }
}
