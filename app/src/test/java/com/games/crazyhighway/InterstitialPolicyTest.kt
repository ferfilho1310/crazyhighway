package com.games.crazyhighway

import com.games.crazyhighway.ads.InterstitialPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {
    private val min = 60_000L

    @Test
    fun primeiroAnuncioNoTerceiroGameOver() {
        val p = InterstitialPolicy()
        p.onGameOver(30f); assertFalse(p.shouldShow(0))
        p.onGameOver(30f); assertFalse(p.shouldShow(0))
        p.onGameOver(30f); assertTrue(p.shouldShow(0))
    }

    @Test
    fun depoisACadaTresGameOvers() {
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver(30f) }
        p.onShown(0)
        p.onGameOver(30f); assertFalse(p.shouldShow(10 * min))
        p.onGameOver(30f); assertFalse(p.shouldShow(10 * min))
        p.onGameOver(30f); assertTrue(p.shouldShow(10 * min))
    }

    @Test
    fun intervaloMinimoDe90Segundos() {
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver(30f) }
        p.onShown(0)
        repeat(3) { p.onGameOver(30f) }
        assertFalse(p.shouldShow(89_000))
        assertTrue(p.shouldShow(90_000))
    }

    @Test
    fun nadaAte60sDepoisDoPremiado() {
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver(30f) }
        p.onRewardedShown(100_000)
        assertFalse(p.shouldShow(159_000))
        assertTrue(p.shouldShow(160_000))
    }

    @Test
    fun corridaCurtaNaoConta() {
        val p = InterstitialPolicy()
        repeat(5) { p.onGameOver(10f) }
        assertFalse(p.shouldShow(0))
        repeat(3) { p.onGameOver(15f) }
        assertTrue(p.shouldShow(0))
    }

    @Test
    fun semMostrarContinuaElegivel() {
        // Se o anúncio não estava carregado, o próximo game over tenta de novo.
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver(30f) }
        assertTrue(p.shouldShow(0))
        p.onGameOver(30f)
        assertTrue(p.shouldShow(0))
    }
}
