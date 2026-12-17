package com.games.crazyhighway.core

/** Terrenos na ordem em que aparecem; o ciclo se repete. */
enum class Terrain(
    /** Multiplica o tempo da troca de faixa (pista escorregadia na neve). */
    val laneChangeFactor: Float = 1f,
    /** Multiplica o alcance da visão (neblina mais perto à noite). */
    val visibilityFactor: Float = 1f,
    /** Peso das carretas neste terreno. */
    val truckWeight: Float = 1f,
    /** Peso dos ônibus neste terreno. */
    val busWeight: Float = 1f,
) {
    BEACH,
    CITY(truckWeight = 0.5f, busWeight = 2.5f),
    DESERT(truckWeight = 2f, busWeight = 0.5f),
    SNOW(laneChangeFactor = 1.2f),
    NIGHT(visibilityFactor = 0.85f);

    companion object {
        fun forIndex(index: Int): Terrain = entries[Math.floorMod(index, entries.size)]
    }
}

/** Converte distância percorrida em terreno atual, próximo e progresso da transição. */
class TerrainSchedule(private val tuning: GameTuning) {

    fun indexAt(distance: Float): Int = Math.floor((distance / tuning.terrainLength).toDouble()).toInt().coerceAtLeast(0)

    fun terrainAt(distance: Float): Terrain = Terrain.forIndex(indexAt(distance))

    /**
     * 0 enquanto o terreno é "puro"; sobe até 1 no trecho final, em que as cores
     * vão passando para o próximo terreno.
     */
    fun blendAt(distance: Float): Float {
        val into = distance - indexAt(distance) * tuning.terrainLength
        val start = tuning.terrainLength - tuning.terrainBlendLength
        if (into <= start) return 0f
        return ((into - start) / tuning.terrainBlendLength).coerceIn(0f, 1f)
    }

    /** Metros que faltam para o próximo terreno. */
    fun metersToNext(distance: Float): Float =
        (indexAt(distance) + 1) * tuning.terrainLength - distance
}
