package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TrafficFairnessTest {
    private val tuning = GameTuning()

    @Test
    fun toda_fileira_deixa_faixa_livre_e_corredor_anda_no_maximo_uma_faixa() {
        for (seed in 0 until 40) {
            val sim = Simulation(tuning, seed.toLong())
            var lastCorridor = sim.player.lane
            val seen = HashSet<TrafficRow>()
            val bot = PerfectBot()
            while (sim.state == RunState.RUNNING && sim.distance < 9000f) {
                for (r in sim.rows) {
                    if (seen.add(r)) {
                        assertTrue("faixa do corredor ocupada", r.blockedMask and (1 shl r.corridorLane) == 0)
                        assertTrue("todas as faixas ocupadas", Integer.bitCount(r.blockedMask) < tuning.laneCount)
                        assertTrue("corredor pulou faixas", abs(r.corridorLane - lastCorridor) <= 1)
                        lastCorridor = r.corridorLane
                    }
                }
                bot.act(sim)
                sim.step(tuning.fixedStep)
            }
        }
    }

    @Test
    fun espaco_entre_fileiras_da_tempo_de_reagir() {
        val curve = DifficultyCurve(tuning)
        for (seed in 0 until 40) {
            val sim = Simulation(tuning, seed.toLong())
            val bot = PerfectBot()
            while (sim.state == RunState.RUNNING && sim.distance < 9000f) {
                val sorted = sim.rows.sortedByDescending { it.near }
                val rel = sim.speed * (1f - tuning.trafficSpeedFraction)
                for (i in 1 until sorted.size) {
                    val gapMeters = sorted[i - 1].far - sorted[i].near - tuning.playerLength
                    val worst = Terrain.entries.maxOf { curve.fairGapSeconds(it) }
                    // velocidade atual (pode estar abaixo da do momento em que vai cruzar) – compara com folga
                    assertTrue("gap ${gapMeters / rel}s", gapMeters / (rel * 1.1f) >= worst * 0.9f)
                }
                bot.act(sim)
                sim.step(tuning.fixedStep)
            }
        }
    }

    @Test
    fun cone_nunca_obriga_a_bater() {
        var total = 0
        for (seed in 0 until 30) {
            val sim = Simulation(tuning, seed.toLong())
            val bot = PerfectBot()
            val checked = HashSet<Cone>()
            val reach = tuning.playerLength / 2f + 0.5f
            while (sim.state == RunState.RUNNING && sim.distance < 6000f) {
                for (c in sim.cones) {
                    if (c in checked || abs(c.z - tuning.playerZ) > reach) continue
                    checked += c
                    for (v in sim.vehicles) {
                        if (v.lane != c.lane) continue
                        val overlap = v.nearEdge > tuning.playerZ - reach && v.farEdge < tuning.playerZ + reach
                        assertTrue("cone ao lado de um veículo (seed $seed)", !overlap)
                    }
                }
                bot.act(sim)
                sim.step(tuning.fixedStep)
            }
            total += checked.size
        }
        assertTrue(total > 100)
    }

    @Test
    fun todo_veiculo_aparece_com_tempo_de_reagir_mesmo_na_velocidade_maxima() {
        // Sem avisos na tela: o que garante a justiça é ver o veículo sair da neblina cedo.
        var seen = 0
        for (seed in 0 until 10) {
            val sim = Simulation(tuning, seed.toLong())
            val bot = PerfectBot()
            val firstVisible = HashMap<Int, Float>()
            while (sim.state == RunState.RUNNING && sim.distance < 12000f) {
                for (v in sim.vehicles) {
                    if (v.id !in firstVisible && v.nearEdge >= sim.visibleZ()) {
                        val ahead = (tuning.playerZ - tuning.playerLength / 2f) - v.nearEdge
                        val relSpeed = sim.speed * (1f - tuning.trafficSpeedFraction)
                        firstVisible[v.id] = ahead / relSpeed
                    }
                }
                bot.act(sim)
                sim.step(tuning.fixedStep)
            }
            for ((_, seconds) in firstVisible) {
                seen++
                assertTrue("visto só $seconds s antes", seconds >= 1.2f)
            }
        }
        assertTrue(seen > 100)
    }

    @Test
    fun bot_perfeito_nunca_bate() {
        var crashes = 0
        val seeds = 120
        for (seed in 0 until seeds) {
            val sim = runBot(seed.toLong(), 20000f) { PerfectBot().act(it) }
            if (sim.state == RunState.CRASHED) crashes++
        }
        assertEquals("bateu em $crashes de $seeds", 0, crashes)
    }
}
