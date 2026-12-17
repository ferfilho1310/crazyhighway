package com.games.crazyhighway.core

/**
 * Todos os números de equilíbrio do jogo num só lugar.
 *
 * Coordenadas: x é lateral (metros, 0 = centro da pista), z é profundidade
 * (metros, cresce em direção à câmera). O carro do jogador fica parado em [playerZ]
 * e o mundo rola para +z. Os veículos andam no mesmo sentido do jogador, mais devagar,
 * então também se aproximam da câmera, só que com velocidade relativa menor.
 */
data class GameTuning(
    val laneCount: Int = 3,
    val laneWidth: Float = 3.1f,

    val playerZ: Float = 6f,
    val playerLength: Float = 3.2f,
    val playerWidth: Float = 1.7f,

    /** Onde nascem as fileiras de trânsito (além da neblina). */
    val spawnZ: Float = -120f,
    /** A partir daqui o objeto já aparece através da neblina. */
    val visibleZ: Float = -80f,
    /** Profundidade (metros à frente do jogador) em que a neblina começa. */
    val fogStartDepth: Float = 42f,
    /** Depois daqui o objeto saiu da tela por baixo e é descartado. */
    val despawnZ: Float = 22f,

    /**
     * Velocidade sobe sem parar, de forma contínua: [baseSpeed] + [speedGainPerKm] a cada
     * 1.000 m, até [maxSpeed] (limite só para a pista continuar legível).
     */
    val baseSpeed: Float = 24f,
    val speedGainPerKm: Float = 8f,
    val maxSpeed: Float = 70f,
    val terrainLength: Float = 500f,
    /** Trecho final de cada terreno em que as cores passam para o próximo. */
    val terrainBlendLength: Float = 60f,

    /** Velocidade do trânsito como fração da velocidade do jogador. */
    val trafficSpeedFraction: Float = 0.5f,

    val laneChangeSeconds: Float = 0.18f,
    val hitboxFactor: Float = 0.85f,

    val initialSafeSeconds: Float = 3f,
    /** Tempo de reação mínimo garantido entre fileiras. */
    val reactionSeconds: Float = 0.55f,
    val fairnessMarginSeconds: Float = 0.10f,

    /**
     * Intervalo entre fileiras (segundos de aproximação). Começa em [baseGapSeconds] e
     * cai continuamente até [minGapSeconds] (o piso justo), com escala [densityScaleMeters].
     */
    val baseGapSeconds: Float = 1.15f,
    val minGapSeconds: Float = 0.9f,
    val densityScaleMeters: Float = 1500f,
    /** Variação aleatória extra do intervalo (fração), que também diminui com a distância. */
    val gapJitter: Float = 0.4f,

    /** Chance de o corredor livre mudar de faixa de uma fileira para a outra. */
    val corridorChangeChance: Float = 0.7f,

    /** Chance de uma faixa ocupada ganhar um segundo carro logo à frente (comboio). */
    val convoyChance: Float = 0.4f,

    /** Fileiras com dois carros lado a lado: começa em [pairChanceBase] e sobe por km. */
    val pairChanceBase: Float = 0.35f,
    val pairChancePerKm: Float = 0.12f,
    val maxPairChance: Float = 0.85f,

    /**
     * Buracos ao lado de fileiras de um carro só, na faixa que não é o corredor.
     * Cair num buraco = o carro some e a corrida acaba.
     */
    val holeBaseChance: Float = 0.30f,
    val holeChancePerKm: Float = 0.08f,
    val holeMaxChance: Float = 0.7f,
    /**
     * Buracos no espaço entre fileiras, numa faixa que o jogador não precisa usar para
     * chegar ao próximo corredor. Enchem a pista sem quebrar a regra de justiça.
     */
    val gapHoleStartMeters: Float = 300f,
    val gapHoleChancePerKm: Float = 0.15f,
    val gapHoleMaxChance: Float = 0.55f,
    /** Carros enchendo o espaço entre fileiras (mesma regra dos buracos entre fileiras). */
    val gapCarBaseChance: Float = 0.25f,
    val gapCarChancePerKm: Float = 0.25f,
    val gapCarMaxChance: Float = 0.9f,
    val holeLength: Float = 4.2f,
    val holeWidth: Float = 2.6f,

    /** Carros que trocam de faixa "do nada" (sem seta), a partir de [swerveStartMeters]. */
    val swerveStartMeters: Float = 500f,
    val swerveBaseChance: Float = 0.10f,
    val swerveChancePerKm: Float = 0.06f,
    val swerveMaxChance: Float = 0.45f,
    /**
     * O carro começa a trocar quando faltam estes segundos para chegar ao jogador.
     * Sem aviso (sem seta): a troca termina com 1,2 s para reagir, acima do mínimo justo.
     */
    val swerveWarnSeconds: Float = 1.8f,
    /** Tempo de seta antes da troca. 0 = sem aviso (decisão de design: dicas demais atrapalham). */
    val swerveBlinkSeconds: Float = 0f,
    val swerveMoveSeconds: Float = 0.6f,

    /** Carretas a partir de [truckStartMeters], ficando mais comuns por km. */
    val truckStartMeters: Float = 1500f,
    val truckBaseChance: Float = 0.08f,
    val truckChancePerKm: Float = 0.05f,
    val maxTruckChance: Float = 0.35f,
    val truckWarningSeconds: Float = 1.5f,

    /** Distância lateral (centro a centro) abaixo da qual uma ultrapassagem vale "Por pouco!". */
    val nearMissDx: Float = 2.3f,
    val nearMissBonus: Int = 10,
    val pointsPerMeter: Float = 1f,

    val coneRowChance: Float = 0.35f,
    val coneSpacing: Float = 2.5f,
    val maxConesPerLine: Int = 5,

    val reviveInvincibleSeconds: Float = 2f,

    val fixedStep: Float = 1f / 240f,
) {
    fun laneX(lane: Int): Float = (lane - (laneCount - 1) / 2f) * laneWidth
}
