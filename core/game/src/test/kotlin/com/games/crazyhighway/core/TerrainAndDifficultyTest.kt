package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrainAndDifficultyTest {
    private val tuning = GameTuning()
    private val schedule = TerrainSchedule(tuning)
    private val curve = DifficultyCurve(tuning)

    @Test
    fun terrenoTrocaACada500mEmCiclo() {
        assertEquals(Terrain.BEACH, schedule.terrainAt(0f))
        assertEquals(Terrain.BEACH, schedule.terrainAt(499f))
        assertEquals(Terrain.CITY, schedule.terrainAt(500f))
        assertEquals(Terrain.DESERT, schedule.terrainAt(1000f))
        assertEquals(Terrain.SNOW, schedule.terrainAt(1500f))
        assertEquals(Terrain.NIGHT, schedule.terrainAt(2000f))
        assertEquals(Terrain.BEACH, schedule.terrainAt(2500f))
    }

    @Test
    fun transicaoSoNoFimDoTerreno() {
        assertEquals(0f, schedule.blendAt(100f), 1e-4f)
        assertEquals(0f, schedule.blendAt(440f), 1e-4f)
        assertEquals(0.5f, schedule.blendAt(470f), 1e-3f)
        assertTrue(schedule.blendAt(499.9f) > 0.99f)
    }

    @Test
    fun velocidadeSobeContinuamenteAteOLimite() {
        assertEquals(24f, curve.targetSpeedAt(0f), 1e-3f)
        assertEquals(28f, curve.targetSpeedAt(500f), 1e-3f)
        assertEquals(32f, curve.targetSpeedAt(1000f), 1e-3f)
        assertTrue(curve.targetSpeedAt(1001f) > curve.targetSpeedAt(1000f))
        assertEquals(tuning.maxSpeed, curve.targetSpeedAt(50000f), 1e-3f)
    }

    @Test
    fun transitoFicaMaisCheioComADistancia() {
        assertTrue(curve.gapSecondsAt(3000f) < curve.gapSecondsAt(500f))
        assertTrue(curve.pairChanceAt(3000f) > curve.pairChanceAt(500f))
        assertTrue(curve.holeChanceAt(3000f) > curve.holeChanceAt(500f))
        assertTrue(curve.gapHoleChanceAt(3000f) > curve.gapHoleChanceAt(500f))
        assertEquals(0f, curve.gapHoleChanceAt(100f), 0f)
        assertEquals(0f, curve.truckChanceAt(1400f), 0f)
        assertTrue(curve.truckChanceAt(1600f) > 0f)
    }

    @Test
    fun intervaloNuncaFicaAbaixoDoJusto() {
        for (d in 0..60000 step 250) {
            val gap = curve.gapSecondsAt(d.toFloat())
            assertTrue("piso abaixo do mínimo", gap >= tuning.minGapSeconds - 1e-4f)
        }
        for (t in Terrain.entries) {
            assertTrue("tempo justo de $t muito alto", curve.fairGapSeconds(t) <= tuning.minGapSeconds + 0.05f)
        }
    }

    @Test
    fun carretasPesamMaisNoDesertoEMenosNaCidade() {
        val desert = (3..40).first { Terrain.forIndex(it) == Terrain.DESERT } * 500f + 10f
        val city = (3..40).first { Terrain.forIndex(it) == Terrain.CITY } * 500f + 10f
        val beach = (3..40).first { Terrain.forIndex(it) == Terrain.BEACH } * 500f + 10f
        assertTrue(curve.truckChanceAt(desert) > curve.truckChanceAt(beach) * 0.9f)
        assertTrue(curve.truckChanceAt(city) < curve.truckChanceAt(desert))
    }

    @Test
    fun pesosDosTerrenos() {
        assertEquals(1.2f, Terrain.SNOW.laneChangeFactor, 1e-6f)
        assertEquals(0.85f, Terrain.NIGHT.visibilityFactor, 1e-6f)
    }
}
