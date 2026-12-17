package com.games.crazyhighway.core

import kotlin.math.exp

/**
 * Dificuldade contínua: quanto mais longe, mais rápido e mais cheio.
 * - Velocidade sobe um pouco a cada metro, sem degraus.
 * - O intervalo entre fileiras cai até o piso justo.
 * - Pares lado a lado, buracos, carros que trocam de faixa e carretas ficam mais comuns.
 *
 * A regra de justiça continua: sempre existe uma faixa livre alcançável. Quem bate é
 * porque não reagiu a tempo; com o intervalo encostando no piso, uma hora todo mundo erra.
 */
class DifficultyCurve(private val tuning: GameTuning) {
    private val schedule = TerrainSchedule(tuning)

    private fun km(distance: Float) = distance.coerceAtLeast(0f) / 1000f

    fun targetSpeedAt(distance: Float): Float =
        (tuning.baseSpeed + tuning.speedGainPerKm * km(distance)).coerceAtMost(tuning.maxSpeed)

    /** 1 no começo, tendendo a 0 bem longe: quanto ainda falta para o trânsito ficar no máximo. */
    fun easeAt(distance: Float): Float = exp(-distance.coerceAtLeast(0f) / tuning.densityScaleMeters)

    fun gapSecondsAt(distance: Float): Float =
        tuning.minGapSeconds + (tuning.baseGapSeconds - tuning.minGapSeconds) * easeAt(distance)

    /** Variação aleatória do intervalo: some com a distância (o trânsito fica sempre cerrado). */
    fun gapJitterAt(distance: Float): Float = tuning.gapJitter * (0.15f + 0.85f * easeAt(distance))

    fun pairChanceAt(distance: Float): Float =
        (tuning.pairChanceBase + tuning.pairChancePerKm * km(distance)).coerceAtMost(tuning.maxPairChance)

    /** Chance de cada veículo gerado ser uma carreta, já com o peso do terreno. */
    fun truckChanceAt(distance: Float): Float {
        if (distance < tuning.truckStartMeters) return 0f
        val base = (tuning.truckBaseChance + tuning.truckChancePerKm * km(distance - tuning.truckStartMeters))
            .coerceAtMost(tuning.maxTruckChance)
        return (base * schedule.terrainAt(distance).truckWeight).coerceAtMost(0.6f)
    }

    /** Chance de uma fileira de um carro só ganhar um buraco na faixa que sobra. */
    fun holeChanceAt(distance: Float): Float =
        (tuning.holeBaseChance + tuning.holeChancePerKm * km(distance)).coerceAtMost(tuning.holeMaxChance)

    /** Chance de um buraco no espaço entre duas fileiras. */
    fun gapHoleChanceAt(distance: Float): Float {
        if (distance < tuning.gapHoleStartMeters) return 0f
        return (tuning.gapHoleChancePerKm * km(distance - tuning.gapHoleStartMeters) + 0.05f)
            .coerceAtMost(tuning.gapHoleMaxChance)
    }

    /** Chance de encher o espaço entre fileiras com carros (numa faixa fora do caminho). */
    fun gapCarChanceAt(distance: Float): Float {
        if (distance < tuning.gapHoleStartMeters) return 0f
        return (tuning.gapCarBaseChance + tuning.gapCarChancePerKm * km(distance)).coerceAtMost(tuning.gapCarMaxChance)
    }

    /** Chance de uma fileira de um carro só ter um carro que troca de faixa sozinho. */
    fun swerveChanceAt(distance: Float): Float {
        if (distance < tuning.swerveStartMeters) return 0f
        return (tuning.swerveBaseChance + tuning.swerveChancePerKm * km(distance - tuning.swerveStartMeters))
            .coerceAtMost(tuning.swerveMaxChance)
    }

    /** Menor intervalo de segurança aceitável num terreno (segundos de aproximação). */
    fun fairGapSeconds(terrain: Terrain): Float =
        tuning.reactionSeconds + tuning.laneChangeSeconds * terrain.laneChangeFactor + tuning.fairnessMarginSeconds
}
