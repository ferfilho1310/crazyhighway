package com.games.crazyhighway.core

import kotlin.random.Random

/** Tipos de missão (spec 004). [accumulated] = progresso somado entre corridas. */
enum class MissionType(val accumulated: Boolean = false) {
    DISTANCE_RUN,
    DISTANCE_TOTAL(accumulated = true),
    CONES_RUN,
    OVERTAKES_RUN,
    NEAR_MISS_RUN,
    TRUCKS_TOTAL(accumulated = true),
    REACH_TERRAIN,
    NO_CHANGE_RUN,
    CROSS_DESERT,
}

/**
 * Uma missão ativa. [stored] guarda o progresso das acumuladas. [fresh] marca a
 * missão criada no meio de uma corrida (depois de continuar com o premiado): ela
 * só passa a contar na próxima corrida.
 */
data class Mission(
    val type: MissionType,
    val level: Int,
    val stored: Int = 0,
    val fresh: Boolean = false,
) {
    val target: Int get() = MissionCatalog.target(type, level)
    val reward: Int get() = MissionCatalog.reward(level)

    /** Progresso com a corrida em andamento (ou terminada) [stats]. */
    fun progress(stats: RunStats?, previous: RunStats? = null): Int {
        if (fresh || stats == null) return stored
        val run = MissionCatalog.value(type, stats)
        return if (type.accumulated) {
            stored + run - (previous?.let { MissionCatalog.value(type, it) } ?: 0)
        } else {
            run
        }
    }

    fun isDone(stats: RunStats?, previous: RunStats? = null): Boolean = progress(stats, previous) >= target
}

object MissionCatalog {
    const val MAX_LEVEL = 10

    /** Carretas começam em 1.500 m (terreno 3). */
    private const val TRUCK_TERRAIN_INDEX = 3

    private val targets: Map<MissionType, IntArray> = mapOf(
        MissionType.DISTANCE_RUN to intArrayOf(400, 600, 800, 1000, 1250, 1500, 2000, 2500, 3000, 4000),
        MissionType.DISTANCE_TOTAL to intArrayOf(2000, 4000, 6000, 8000, 10000, 15000, 20000, 30000, 40000, 50000),
        MissionType.CONES_RUN to intArrayOf(8, 12, 16, 20, 25, 30, 40, 50, 60, 75),
        MissionType.OVERTAKES_RUN to intArrayOf(15, 25, 35, 50, 65, 80, 100, 125, 150, 200),
        MissionType.NEAR_MISS_RUN to intArrayOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15),
        MissionType.TRUCKS_TOTAL to intArrayOf(3, 5, 8, 12, 16, 20, 30, 40, 50, 60),
        // índice do terreno a alcançar: 1 = Cidade, 2 = Deserto, 3 = Neve, 4 = Noite...
        MissionType.REACH_TERRAIN to intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
        MissionType.NO_CHANGE_RUN to intArrayOf(100, 150, 200, 250, 300, 350, 400, 450, 500, 600),
        // quantos desertos atravessar numa corrida
        MissionType.CROSS_DESERT to intArrayOf(1, 1, 1, 2, 2, 2, 2, 3, 3, 3),
    )

    fun target(type: MissionType, level: Int): Int = targets.getValue(type)[level.coerceIn(1, MAX_LEVEL) - 1]

    /** De 30 cones (nível 1) a 250 cones (nível 10). */
    fun reward(level: Int): Int {
        val l = level.coerceIn(1, MAX_LEVEL)
        return 30 + Math.round((l - 1) * (250 - 30) / (MAX_LEVEL - 1f))
    }

    /** O número da corrida que a missão mede. */
    fun value(type: MissionType, s: RunStats): Int = when (type) {
        MissionType.DISTANCE_RUN, MissionType.DISTANCE_TOTAL -> s.distance.toInt()
        MissionType.CONES_RUN -> s.cones
        MissionType.OVERTAKES_RUN -> s.overtakes
        MissionType.NEAR_MISS_RUN -> s.nearMisses
        MissionType.TRUCKS_TOTAL -> s.trucksPassed
        MissionType.REACH_TERRAIN -> s.farthestTerrainIndex
        MissionType.NO_CHANGE_RUN -> s.longestNoChange.toInt()
        MissionType.CROSS_DESERT -> desertsCrossed(s.farthestTerrainIndex)
    }

    /** Desertos inteiros atravessados quando se chega ao terreno [farthest]. */
    fun desertsCrossed(farthest: Int): Int {
        val desert = Terrain.DESERT.ordinal
        val cycle = Terrain.entries.size
        var count = 0
        var i = desert
        while (i + 1 <= farthest) {
            count++
            i += cycle
        }
        return count
    }

    /** Missões de carreta só depois que o jogador já viu a fase com carretas. */
    fun eligible(type: MissionType, records: Records): Boolean = when (type) {
        MissionType.TRUCKS_TOTAL -> records.farthestTerrainIndex >= TRUCK_TERRAIN_INDEX
        else -> true
    }
}

/** As 3 missões ativas e o nível de cada tipo. Imutável. */
data class MissionBoard(
    val active: List<Mission> = DEFAULT_ACTIVE,
    /** Próximo nível de cada tipo. */
    val levels: Map<MissionType, Int> = emptyMap(),
    /** Sorteios já feitos (a semente salva impede "rerrolar" reabrindo o app). */
    val draws: Int = 0,
    val seed: Long = 20261214L,
) {
    data class FinishResult(val board: MissionBoard, val completed: List<Mission>, val reward: Int)

    fun levelOf(type: MissionType): Int = levels[type] ?: 1

    /** Missões que já estão completas no meio da corrida (para o aviso no HUD). */
    fun completedDuring(stats: RunStats, previous: RunStats? = null): List<Mission> =
        active.filter { it.isDone(stats, previous) }

    /** Começo de uma corrida nova: as missões "frescas" passam a contar. */
    fun startRun(): MissionBoard =
        if (active.none { it.fresh }) this else copy(active = active.map { it.copy(fresh = false) })

    /**
     * Fim de corrida: soma as acumuladas, conclui o que bateu o alvo e sorteia as
     * substitutas. [previous] são os números já contados (quando o jogador continuou).
     */
    fun finishRun(stats: RunStats, records: Records, previous: RunStats? = null): FinishResult {
        var board = this
        val completed = ArrayList<Mission>()
        val next = ArrayList<Mission>(active.size)
        for (m in active) {
            val p = m.progress(stats, previous)
            if (!m.fresh && p >= m.target) {
                completed += m
            } else {
                next += if (m.type.accumulated && !m.fresh) m.copy(stored = p) else m
            }
        }
        board = board.copy(active = next)
        for (m in completed) {
            board = board.raiseLevel(m.type, m.level)
        }
        repeat(completed.size) { board = board.drawNew(records, fresh = previous != null) }
        // Missões novas criadas depois de uma batida comum não precisam esperar.
        if (previous == null) board = board.copy(active = board.active.map { it.copy(fresh = false) })
        return FinishResult(board, completed, completed.sumOf { it.reward })
    }

    /** Troca a missão da posição [index] por outra (anúncio premiado). */
    fun replace(index: Int, records: Records): MissionBoard {
        if (index !in active.indices) return this
        val rest = active.filterIndexed { i, _ -> i != index }
        val drawn = copy(active = rest).drawNew(records, fresh = false, exclude = setOf(active[index].type))
        // mantém a nova missão na mesma posição
        val newMission = drawn.active.last()
        val list = rest.toMutableList().apply { add(index, newMission) }
        return drawn.copy(active = list)
    }

    private fun raiseLevel(type: MissionType, level: Int): MissionBoard =
        copy(levels = levels + (type to minOf(MissionCatalog.MAX_LEVEL, maxOf(levelOf(type), level + 1))))

    private fun drawNew(records: Records, fresh: Boolean, exclude: Set<MissionType> = emptySet()): MissionBoard {
        val rng = Random(seed + draws * 7919L)
        val taken = active.map { it.type }.toSet() + exclude
        var options = MissionType.entries.filter { it !in taken && MissionCatalog.eligible(it, records) }
        if (options.isEmpty()) options = MissionType.entries.filter { it !in active.map { m -> m.type } }
        val type = options[rng.nextInt(options.size)]
        return copy(
            active = active + Mission(type, levelOf(type), fresh = fresh),
            draws = draws + 1,
        )
    }

    companion object {
        val DEFAULT_ACTIVE = listOf(
            Mission(MissionType.DISTANCE_RUN, 1),
            Mission(MissionType.CONES_RUN, 1),
            Mission(MissionType.OVERTAKES_RUN, 1),
        )

        /** Texto compacto para salvar: "TIPO:nível:guardado:fresh;...|TIPO:nível,...|draws|seed". */
        fun encode(b: MissionBoard): String {
            val a = b.active.joinToString(";") { "${it.type.name}:${it.level}:${it.stored}:${if (it.fresh) 1 else 0}" }
            val l = b.levels.entries.joinToString(",") { "${it.key.name}:${it.value}" }
            return "$a|$l|${b.draws}|${b.seed}"
        }

        fun decode(text: String?): MissionBoard {
            if (text.isNullOrBlank()) return MissionBoard()
            return try {
                val parts = text.split("|")
                val active = parts[0].split(";").filter { it.isNotBlank() }.map {
                    val f = it.split(":")
                    Mission(MissionType.valueOf(f[0]), f[1].toInt(), f[2].toInt(), f.getOrNull(3) == "1")
                }
                val levels = parts.getOrElse(1) { "" }.split(",").filter { it.isNotBlank() }.associate {
                    val f = it.split(":")
                    MissionType.valueOf(f[0]) to f[1].toInt()
                }
                MissionBoard(
                    active = if (active.size == 3) active else DEFAULT_ACTIVE,
                    levels = levels,
                    draws = parts.getOrElse(2) { "0" }.toInt(),
                    seed = parts.getOrElse(3) { "20261214" }.toLong(),
                )
            } catch (e: RuntimeException) {
                MissionBoard()
            }
        }
    }
}
