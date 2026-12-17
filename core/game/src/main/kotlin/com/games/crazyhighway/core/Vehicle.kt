package com.games.crazyhighway.core

/** Tipos de veículo do trânsito. Medidas em metros. */
enum class VehicleType(
    val length: Float,
    val width: Float,
    val height: Float,
    val isTruck: Boolean = false,
) {
    CAR(3.2f, 1.7f, 1.45f),
    PICKUP(3.7f, 1.8f, 1.55f),
    BUS(6.4f, 2.2f, 2.5f),
    TRUCK_BOX(9.5f, 2.3f, 2.9f, isTruck = true),
    TRUCK_TANK(9.5f, 2.3f, 2.6f, isTruck = true),
    CAR_CARRIER(11.5f, 2.3f, 2.9f, isTruck = true),
    BITRAIN(14.5f, 2.3f, 2.9f, isTruck = true);

    companion object {
        val trucks: List<VehicleType> = entries.filter { it.isTruck }
    }
}

/** Um veículo do trânsito. Mutável para não alocar a cada passo. */
class Vehicle(
    val id: Int,
    val type: VehicleType,
    lane: Int,
    var x: Float,
    /** Centro do veículo no eixo z. */
    var z: Float,
    /** Cor da carroceria (ARGB). */
    val color: Int,
    /** Variação visual (sorteada), usada pelo desenho. */
    val variant: Int,
) {
    /** Faixa atual (muda quando o carro troca de faixa "do nada"). */
    var lane: Int = lane
        internal set

    /** Fileira a que pertence (para atualizar as faixas ocupadas quando ele troca). */
    internal var row: TrafficRow? = null

    /** Faixa para onde vai trocar, ou -1 se segue reto. */
    var swerveTo: Int = -1
        internal set
    var swerveState: SwerveState = SwerveState.NONE
        internal set
    /** Segundos com a seta piscando; durante o movimento, o progresso de 0 a 1. */
    var swerveTime: Float = 0f
        internal set
    internal var swerveFromX: Float = 0f

    /** Para que lado vai (-1 esquerda, +1 direita). */
    var swerveDir: Int = 0
        internal set

    /** Lado da seta (-1 esquerda, +1 direita, 0 nenhum) enquanto avisa ou troca. */
    val signal: Int
        get() = if (swerveState == SwerveState.BLINKING || swerveState == SwerveState.MOVING) swerveDir else 0

    /** 0..1 do movimento lateral (para inclinar o desenho). */
    val swerveProgress: Float
        get() = if (swerveState == SwerveState.MOVING) swerveTime else 0f

    /** Ponta da frente (mais longe da câmera). */
    val farEdge: Float get() = z - type.length / 2f
    /** Traseira (mais perto da câmera). */
    val nearEdge: Float get() = z + type.length / 2f

    internal var minDx: Float = Float.MAX_VALUE
    internal var overlapping: Boolean = false
    internal var passed: Boolean = false
}

/** Etapas de um carro que troca de faixa sozinho. */
enum class SwerveState { NONE, WAITING, BLINKING, MOVING, DONE }

/** Uma fileira gerada de uma vez: ocupa algumas faixas e deixa [corridorLane] livre. */
class TrafficRow(
    val corridorLane: Int,
    /** Bits das faixas ocupadas (bit 0 = faixa 0). Muda se um carro trocar de faixa. */
    blockedMask: Int,
    var far: Float,
    var near: Float,
) {
    var blockedMask: Int = blockedMask
        internal set
}

/**
 * Buraco parado na pista. Se o centro do carro passar por cima, o carro cai e some.
 * [z] é o centro; [length] vai no sentido da pista.
 */
class Hole(
    val x: Float,
    var z: Float,
    val lane: Int,
    val length: Float,
    val width: Float,
    /** Variação do desenho. */
    val variant: Int,
)

/** Cone parado na pista. */
class Cone(
    var x: Float,
    var z: Float,
    val lane: Int,
) {
    var collected: Boolean = false
}
