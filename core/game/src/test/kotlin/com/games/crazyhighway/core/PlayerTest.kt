package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTest {
    private val tuning = GameTuning()

    private fun finish(p: Player) {
        repeat(200) { p.update(0.01f, tuning.laneChangeSeconds) }
    }

    @Test
    fun comecaNaFaixaDoMeio() {
        val p = Player(tuning)
        assertEquals(1, p.lane)
        assertEquals(0f, p.x, 1e-4f)
    }

    @Test
    fun trocaDeFaixaParaOsDoisLados() {
        val p = Player(tuning)
        p.press(-1)
        finish(p)
        assertEquals(0, p.lane)
        assertEquals(tuning.laneX(0), p.x, 1e-4f)
        p.press(1); finish(p)
        p.press(1); finish(p)
        assertEquals(2, p.lane)
    }

    @Test
    fun ignoraToqueParaForaNaPonta() {
        val p = Player(tuning)
        p.press(-1); finish(p)
        p.press(-1); finish(p)
        assertEquals(0, p.lane)
        assertFalse(p.isChanging)
    }

    @Test
    fun trocaLevaOTempoConfigurado() {
        val p = Player(tuning)
        p.press(1)
        p.update(tuning.laneChangeSeconds * 0.5f, tuning.laneChangeSeconds)
        assertTrue(p.isChanging)
        p.update(tuning.laneChangeSeconds * 0.51f, tuning.laneChangeSeconds)
        assertFalse(p.isChanging)
    }

    @Test
    fun guardaNoMaximoUmComandoDuranteATroca() {
        val p = Player(tuning)
        p.press(-1)
        p.press(1)
        p.press(1) // substitui, não acumula
        finish(p)
        assertEquals(1, p.lane)
        assertEquals(2, p.changesStarted)
    }

    @Test
    fun ignoraDirecaoZero() {
        val p = Player(tuning)
        p.press(0)
        assertFalse(p.isChanging)
    }
}
