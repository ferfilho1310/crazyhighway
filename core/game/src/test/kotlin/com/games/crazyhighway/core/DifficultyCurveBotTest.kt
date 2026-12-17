package com.games.crazyhighway.core

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Curva de dificuldade medida com um jogador casual simulado (spec 003):
 * reação de 0,4 s, 15% de distrações (percebe o obstáculo muito em cima)
 * e 8% de escolhas erradas. Se falhar depois de mexer no [GameTuning], recalibrar.
 */
class DifficultyCurveBotTest {

    @Test
    fun jogadorCasualFicaNasFaixasAlvo() {
        val runs = 300
        val distances = FloatArray(runs)
        for (i in 0 until runs) {
            val bot = CasualBot(seed = 1000L + i, mistakeRate = 0.08f, lapseRate = 0.15f)
            distances[i] = runBot(i.toLong(), 30000f) { bot.act(it) }.distance
        }
        distances.sort()
        val median = distances[runs / 2]
        val snow = distances.count { it >= 1500f } / runs.toFloat()
        val far = distances.count { it >= 3000f } / runs.toFloat()
        println("casual: mediana=${median.toInt()} m, neve=${(snow * 100).toInt()}%, 3 km=${(far * 100).toInt()}%, máx=${distances.last().toInt()} m")
        assertTrue("mediana $median", median in 800f..1200f)
        assertTrue("chegam à neve: $snow", snow in 0.25f..0.45f)
        assertTrue("passam de 3 km: $far", far in 0.02f..0.12f)
        // a dificuldade não para de subir: uma hora todo mundo bate
        assertTrue("alguém foi longe demais: ${distances.last()}", distances.last() < 8000f)
        // ninguém deve morrer nos 3 primeiros segundos
        assertTrue(distances.first() > GameTuning().baseSpeed * GameTuning().initialSafeSeconds)
    }
}
