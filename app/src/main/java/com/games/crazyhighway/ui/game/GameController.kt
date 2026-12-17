package com.games.crazyhighway.ui.game

import com.games.crazyhighway.core.CarModel
import com.games.crazyhighway.core.CrashReason
import com.games.crazyhighway.core.GameTuning
import com.games.crazyhighway.core.Mission
import com.games.crazyhighway.core.MissionBoard
import com.games.crazyhighway.core.RunState
import com.games.crazyhighway.core.RunStats
import com.games.crazyhighway.core.Simulation
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.core.render.DrawList
import com.games.crazyhighway.core.render.SceneBuilder
import com.games.crazyhighway.data.RunResult

enum class GamePhase { RUNNING, COUNTDOWN, PAUSED, OVER }

enum class Haptic { LIGHT, HEAVY }

/** Sons do jogo, em bits (vários podem tocar no mesmo quadro). */
object Sound {
    const val LANE = 1
    const val CONE = 2
    const val NEAR_MISS = 4
    const val CRASH = 8
    const val HORN = 16
    const val MISSION = 32
    const val GAME_OVER = 64
    const val RECORD = 128
}

/** O que o HUD e as telas por cima do jogo precisam mostrar. */
data class GameUiState(
    val phase: GamePhase = GamePhase.RUNNING,
    val score: Int = 0,
    val cones: Int = 0,
    /** 3, 2, 1 na contagem ao voltar da pausa; 0 fora dela. */
    val countdown: Int = 0,
    /** Terreno recém-alcançado (aviso "Bem-vindo à ..."), ou null. */
    val terrainBanner: Terrain? = null,
    /** Mostrando "Por pouco!". */
    val nearMiss: Boolean = false,
    /** A corrida acabou porque o carro caiu num buraco. */
    val fell: Boolean = false,
    /** Dica de controle nos primeiros segundos. */
    val showHint: Boolean = false,
    val result: RunResult? = null,
    /** Ainda pode continuar com o anúncio premiado (até duas vezes por corrida). */
    val canRevive: Boolean = false,
    /** Metros que faltaram para o recorde de distância (0 = bateu o recorde ou não há recorde). */
    val recordGap: Int = 0,
    /** Cones extras do premiado neste game over (dobra o que ganhou, com um mínimo). */
    val bonusCones: Int = 0,
    /** Já pegou os cones extras neste game over. */
    val doubled: Boolean = false,
    /** Missão recém-concluída (aviso no HUD), ou null. */
    val missionDone: Mission? = null,
    /** Missões desta corrida e o progresso atual de cada uma (para a pausa). */
    val missions: List<Mission> = emptyList(),
    val missionProgress: List<Int> = emptyList(),
)

/**
 * Liga a [Simulation] ao que aparece na tela. Kotlin puro (sem Android), para
 * poder ser testado e usado nos previews.
 */
class GameController(
    car: CarModel,
    /** Soma a corrida ao progresso; o segundo valor são os números já somados antes de continuar. */
    private val onFinish: (RunStats, RunStats?) -> RunResult,
    /** Cones extras do premiado; devolve o novo total. */
    private val onBonusCones: (Int) -> Int = { 0 },
    /** Missões ativas (lidas no começo de cada corrida). */
    private val missions: () -> MissionBoard = { MissionBoard() },
    /** Avisa o progresso que uma corrida nova começou. */
    private val onStart: () -> Unit = {},
    private val tuning: GameTuning = GameTuning(),
    seed: Long = System.nanoTime(),
) {
    var car: CarModel = car
        private set
    var sim = Simulation(tuning, seed)
        private set
    val scene = SceneBuilder(tuning)

    private var phase = GamePhase.RUNNING
    private var countdownLeft = 0f
    private var bannerTerrain: Terrain? = null
    private var bannerLeft = 0f
    private var nearMissLeft = 0f
    private var result: RunResult? = null
    private var hapticQueue: Haptic? = null
    private var counted: RunStats? = null
    private var doubled = false
    private var bonusCones = 0
    private var lastReviveDistance = 0f
    private var board: MissionBoard = missions()
    private val announced = HashSet<Mission>()
    private var missionCheck = 0f
    private var missionToast: Mission? = null
    private var missionToastLeft = 0f
    private var soundQueue = 0

    var state = GameUiState()
        private set

    /** Avança um quadro. [dt] em segundos. */
    fun frame(dt: Float) {
        val step = dt.coerceIn(0f, 0.1f)
        when (phase) {
            GamePhase.RUNNING -> sim.advance(step)
            GamePhase.COUNTDOWN -> {
                countdownLeft -= step
                if (countdownLeft <= 0f) {
                    countdownLeft = 0f
                    phase = GamePhase.RUNNING
                    sim.resume()
                }
            }
            GamePhase.PAUSED -> Unit
            GamePhase.OVER -> sim.advance(step) // só anima o fim
        }

        val ev = sim.events
        if (ev.laneChanges > 0) soundQueue = soundQueue or Sound.LANE
        if (ev.conesCollected > 0) soundQueue = soundQueue or Sound.CONE
        if (ev.nearMisses > 0) soundQueue = soundQueue or Sound.NEAR_MISS
        if (ev.crashed) soundQueue = soundQueue or Sound.CRASH
        if (ev.newTerrain != null) {
            bannerTerrain = ev.newTerrain
            bannerLeft = 2.5f
        }
        if (ev.nearMisses > 0) nearMissLeft = 1.0f
        if (ev.conesCollected > 0 && hapticQueue == null) hapticQueue = Haptic.LIGHT
        if (ev.crashed) hapticQueue = Haptic.HEAVY
        ev.clear()

        if (phase != GamePhase.PAUSED) {
            bannerLeft = (bannerLeft - step).coerceAtLeast(0f)
            nearMissLeft = (nearMissLeft - step).coerceAtLeast(0f)
            missionToastLeft = (missionToastLeft - step).coerceAtLeast(0f)
        }

        // Missão concluída durante a corrida: aviso discreto, sem pausar.
        if (phase == GamePhase.RUNNING) {
            missionCheck += step
            if (missionCheck >= 0.25f) {
                missionCheck = 0f
                for (m in board.completedDuring(sim.stats, counted)) {
                    if (announced.add(m)) {
                        missionToast = m
                        missionToastLeft = 2.5f
                        soundQueue = soundQueue or Sound.MISSION
                    }
                }
            }
        }

        if (sim.state == RunState.CRASHED && phase == GamePhase.RUNNING && sim.crashTime >= GAME_OVER_DELAY) {
            phase = GamePhase.OVER
            val before = counted
            val r = onFinish(sim.stats.copy(), before)
            result = r
            counted = sim.stats.copy()
            val earned = r.stats.cones - (before?.cones ?: 0) + r.missionReward
            bonusCones = maxOf(earned, MIN_BONUS_CONES)
            soundQueue = soundQueue or Sound.GAME_OVER
            if (result?.records?.anyNew == true) soundQueue = soundQueue or Sound.RECORD
        }
        refreshState()
    }

    fun press(direction: Int) {
        if (phase == GamePhase.RUNNING) sim.press(direction)
    }

    fun pause() {
        if (phase == GamePhase.RUNNING && sim.state == RunState.RUNNING) {
            phase = GamePhase.PAUSED
            sim.pause()
            refreshState()
        } else if (phase == GamePhase.COUNTDOWN) {
            phase = GamePhase.PAUSED
            refreshState()
        }
    }

    /** Volta da pausa com contagem de 3 s. */
    fun resume() {
        if (phase != GamePhase.PAUSED) return
        phase = GamePhase.COUNTDOWN
        countdownLeft = 3f
        refreshState()
    }

    /**
     * Pode continuar com o premiado, só no game over: a primeira vez sempre; a segunda
     * só depois de andar [SECOND_REVIVE_METERS] desde a primeira continuação.
     */
    val canRevive: Boolean
        get() = phase == GamePhase.OVER && when (sim.revivesUsed) {
            0 -> true
            in 1 until MAX_REVIVES -> sim.distance - lastReviveDistance >= SECOND_REVIVE_METERS
            else -> false
        }

    /** Continua a corrida depois do premiado, com contagem de 3 s e invencibilidade. */
    fun revive(): Boolean {
        if (!canRevive || !sim.revive()) return false
        lastReviveDistance = sim.distance
        sim.pause()
        phase = GamePhase.COUNTDOWN
        countdownLeft = 3f
        result = null
        board = missions()
        doubled = false
        bonusCones = 0
        refreshState()
        return true
    }

    /** Cones extras (premiado), uma vez por game over, em toda corrida. */
    fun doubleCones(): Boolean {
        val r = result ?: return false
        if (phase != GamePhase.OVER || doubled || bonusCones <= 0) return false
        doubled = true
        result = r.copy(totalCones = onBonusCones(bonusCones))
        refreshState()
        return true
    }

    fun restart(car: CarModel = this.car, seed: Long = System.nanoTime()) {
        this.car = car
        sim = Simulation(tuning, seed)
        phase = GamePhase.RUNNING
        countdownLeft = 0f
        bannerTerrain = null
        bannerLeft = 0f
        nearMissLeft = 0f
        result = null
        hapticQueue = null
        counted = null
        doubled = false
        bonusCones = 0
        lastReviveDistance = 0f
        onStart()
        board = missions()
        announced.clear()
        missionToast = null
        missionToastLeft = 0f
        soundQueue = 0
        refreshState()
    }


    /** Devolve (e limpa) os sons pendentes (bits de [Sound]). */
    fun takeSounds(): Int {
        val s = soundQueue
        soundQueue = 0
        return s
    }

    /** Devolve (e limpa) o retorno tátil pendente. */
    fun takeHaptic(): Haptic? {
        val h = hapticQueue
        hapticQueue = null
        return h
    }

    fun render(width: Float, height: Float): DrawList = scene.build(sim, car, width, height)

    private fun refreshState() {
        state = GameUiState(
            phase = phase,
            score = sim.stats.score,
            cones = sim.stats.cones,
            countdown = if (phase == GamePhase.COUNTDOWN) kotlin.math.ceil(countdownLeft).toInt() else 0,
            terrainBanner = if (bannerLeft > 0f) bannerTerrain else null,
            nearMiss = nearMissLeft > 0f,
            showHint = phase == GamePhase.RUNNING && sim.elapsed < HINT_SECONDS,
            fell = sim.crashReason == CrashReason.HOLE,
            result = result,
            canRevive = canRevive,
            recordGap = result?.let { r ->
                val best = r.records.records.bestDistance
                if (r.records.newBestDistance || best <= 0) 0 else (best - r.stats.distance.toInt()).coerceAtLeast(0)
            } ?: 0,
            bonusCones = if (phase == GamePhase.OVER) bonusCones else 0,
            doubled = doubled,
            missionDone = if (missionToastLeft > 0f) missionToast else null,
            missions = if (phase == GamePhase.PAUSED) board.active else emptyList(),
            missionProgress = if (phase == GamePhase.PAUSED) {
                board.active.map { it.progress(sim.stats, counted).coerceAtMost(it.target) }
            } else {
                emptyList()
            },
        )
    }

    companion object {
        /** O game over aparece um pouco depois da batida (spec: até 0,8 s). */
        const val GAME_OVER_DELAY = 0.6f
        const val HINT_SECONDS = 3f
        /** Continuações por corrida (premiado). */
        const val MAX_REVIVES = 2
        /** A segunda continuação só aparece depois de andar isto desde a primeira. */
        const val SECOND_REVIVE_METERS = 1000f
        /** Mesmo sem cones na corrida, o premiado do game over dá pelo menos isto. */
        const val MIN_BONUS_CONES = 25
    }
}
