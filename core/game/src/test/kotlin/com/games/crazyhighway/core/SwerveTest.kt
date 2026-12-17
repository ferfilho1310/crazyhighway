package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Carros que trocam de faixa "do nada" (spec 003, H6). */
class SwerveTest {
    /** Todo carro elegível troca de faixa, para testar no pior caso. */
    private val always = GameTuning(swerveStartMeters = 0f, swerveBaseChance = 1f, swerveChancePerKm = 0f, swerveMaxChance = 1f)

    @Test
    fun botPerfeitoNuncaBateMesmoComTodosTrocando() {
        var swerves = 0
        for (seed in 0 until 80) {
            val sim = Simulation(always, seed.toLong())
            val bot = PerfectBot()
            val seen = HashSet<Int>()
            while (sim.state == RunState.RUNNING && sim.distance < 8000f) {
                bot.act(sim)
                sim.step(always.fixedStep)
                for (v in sim.vehicles) if (v.swerveState == SwerveState.MOVING && seen.add(v.id)) swerves++
            }
            assertEquals("bateu na semente $seed", RunState.RUNNING, sim.state)
        }
        assertTrue("poucas trocas: $swerves", swerves > 500)
    }

    @Test
    fun nuncaFechaOCorredorNemPulaFaixa() {
        for (seed in 0 until 40) {
            val sim = Simulation(always, seed.toLong())
            val bot = PerfectBot()
            val startLane = HashMap<Int, Int>()
            while (sim.state == RunState.RUNNING && sim.distance < 6000f) {
                bot.act(sim)
                sim.step(always.fixedStep)
                for (r in sim.rows) {
                    assertTrue("corredor fechado", r.blockedMask and (1 shl r.corridorLane) == 0)
                }
                for (v in sim.vehicles) {
                    val first = startLane.getOrPut(v.id) { if (v.swerveState == SwerveState.MOVING || v.swerveState == SwerveState.DONE) v.lane - v.swerveDir else v.lane }
                    assertTrue(kotlin.math.abs(v.lane - first) <= 1)
                }
            }
        }
    }

    @Test
    fun trocaTerminaComTempoDeReagir() {
        val fair = DifficultyCurve(always).fairGapSeconds(Terrain.SNOW)
        var checked = 0
        for (seed in 0 until 30) {
            val sim = Simulation(always, seed.toLong())
            val bot = PerfectBot()
            val blinkStart = HashMap<Int, Float>()
            val moveStart = HashMap<Int, Float>()
            val prev = HashMap<Int, SwerveState>()
            val front = always.playerZ - always.playerLength / 2f
            while (sim.state == RunState.RUNNING && sim.distance < 6000f) {
                bot.act(sim)
                sim.step(always.fixedStep)
                val rel = sim.speed * (1f - always.trafficSpeedFraction)
                for (v in sim.vehicles) {
                    val before = prev[v.id]
                    if (v.swerveState != before) {
                        when (v.swerveState) {
                            SwerveState.BLINKING -> blinkStart[v.id] = sim.elapsed
                            SwerveState.MOVING -> moveStart[v.id] = sim.elapsed
                            SwerveState.DONE -> {
                                val blinked = moveStart.getValue(v.id) - blinkStart.getValue(v.id)
                                assertTrue("esperou só $blinked s", blinked >= always.swerveBlinkSeconds - 0.01f)
                                val ttc = (front - v.nearEdge) / rel
                                assertTrue("terminou a $ttc s do jogador", ttc >= fair)
                                checked++
                            }
                            else -> Unit
                        }
                        prev[v.id] = v.swerveState
                    }
                }
            }
        }
        assertTrue(checked > 100)
    }

    @Test
    fun naoAconteceNaPrimeiraPraia() {
        val curve = DifficultyCurve(GameTuning())
        assertEquals(0f, curve.swerveChanceAt(100f), 0f)
        assertTrue(curve.swerveChanceAt(600f) > 0f)
        assertTrue(curve.swerveChanceAt(50000f) <= GameTuning().swerveMaxChance)
        val sim = Simulation(GameTuning(), 1)
        val bot = PerfectBot()
        while (sim.distance < 350f) {
            bot.act(sim); sim.step(sim.tuning.fixedStep)
            assertTrue(sim.vehicles.none { it.swerveState != SwerveState.NONE })
        }
    }
}
