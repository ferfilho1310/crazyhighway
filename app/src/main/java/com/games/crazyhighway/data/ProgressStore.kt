package com.games.crazyhighway.data

import android.content.Context
import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.Mission
import com.games.crazyhighway.core.MissionBoard
import com.games.crazyhighway.core.Records
import com.games.crazyhighway.core.RunStats
import com.games.crazyhighway.core.Wallet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val vibration: Boolean = true,
    val music: Boolean = true,
    val sounds: Boolean = true,
    /** Sensibilidade do deslize: 0 = baixa, 1 = média (padrão), 2 = alta. */
    val swipeSensitivity: Int = 1,
)

/** Quanto arrastar o dedo (dp) para trocar uma faixa, em cada sensibilidade. */
fun swipeStepDpFor(sensitivity: Int): Int = when (sensitivity) {
    0 -> 80
    2 -> 48
    else -> 64
}

data class Progress(
    val wallet: Wallet = Wallet(),
    val records: Records = Records(),
    val settings: Settings = Settings(),
    val missions: MissionBoard = MissionBoard(),
    /** Dia (desde 1970) da última troca de missão com o premiado. */
    val lastSwapDay: Long = -1L,
    /** Dia (desde 1970) em que o baú diário foi aberto pela última vez. */
    val lastChestDay: Long = -1L,
) {
    fun canSwapMission(today: Long): Boolean = lastSwapDay != today
    fun canOpenChest(today: Long): Boolean = lastChestDay != today
}

/** Cones do baú diário (premiado na home, uma vez por dia). */
const val DAILY_CHEST_CONES = 60

/** Resultado de uma corrida já somado ao progresso salvo. */
data class RunResult(
    val stats: RunStats,
    val records: Records.Update,
    val totalCones: Int,
    val missionsCompleted: List<Mission> = emptyList(),
    val missionReward: Int = 0,
)

/** Progresso do jogador (cones, carros, recordes, missões, preferências). */
interface ProgressStore {
    val progress: StateFlow<Progress>

    /** Começo de uma corrida (missões criadas no meio da anterior passam a contar). */
    fun startRun()

    /**
     * Soma a corrida ao progresso. [previous] são os números desta mesma corrida
     * já somados antes de o jogador continuar com o anúncio premiado.
     */
    fun finishRun(stats: RunStats, previous: RunStats? = null): RunResult

    /** Cones extras (anúncio premiado "dobrar cones"). Devolve o novo total. */
    fun addBonusCones(amount: Int): Int

    /** Troca a missão da posição [index] (premiado, uma vez por dia). */
    fun swapMission(index: Int, today: Long): Boolean

    /** Abre o baú diário (premiado). Devolve o novo total de cones, ou null se já abriu hoje. */
    fun openDailyChest(today: Long): Int?
    fun buy(carId: String): Wallet.BuyResult
    fun select(carId: String)
    fun setVibration(on: Boolean)
    fun setMusic(on: Boolean)
    fun setSounds(on: Boolean)
    fun setSwipeSensitivity(level: Int)
}

/** Dia atual contado desde 1970 (UTC), para a troca diária de missão. */
fun currentDay(): Long = System.currentTimeMillis() / 86_400_000L

/** Implementação em memória, para previews e testes. */
open class InMemoryProgressStore(initial: Progress = Progress()) : ProgressStore {
    protected val state = MutableStateFlow(initial)
    override val progress: StateFlow<Progress> = state.asStateFlow()

    protected open fun save(p: Progress) {
        state.value = p
    }

    override fun startRun() {
        val current = state.value
        val board = current.missions.startRun()
        if (board != current.missions) save(current.copy(missions = board))
    }

    override fun finishRun(stats: RunStats, previous: RunStats?): RunResult {
        val current = state.value
        val update = current.records.apply(stats)
        val missions = current.missions.finishRun(stats, update.records, previous)
        val earned = stats.cones - (previous?.cones ?: 0) + missions.reward
        val wallet = current.wallet.earn(earned)
        save(current.copy(wallet = wallet, records = update.records, missions = missions.board))
        return RunResult(stats.copy(), update, wallet.cones, missions.completed, missions.reward)
    }

    override fun addBonusCones(amount: Int): Int {
        val wallet = state.value.wallet.earn(amount)
        save(state.value.copy(wallet = wallet))
        return wallet.cones
    }

    override fun swapMission(index: Int, today: Long): Boolean {
        val current = state.value
        if (!current.canSwapMission(today)) return false
        save(current.copy(missions = current.missions.replace(index, current.records), lastSwapDay = today))
        return true
    }

    override fun openDailyChest(today: Long): Int? {
        val current = state.value
        if (!current.canOpenChest(today)) return null
        val wallet = current.wallet.earn(DAILY_CHEST_CONES)
        save(current.copy(wallet = wallet, lastChestDay = today))
        return wallet.cones
    }

    override fun buy(carId: String): Wallet.BuyResult {
        val result = state.value.wallet.buy(carId)
        if (result is Wallet.BuyResult.Bought) save(state.value.copy(wallet = result.wallet))
        return result
    }

    override fun select(carId: String) {
        save(state.value.copy(wallet = state.value.wallet.select(carId)))
    }

    override fun setVibration(on: Boolean) {
        save(state.value.copy(settings = state.value.settings.copy(vibration = on)))
    }

    override fun setMusic(on: Boolean) {
        save(state.value.copy(settings = state.value.settings.copy(music = on)))
    }

    override fun setSounds(on: Boolean) {
        save(state.value.copy(settings = state.value.settings.copy(sounds = on)))
    }

    override fun setSwipeSensitivity(level: Int) {
        save(state.value.copy(settings = state.value.settings.copy(swipeSensitivity = level.coerceIn(0, 2))))
    }
}

class SharedPrefsProgressStore(context: Context) : InMemoryProgressStore() {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    init {
        state.value = load()
    }

    private fun load(): Progress {
        val unlocked = prefs.getStringSet(KEY_UNLOCKED, null)?.toSet() ?: setOf(CarCatalog.default.id)
        val selected = prefs.getString(KEY_SELECTED, CarCatalog.default.id) ?: CarCatalog.default.id
        return Progress(
            wallet = Wallet(
                cones = prefs.getInt(KEY_CONES, 0),
                unlocked = unlocked + CarCatalog.default.id,
                selected = if (selected in unlocked) selected else CarCatalog.default.id,
            ),
            records = Records(
                bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
                bestDistance = prefs.getInt(KEY_BEST_DISTANCE, 0),
                bestCones = prefs.getInt(KEY_BEST_CONES, 0),
                farthestTerrainIndex = prefs.getInt(KEY_FARTHEST_TERRAIN, 0),
            ),
            settings = Settings(
                vibration = prefs.getBoolean(KEY_VIBRATION, true),
                music = prefs.getBoolean(KEY_MUSIC, true),
                sounds = prefs.getBoolean(KEY_SOUNDS, true),
                swipeSensitivity = prefs.getInt(KEY_SWIPE, 1),
            ),
            missions = MissionBoard.decode(prefs.getString(KEY_MISSIONS, null)),
            lastSwapDay = prefs.getLong(KEY_LAST_SWAP, -1L),
            lastChestDay = prefs.getLong(KEY_LAST_CHEST, -1L),
        )
    }

    override fun save(p: Progress) {
        super.save(p)
        prefs.edit()
            .putInt(KEY_CONES, p.wallet.cones)
            .putStringSet(KEY_UNLOCKED, p.wallet.unlocked)
            .putString(KEY_SELECTED, p.wallet.selected)
            .putInt(KEY_BEST_SCORE, p.records.bestScore)
            .putInt(KEY_BEST_DISTANCE, p.records.bestDistance)
            .putInt(KEY_BEST_CONES, p.records.bestCones)
            .putInt(KEY_FARTHEST_TERRAIN, p.records.farthestTerrainIndex)
            .putBoolean(KEY_VIBRATION, p.settings.vibration)
            .putBoolean(KEY_MUSIC, p.settings.music)
            .putBoolean(KEY_SOUNDS, p.settings.sounds)
            .putInt(KEY_SWIPE, p.settings.swipeSensitivity)
            .putString(KEY_MISSIONS, MissionBoard.encode(p.missions))
            .putLong(KEY_LAST_SWAP, p.lastSwapDay)
            .putLong(KEY_LAST_CHEST, p.lastChestDay)
            .apply()
    }

    private companion object {
        const val KEY_CONES = "cones"
        const val KEY_UNLOCKED = "unlocked"
        const val KEY_SELECTED = "selected"
        const val KEY_BEST_SCORE = "best_score"
        const val KEY_BEST_DISTANCE = "best_distance"
        const val KEY_BEST_CONES = "best_cones"
        const val KEY_FARTHEST_TERRAIN = "farthest_terrain"
        const val KEY_VIBRATION = "vibration"
        const val KEY_MUSIC = "music"
        const val KEY_SOUNDS = "sounds"
        const val KEY_SWIPE = "swipe_sensitivity"
        const val KEY_MISSIONS = "missions"
        const val KEY_LAST_SWAP = "last_swap_day"
        const val KEY_LAST_CHEST = "last_chest_day"
    }
}
