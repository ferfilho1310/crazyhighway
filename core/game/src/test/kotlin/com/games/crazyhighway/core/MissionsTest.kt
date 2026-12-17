package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionsTest {

    @Test
    fun comecaComTresMissoesDeNivelUm() {
        val b = MissionBoard()
        assertEquals(3, b.active.size)
        assertTrue(b.active.all { it.level == 1 })
        assertEquals(3, b.active.map { it.type }.toSet().size)
    }

    @Test
    fun recompensaVaiDe30A250() {
        assertEquals(30, MissionCatalog.reward(1))
        assertEquals(250, MissionCatalog.reward(10))
        for (l in 1 until 10) assertTrue(MissionCatalog.reward(l + 1) > MissionCatalog.reward(l))
    }

    @Test
    fun alvosCrescemComONivel() {
        for (t in MissionType.entries) for (l in 1 until 10) {
            assertTrue("$t", MissionCatalog.target(t, l + 1) >= MissionCatalog.target(t, l))
        }
    }

    @Test
    fun concluiTrocaESobeONivel() {
        val b = MissionBoard()
        val stats = RunStats(distance = 450f, cones = 3, overtakes = 5)
        val r = b.finishRun(stats, Records())
        assertEquals(listOf(MissionType.DISTANCE_RUN), r.completed.map { it.type })
        assertEquals(30, r.reward)
        assertEquals(3, r.board.active.size)
        assertEquals(3, r.board.active.map { it.type }.toSet().size)
        assertEquals(2, r.board.levelOf(MissionType.DISTANCE_RUN))
        assertFalse(r.board.active.any { it.fresh })
    }

    @Test
    fun acumuladaGuardaProgressoEntreCorridas() {
        var b = MissionBoard(active = listOf(
            Mission(MissionType.DISTANCE_TOTAL, 1),
            Mission(MissionType.CONES_RUN, 1),
            Mission(MissionType.OVERTAKES_RUN, 1),
        ))
        b = b.finishRun(RunStats(distance = 1200f), Records()).board
        assertEquals(1200, b.active.first { it.type == MissionType.DISTANCE_TOTAL }.stored)
        val r = b.finishRun(RunStats(distance = 900f), Records())
        assertTrue(r.completed.any { it.type == MissionType.DISTANCE_TOTAL })
    }

    @Test
    fun continuarNaoContaEmDobro() {
        val b = MissionBoard(active = listOf(
            Mission(MissionType.DISTANCE_TOTAL, 1),
            Mission(MissionType.CONES_RUN, 1),
            Mission(MissionType.OVERTAKES_RUN, 1),
        ))
        val first = RunStats(distance = 1500f, cones = 2)
        val b1 = b.finishRun(first, Records()).board
        val second = RunStats(distance = 1600f, cones = 3)
        val b2 = b1.finishRun(second, Records(), previous = first).board
        assertEquals(1600, b2.active.first { it.type == MissionType.DISTANCE_TOTAL }.stored)
    }

    @Test
    fun missaoNovaNoMeioDaCorridaSoContaNaProxima() {
        val b = MissionBoard()
        val first = RunStats(distance = 450f, cones = 30, overtakes = 50)
        val b1 = b.finishRun(first, Records(), previous = RunStats()).board
        val fresh = b1.active.filter { it.fresh }
        assertEquals(3, fresh.size)
        assertTrue(b1.completedDuring(RunStats(distance = 99999f, cones = 999, overtakes = 999, nearMisses = 99, farthestTerrainIndex = 30, longestNoChange = 9999f)).isEmpty())
        assertTrue(b1.startRun().active.none { it.fresh })
    }

    @Test
    fun naoRepeteTipoNemOfereceCarretaAntesDaHora() {
        var b = MissionBoard()
        repeat(200) { i ->
            val stats = RunStats(distance = 10000f, cones = 200, overtakes = 500, nearMisses = 50, longestNoChange = 1000f, farthestTerrainIndex = 20)
            b = b.finishRun(stats, Records(farthestTerrainIndex = 2)).board
            assertEquals(3, b.active.map { it.type }.toSet().size)
            assertFalse("rodada $i", b.active.any { it.type == MissionType.TRUCKS_TOTAL })
        }
        assertTrue(b.active.all { it.level <= MissionCatalog.MAX_LEVEL })
    }

    @Test
    fun trocarMantemPosicaoETipoNovo() {
        val b = MissionBoard()
        val old = b.active[1]
        val r = b.replace(1, Records())
        assertEquals(3, r.active.size)
        assertTrue(r.active[1].type != old.type)
        assertEquals(b.active[0], r.active[0])
        assertEquals(b.active[2], r.active[2])
        assertEquals(3, r.active.map { it.type }.toSet().size)
    }

    @Test
    fun desertosAtravessados() {
        assertEquals(0, MissionCatalog.desertsCrossed(2))
        assertEquals(1, MissionCatalog.desertsCrossed(3))
        assertEquals(1, MissionCatalog.desertsCrossed(7))
        assertEquals(2, MissionCatalog.desertsCrossed(8))
    }

    @Test
    fun salvaECarrega() {
        var b = MissionBoard()
        b = b.finishRun(RunStats(distance = 2000f), Records()).board
        val text = MissionBoard.encode(b)
        assertEquals(b, MissionBoard.decode(text))
        assertEquals(MissionBoard(), MissionBoard.decode(null))
        assertEquals(MissionBoard(), MissionBoard.decode("lixo|||"))
    }

    @Test
    fun casualCompletaMissaoNivelUmEmPoucasCorridas() {
        // Pelo menos uma das 3 missões iniciais sai na primeira ou segunda corrida para a maioria.
        var ok = 0
        for (i in 0 until 100) {
            val bot = CasualBot(500L + i, mistakeRate = 0.08f, lapseRate = 0.15f)
            val s = runBot(i.toLong(), 30000f) { bot.act(it) }.stats
            if (MissionBoard().finishRun(s, Records()).completed.isNotEmpty()) ok++
        }
        assertTrue("só $ok%", ok >= 60)
    }
}
