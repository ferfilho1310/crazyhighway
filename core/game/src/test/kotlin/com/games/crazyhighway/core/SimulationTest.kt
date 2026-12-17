package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SimulationTest {
    private val tuning = GameTuning()

    @Test
    fun deterministicaComMesmaSementeEEntradas() {
        fun run(): Simulation = runBot(seed = 7, maxDistance = 3000f) { PerfectBot().act(it) }
        val a = run()
        val b = run()
        assertEquals(a.distance, b.distance, 0f)
        assertEquals(a.stats, b.stats)
        assertEquals(a.vehicles.size, b.vehicles.size)
    }

    @Test
    fun respiroInicialSemVeiculoNaFaixaDoJogador() {
        repeat(50) { seed ->
            val sim = Simulation(tuning, seed.toLong())
            val rel = tuning.baseSpeed * (1f - tuning.trafficSpeedFraction)
            val front = tuning.playerZ - tuning.playerLength / 2f
            for (v in sim.vehicles) {
                if (v.lane != sim.player.lane) continue
                val seconds = (front - v.nearEdge) / rel
                assertTrue("veículo chega em $seconds s", seconds >= tuning.initialSafeSeconds - 1e-3f)
            }
        }
    }

    @Test
    fun bateQuandoFicaParadoNaFaixaDoVeiculo() {
        // Sem fazer nada, em algum momento um veículo vem na faixa do meio.
        val sim = runBot(seed = 3, maxDistance = 5000f) { }
        assertEquals(RunState.CRASHED, sim.state)
        assertTrue(sim.events.crashed)
        assertTrue(sim.elapsed >= tuning.initialSafeSeconds)
    }

    @Test
    fun colisaoTemToleranciaDeRaspao() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear()
        // Carro na faixa vizinha, alinhado com o jogador: não bate.
        val side = Vehicle(999, VehicleType.CAR, 0, tuning.laneX(0), tuning.playerZ, 0, 0)
        sim.vehicles += side
        sim.step(tuning.fixedStep)
        assertEquals(RunState.RUNNING, sim.state)
        // Mesmo carro a 1,5 m de distância lateral (mais que a soma das caixas reduzidas): não bate.
        side.x = sim.player.x - 1.5f
        sim.step(tuning.fixedStep)
        assertEquals(RunState.RUNNING, sim.state)
        // Sobreposto de verdade: bate.
        side.x = sim.player.x - 1.2f
        sim.step(tuning.fixedStep)
        assertEquals(RunState.CRASHED, sim.state)
    }

    @Test
    fun ultrapassagemPorPoucoDaBonus() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear(); sim.cones.clear()
        val v = Vehicle(999, VehicleType.CAR, 0, sim.player.x - 1.9f, tuning.playerZ - 4f, 0, 0)
        sim.vehicles += v
        var steps = 0
        while (!v.let { it.farEdge > tuning.playerZ + tuning.playerLength / 2f } && steps < 10000) {
            v.x = sim.player.x - 1.9f
            sim.step(tuning.fixedStep); steps++
        }
        sim.step(tuning.fixedStep)
        assertEquals(RunState.RUNNING, sim.state)
        assertEquals(1, sim.stats.nearMisses)
        assertEquals(1, sim.stats.overtakes)
        assertTrue(sim.stats.score >= tuning.nearMissBonus)
    }

    @Test
    fun ultrapassagemNormalNaoEhPorPouco() {
        val sim = Simulation(tuning, 1)
        sim.vehicles.clear(); sim.rows.clear()
        val v = Vehicle(999, VehicleType.CAR, 0, tuning.laneX(0), tuning.playerZ - 4f, 0, 0)
        sim.vehicles += v
        repeat(2000) { sim.step(tuning.fixedStep) }
        assertEquals(0, sim.stats.nearMisses)
        assertTrue(sim.stats.overtakes >= 1)
    }

    @Test
    fun pontosSaoMetrosMaisBonus() {
        val sim = runBot(seed = 11, maxDistance = 800f) { PerfectBot().act(it) }
        val expected = sim.distance.toInt() + sim.stats.nearMisses * tuning.nearMissBonus
        assertTrue(abs(sim.stats.score - expected) <= 1)
    }

    @Test
    fun pausaParaOTempoERetoma() {
        val sim = Simulation(tuning, 1)
        sim.advance(0.05f)
        val d = sim.distance
        sim.pause()
        sim.advance(0.05f)
        assertEquals(d, sim.distance, 0f)
        sim.resume()
        sim.advance(0.05f)
        assertTrue(sim.distance > d)
    }

    @Test
    fun avisaTerrenoNovoEGuardaOMaisDistante() {
        val sim = runBot(seed = 5, maxDistance = 1010f) { PerfectBot().act(it) }
        assertEquals(2, sim.stats.farthestTerrainIndex)
        assertEquals(Terrain.DESERT, sim.terrain)
    }

    @Test
    fun conesSaoColetados() {
        val sim = runBot(seed = 9, maxDistance = 2000f) { PerfectBot().act(it) }
        assertTrue("esperava cones, veio ${sim.stats.cones}", sim.stats.cones > 0)
    }

    @Test
    fun reviveLimpaAAreaEDaInvencibilidade() {
        val sim = runBot(seed = 3, maxDistance = 5000f) { }
        assertEquals(RunState.CRASHED, sim.state)
        assertTrue(sim.revive())
        assertEquals(RunState.RUNNING, sim.state)
        assertTrue(sim.invincibleTime > 0f)
        assertFalse(sim.vehicles.any { it.nearEdge > tuning.playerZ - 30f })
        repeat(240) { sim.step(tuning.fixedStep) }
        assertEquals(RunState.RUNNING, sim.state)
        assertFalse(sim.revive())
    }

    @Test
    fun neveDeixaATrocaMaisLenta() {
        val sim = runBot(seed = 2, maxDistance = 1520f) { PerfectBot().act(it) }
        assertEquals(Terrain.SNOW, sim.terrain)
        // espera terminar qualquer troca em andamento e não haver fileira encostando
        val start = sim.elapsed
        while (sim.player.isChanging) sim.step(tuning.fixedStep)
        sim.vehicles.clear(); sim.rows.clear()
        val dir = if (sim.player.lane == 0) 1 else -1
        sim.press(dir)
        val t0 = sim.elapsed
        while (sim.player.isChanging && sim.state == RunState.RUNNING) sim.step(tuning.fixedStep)
        val took = sim.elapsed - t0
        assertTrue("levou $took", took > tuning.laneChangeSeconds * 1.15f)
        assertTrue(start >= 0f)
    }
}
