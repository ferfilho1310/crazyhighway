package com.games.crazyhighway.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyAndRecordsTest {

    @Test
    fun catalogoTemOitoCarrosComOPrimeiroGratis() {
        assertEquals(8, CarCatalog.cars.size)
        assertEquals(0, CarCatalog.default.price)
        assertEquals(listOf(0, 150, 300, 500, 800, 1200, 1800, 2500), CarCatalog.cars.map { it.price })
        assertEquals(CarCatalog.cars.size, CarCatalog.cars.map { it.id }.toSet().size)
    }

    @Test
    fun compraComSaldoSuficiente() {
        val w = Wallet(cones = 200)
        val r = w.buy("hatch_azul")
        assertTrue(r is Wallet.BuyResult.Bought)
        val nw = (r as Wallet.BuyResult.Bought).wallet
        assertEquals(50, nw.cones)
        assertTrue(nw.owns("hatch_azul"))
        assertEquals("hatch_azul", nw.selected)
    }

    @Test
    fun compraSemSaldoDizQuantoFalta() {
        val r = Wallet(cones = 100).buy("picape")
        assertEquals(Wallet.BuyResult.NotEnough(200), r)
    }

    @Test
    fun naoCompraDuasVezesNemCarroInexistente() {
        assertEquals(Wallet.BuyResult.AlreadyOwned, Wallet(cones = 999).buy("popular"))
        assertEquals(Wallet.BuyResult.UnknownCar, Wallet(cones = 999).buy("foguete"))
    }

    @Test
    fun soSelecionaCarroLiberado() {
        val w = Wallet()
        assertEquals("popular", w.select("supercarro").selected)
        assertEquals(10, w.earn(10).cones)
        assertEquals(0, w.earn(-5).cones)
    }

    @Test
    fun byIdCaiNoPadrao() {
        assertEquals(CarCatalog.default, CarCatalog.byId(null))
        assertEquals(CarCatalog.default, CarCatalog.byId("xyz"))
        assertEquals("taxi", CarCatalog.byId("taxi").id)
    }

    @Test
    fun recordesAtualizamSoQuandoBatidos() {
        val r = Records(bestScore = 100, bestDistance = 90, bestCones = 5, farthestTerrainIndex = 1)
        val u = r.apply(RunStats(distance = 95.7f, score = 80, cones = 9, farthestTerrainIndex = 1))
        assertFalse(u.newBestScore)
        assertTrue(u.newBestDistance)
        assertTrue(u.newBestCones)
        assertFalse(u.newFarthestTerrain)
        assertTrue(u.anyNew)
        assertEquals(Records(100, 95, 9, 1), u.records)
        assertFalse(u.records.apply(RunStats()).anyNew)
    }
}
