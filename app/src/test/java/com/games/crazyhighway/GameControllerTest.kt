package com.games.crazyhighway

import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.Mission
import com.games.crazyhighway.core.MissionBoard
import com.games.crazyhighway.core.MissionType
import com.games.crazyhighway.core.RunStats
import com.games.crazyhighway.core.Records
import com.games.crazyhighway.data.DAILY_CHEST_CONES
import com.games.crazyhighway.data.InMemoryProgressStore
import com.games.crazyhighway.data.Progress
import com.games.crazyhighway.data.RunResult
import com.games.crazyhighway.data.swipeStepDpFor
import com.games.crazyhighway.ui.game.GameController
import com.games.crazyhighway.ui.game.GamePhase
import com.games.crazyhighway.ui.game.Sound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameControllerTest {

    /** Missões impossíveis de completar sem querer, para os testes de cones. */
    private val hardMissions = MissionBoard(
        active = listOf(
            Mission(MissionType.DISTANCE_RUN, 10),
            Mission(MissionType.CONES_RUN, 10),
            Mission(MissionType.OVERTAKES_RUN, 10),
        ),
    )

    private fun controller(
        store: InMemoryProgressStore = InMemoryProgressStore(Progress(missions = hardMissions)),
        onFinish: (RunStats, RunStats?) -> RunResult = { s, prev -> store.finishRun(s, prev) },
    ) = GameController(
        car = CarCatalog.default,
        onFinish = onFinish,
        onBonusCones = { store.addBonusCones(it) },
        missions = { store.progress.value.missions },
        onStart = { store.startRun() },
        seed = 3,
    )

    private fun crash(c: GameController) {
        var frames = 0
        while (c.state.phase != GamePhase.OVER && frames < 100_000) {
            c.frame(1f / 60f); frames++
        }
    }

    /** Dirige seguindo a faixa livre por [seconds]. */
    private fun drive(c: GameController, seconds: Float) {
        val t = c.sim.tuning
        var left = seconds
        while (left > 0f && c.state.phase == GamePhase.RUNNING) {
            val back = t.playerZ + t.playerLength / 2f
            val row = c.sim.rows.filter { it.far < back }.maxByOrNull { it.far }
            if (row != null && !c.sim.player.isChanging && row.corridorLane != c.sim.player.lane) {
                c.press(if (row.corridorLane > c.sim.player.lane) 1 else -1)
            }
            c.frame(1f / 60f)
            left -= 1f / 60f
        }
    }

    @Test
    fun semToqueBateEMostraGameOverUmaVez() {
        var calls = 0
        val store = InMemoryProgressStore()
        val c = controller(store) { s, prev -> calls++; store.finishRun(s, prev) }
        crash(c)
        assertEquals(GamePhase.OVER, c.state.phase)
        assertNotNull(c.state.result)
        repeat(60) { c.frame(1f / 60f) }
        assertEquals(1, calls)
    }

    @Test
    fun pausaEVoltaComContagem() {
        val c = controller()
        c.frame(0.016f)
        c.pause()
        assertEquals(GamePhase.PAUSED, c.state.phase)
        assertEquals(3, c.state.missions.size)
        val d = c.sim.distance
        repeat(30) { c.frame(0.016f) }
        assertEquals(d, c.sim.distance, 0f)
        c.resume()
        assertEquals(GamePhase.COUNTDOWN, c.state.phase)
        assertEquals(3, c.state.countdown)
        repeat(200) { c.frame(0.016f) }
        assertEquals(GamePhase.RUNNING, c.state.phase)
        assertTrue(c.sim.distance > d)
    }

    @Test
    fun dicaSoNosPrimeirosSegundos() {
        val c = controller()
        c.frame(0.016f)
        assertTrue(c.state.showHint)
        repeat(4 * 60) { c.frame(1f / 60f) }
        assertFalse(c.state.showHint)
    }

    @Test
    fun reiniciarTrocaOCarroEZera() {
        val c = controller()
        repeat(120) { c.frame(1f / 60f) }
        c.restart(CarCatalog.byId("taxi"))
        assertEquals("taxi", c.car.id)
        assertEquals(0, c.state.score)
        assertEquals(GamePhase.RUNNING, c.state.phase)
    }

    /** Dirige seguindo a faixa livre até andar mais [meters] (ou bater). */
    private fun driveFor(c: GameController, meters: Float) {
        val goal = c.sim.distance + meters
        while (c.sim.distance < goal && c.state.phase == GamePhase.RUNNING) drive(c, 1f)
    }

    @Test
    fun continuarDuasVezesASegundaSoDepoisDe1km() {
        val store = InMemoryProgressStore(Progress(missions = hardMissions))
        val c = controller(store)
        drive(c, 8f)
        crash(c)
        assertEquals(c.sim.stats.cones, store.progress.value.wallet.cones)
        assertTrue(c.state.canRevive)
        assertTrue(c.revive())
        assertEquals(GamePhase.COUNTDOWN, c.state.phase)
        assertFalse(c.state.canRevive)
        repeat(200) { c.frame(1f / 60f) }
        // bate logo depois: a segunda continuação ainda não vale
        drive(c, 2f)
        crash(c)
        assertFalse(c.state.canRevive)
        assertFalse(c.revive())
        assertEquals(c.sim.stats.cones, store.progress.value.wallet.cones)
    }

    @Test
    fun segundaContinuacaoDepoisDeAndar1km() {
        val store = InMemoryProgressStore(Progress(missions = hardMissions))
        val c = controller(store)
        var rewards = 0
        drive(c, 5f)
        crash(c)
        rewards += c.state.result!!.missionReward
        assertTrue(c.revive())
        repeat(200) { c.frame(1f / 60f) }
        driveFor(c, GameController.SECOND_REVIVE_METERS + 20f)
        crash(c)
        rewards += c.state.result!!.missionReward
        assertTrue("segunda continuação", c.state.canRevive)
        assertTrue(c.revive())
        repeat(200) { c.frame(1f / 60f) }
        driveFor(c, 2000f)
        crash(c)
        rewards += c.state.result!!.missionReward
        assertFalse("terceira não existe", c.state.canRevive)
        // cones contados uma vez só (mais as missões que fechou pelo caminho)
        assertEquals(c.sim.stats.cones + rewards, store.progress.value.wallet.cones)
    }

    @Test
    fun dobrarConesSoUmaVez() {
        val store = InMemoryProgressStore(Progress(missions = hardMissions))
        val c = controller(store)
        drive(c, 20f)
        crash(c)
        val cones = c.sim.stats.cones
        val bonus = maxOf(cones, GameController.MIN_BONUS_CONES)
        assertEquals(bonus, c.state.bonusCones)
        assertTrue(c.doubleCones())
        assertEquals(cones + bonus, store.progress.value.wallet.cones)
        assertEquals(cones + bonus, c.state.result!!.totalCones)
        assertTrue(c.state.doubled)
        assertFalse(c.doubleCones())
    }

    @Test
    fun conesExtrasMesmoSemPegarCone() {
        val store = InMemoryProgressStore(Progress(missions = hardMissions))
        val c = controller(store)
        crash(c)
        assertEquals(0, c.sim.stats.cones)
        assertEquals(GameController.MIN_BONUS_CONES, c.state.bonusCones)
        assertTrue(c.doubleCones())
        assertEquals(GameController.MIN_BONUS_CONES, store.progress.value.wallet.cones)
    }

    @Test
    fun mostraQuantoFaltouParaORecorde() {
        val store = InMemoryProgressStore(
            Progress(missions = hardMissions, records = Records(bestDistance = 5000)),
        )
        val c = controller(store)
        crash(c)
        assertEquals(5000 - c.sim.distance.toInt(), c.state.recordGap)
        // sem recorde anterior (ou batendo o recorde) não mostra
        val fresh = controller(InMemoryProgressStore(Progress(missions = hardMissions)))
        crash(fresh)
        assertEquals(0, fresh.state.recordGap)
    }

    @Test
    fun missaoConcluidaAvisaNaCorridaEPagaNoFim() {
        val easy = MissionBoard(
            active = listOf(
                Mission(MissionType.DISTANCE_RUN, 1), // 400 m
                Mission(MissionType.CONES_RUN, 10),
                Mission(MissionType.OVERTAKES_RUN, 10),
            ),
        )
        val store = InMemoryProgressStore(Progress(missions = easy))
        val c = controller(store)
        var toast = false
        var sounds = 0
        val t = c.sim.tuning
        var frames = 0
        while (c.sim.distance < 500f && frames < 60 * 60) {
            val back = t.playerZ + t.playerLength / 2f
            val row = c.sim.rows.filter { it.far < back }.maxByOrNull { it.far }
            if (row != null && !c.sim.player.isChanging && row.corridorLane != c.sim.player.lane) {
                c.press(if (row.corridorLane > c.sim.player.lane) 1 else -1)
            }
            c.frame(1f / 60f); frames++
            if (c.state.missionDone?.type == MissionType.DISTANCE_RUN) toast = true
            sounds = sounds or c.takeSounds()
        }
        assertTrue("aviso de missão", toast)
        assertTrue(sounds and Sound.MISSION != 0)
        crash(c)
        val r = c.state.result!!
        assertEquals(listOf(MissionType.DISTANCE_RUN), r.missionsCompleted.map { it.type })
        assertEquals(30, r.missionReward)
        assertEquals(c.sim.stats.cones + 30, store.progress.value.wallet.cones)
    }

    @Test
    fun progressoSomaConesMissoesERecordes() {
        val store = InMemoryProgressStore()
        val r = store.finishRun(RunStats(distance = 300f, score = 310, cones = 12))
        // cones da corrida + missão "colete 8 cones" (30)
        assertEquals(12 + r.missionReward, r.totalCones)
        assertTrue(r.missionsCompleted.any { it.type == MissionType.CONES_RUN })
        assertTrue(r.records.newBestScore)
        val before = store.progress.value.wallet.cones
        // continuação: só soma a diferença de cones
        val r2 = store.finishRun(
            RunStats(distance = 350f, score = 360, cones = 15),
            previous = RunStats(distance = 300f, score = 310, cones = 12),
        )
        assertEquals(before + 3 + r2.missionReward, r2.totalCones)
        assertEquals(r2.totalCones + 3, store.addBonusCones(3))
    }

    @Test
    fun bauDiarioUmaVezPorDia() {
        val store = InMemoryProgressStore()
        assertEquals(DAILY_CHEST_CONES, store.openDailyChest(today = 100))
        assertNull(store.openDailyChest(today = 100))
        assertFalse(store.progress.value.canOpenChest(100))
        assertEquals(DAILY_CHEST_CONES * 2, store.openDailyChest(today = 101))
    }

    @Test
    fun sensibilidadeDoDeslizeSalvaEMudaADistancia() {
        val store = InMemoryProgressStore()
        assertEquals(1, store.progress.value.settings.swipeSensitivity)
        assertEquals(64, swipeStepDpFor(1))
        assertTrue(swipeStepDpFor(0) > swipeStepDpFor(1))
        assertTrue(swipeStepDpFor(2) < swipeStepDpFor(1))
        store.setSwipeSensitivity(0)
        assertEquals(0, store.progress.value.settings.swipeSensitivity)
        store.setSwipeSensitivity(7)
        assertEquals(2, store.progress.value.settings.swipeSensitivity)
    }

    @Test
    fun trocaDeMissaoUmaVezPorDia() {
        val store = InMemoryProgressStore()
        val old = store.progress.value.missions.active[0]
        assertTrue(store.swapMission(0, today = 100))
        assertTrue(store.progress.value.missions.active[0].type != old.type)
        assertFalse(store.swapMission(1, today = 100))
        assertTrue(store.swapMission(1, today = 101))
    }
}
