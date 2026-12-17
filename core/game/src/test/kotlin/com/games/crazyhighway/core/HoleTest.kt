package com.games.crazyhighway.core

import com.games.crazyhighway.core.render.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HoleTest {
    private val tuning = GameTuning()

    @Test
    fun caiNoBuracoEACorridaAcaba() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear(); sim.holes.clear()
        sim.holes += Hole(sim.player.x, tuning.playerZ - 15f, sim.player.lane, tuning.holeLength, tuning.holeWidth, 0)
        repeat(2000) { if (sim.state == RunState.RUNNING) sim.step(tuning.fixedStep) }
        assertEquals(RunState.CRASHED, sim.state)
        assertEquals(CrashReason.HOLE, sim.crashReason)
        assertTrue(sim.events.crashed)
    }

    @Test
    fun buracoNaFaixaVizinhaNaoDerruba() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear(); sim.holes.clear()
        sim.holes += Hole(tuning.laneX(0), tuning.playerZ - 15f, 0, tuning.holeLength, tuning.holeWidth, 0)
        repeat(300) { sim.step(tuning.fixedStep) }
        assertEquals(RunState.RUNNING, sim.state)
    }

    @Test
    fun buracoNuncaFicaNoCorredorENemNoComecoDaCorrida() {
        var total = 0
        for (seed in 0 until 40) {
            val sim = Simulation(tuning, seed.toLong())
            val bot = PerfectBot()
            val checked = HashSet<Hole>()
            while (sim.state == RunState.RUNNING && sim.distance < 6000f) {
                bot.act(sim)
                sim.step(tuning.fixedStep)
                for (o in sim.holes) {
                    if (o in checked || abs(o.z - tuning.playerZ) > o.length / 2f) continue
                    checked += o
                    // no instante em que o buraco passa pelo jogador, a faixa dele não é o corredor da fileira ao lado
                    val back = tuning.playerZ + tuning.playerLength / 2f
                    val front = tuning.playerZ - tuning.playerLength / 2f
                    for (r in sim.rows) {
                        if (r.near > front && r.far < back) assertTrue("buraco no corredor (seed $seed)", r.corridorLane != o.lane)
                    }
                    assertTrue("buraco no respiro inicial", sim.elapsed > tuning.initialSafeSeconds)
                }
            }
            assertEquals(RunState.RUNNING, sim.state)
            total += checked.size
        }
        assertTrue("poucos buracos: $total", total > 100)
    }

    @Test
    fun continuarLimpaOsBuracosPerto() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear(); sim.holes.clear()
        sim.holes += Hole(sim.player.x, tuning.playerZ - 5f, sim.player.lane, tuning.holeLength, tuning.holeWidth, 0)
        repeat(600) { if (sim.state == RunState.RUNNING) sim.step(tuning.fixedStep) }
        assertEquals(CrashReason.HOLE, sim.crashReason)
        assertTrue(sim.revive())
        assertTrue(sim.holes.none { it.z + it.length / 2f > tuning.playerZ - 40f })
        assertEquals(CrashReason.NONE, sim.crashReason)
    }

    @Test
    fun carroSomeDepoisDeCair() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear(); sim.holes.clear()
        sim.holes += Hole(sim.player.x, tuning.playerZ - 5f, sim.player.lane, tuning.holeLength, tuning.holeWidth, 0)
        repeat(600) { if (sim.state == RunState.RUNNING) sim.step(tuning.fixedStep) }
        val builder = SceneBuilder(tuning)
        val before = builder.build(sim, CarCatalog.default, 1080f, 1920f).size
        repeat(10) { sim.advance(0.05f) }
        val after = builder.build(sim, CarCatalog.default, 1080f, 1920f).size
        assertTrue("o carro devia sumir ($before -> $after)", after < before)
    }

    @Test
    fun pistaFicaMaisCheiaDeCarrosEBuracosComADistancia() {
        val carsEarly = HashSet<Int>(); val carsLate = HashSet<Int>()
        val holesEarly = HashSet<Hole>(); val holesLate = HashSet<Hole>()
        for (seed in 0 until 10) {
            val sim = Simulation(tuning, seed.toLong())
            val bot = PerfectBot()
            while (sim.state == RunState.RUNNING && sim.distance < 4000f) {
                bot.act(sim)
                sim.step(tuning.fixedStep)
                val early = sim.distance in 200f..1200f
                val late = sim.distance in 3000f..4000f
                for (v in sim.vehicles) if (early) carsEarly += v.id + seed * 100000 else if (late) carsLate += v.id + seed * 100000
                for (o in sim.holes) if (early) holesEarly += o else if (late) holesLate += o
            }
            assertEquals(RunState.RUNNING, sim.state)
        }
        // por metro de pista o trânsito fica parecido (a velocidade sobe); por segundo, bem mais cheio
        assertTrue("carros: ${carsEarly.size} -> ${carsLate.size}", carsLate.size > carsEarly.size * 0.9f)
        assertTrue("buracos: ${holesEarly.size} -> ${holesLate.size}", holesLate.size > holesEarly.size * 1.3f)
    }
}
