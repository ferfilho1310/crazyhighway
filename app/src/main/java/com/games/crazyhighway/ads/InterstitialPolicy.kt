package com.games.crazyhighway.ads

/**
 * Quando mostrar o anúncio de tela cheia (spec 005), em Kotlin puro e testado:
 * - só ao sair do game over, nunca durante a corrida;
 * - a cada [everyGameOvers] game overs, a partir do [firstGameOver]º;
 * - pelo menos [minIntervalMs] entre dois anúncios;
 * - nenhum até [afterRewardedMs] depois de um anúncio premiado;
 * - corridas com menos de [minRunSeconds] não contam.
 */
class InterstitialPolicy(
    private val everyGameOvers: Int = 3,
    private val firstGameOver: Int = 3,
    private val minIntervalMs: Long = 90_000L,
    private val afterRewardedMs: Long = 60_000L,
    private val minRunSeconds: Float = 15f,
) {
    private var counted = 0
    private var countedAtLastShow = 0
    private var lastShownAt: Long? = null
    private var lastRewardedAt: Long? = null

    fun onGameOver(runSeconds: Float) {
        if (runSeconds >= minRunSeconds) counted++
    }

    fun shouldShow(now: Long): Boolean {
        if (counted < firstGameOver) return false
        val needed = if (lastShownAt == null) firstGameOver else everyGameOvers
        if (counted - countedAtLastShow < needed) return false
        lastShownAt?.let { if (now - it < minIntervalMs) return false }
        lastRewardedAt?.let { if (now - it < afterRewardedMs) return false }
        return true
    }

    fun onShown(now: Long) {
        lastShownAt = now
        countedAtLastShow = counted
    }

    fun onRewardedShown(now: Long) {
        lastRewardedAt = now
    }
}
