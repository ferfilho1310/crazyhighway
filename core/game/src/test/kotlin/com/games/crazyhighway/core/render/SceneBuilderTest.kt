package com.games.crazyhighway.core.render

import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.GameTuning
import com.games.crazyhighway.core.PerfectBot
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.core.runBot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneBuilderTest {
    private val tuning = GameTuning()

    @Test
    fun montaQuadroEmTodosOsTerrenos() {
        val builder = SceneBuilder(tuning)
        for ((i, t) in Terrain.entries.withIndex()) {
            val sim = runBot(seed = 4, maxDistance = i * 500f + 250f) { PerfectBot().act(it) }
            assertEquals(t, sim.terrain)
            val list = builder.build(sim, CarCatalog.default, 1080f, 1920f)
            assertTrue("poucos polígonos em $t: ${list.size}", list.size > 150)
            assertEquals(TerrainPalette.of(t).sky, list.backgroundColor)
            for (k in 0 until list.size) assertTrue(list.counts[k] in 3..DrawList.MAX_POINTS)
        }
    }

    @Test
    fun todosOsCarrosAparecemNaVitrine() {
        val builder = SceneBuilder(tuning)
        for (car in CarCatalog.cars) {
            val list = builder.buildShowroom(car, 1080f, 1080f, 0.7f, 1f)
            assertTrue("${car.id}: ${list.size}", list.size > 20)
        }
    }

    @Test
    fun projetorColocaOJogadorNaParteDeBaixo() {
        val p = Projector()
        p.camY = SceneBuilder.CAM_Y; p.camZ = SceneBuilder.CAM_Z; p.lookZ = SceneBuilder.LOOK_Z; p.fovDegrees = SceneBuilder.FOV
        p.setup(1080f, 1920f)
        assertTrue(p.project(0f, 0f, tuning.playerZ))
        assertTrue(p.outY / 1920f in 0.65f..0.9f)
        assertEquals(540f, p.outX, 0.5f)
        assertTrue(p.project(0f, 0f, tuning.visibleZ))
        assertTrue(p.outY / 1920f < 0.25f)
    }

    @Test
    fun coresMisturamEEscurecem() {
        assertEquals(0xFF7F7F7F.toInt(), Colors.mix(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.5f))
        assertEquals(0xFF000000.toInt(), Colors.shade(0xFFFFFFFF.toInt(), 0f))
        assertEquals(0x40FFFFFF, Colors.withAlpha(0xFFFFFFFF.toInt(), 0x40))
    }
}
