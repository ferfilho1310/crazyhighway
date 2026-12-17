package com.games.crazyhighway.core

import kotlin.random.Random

/**
 * Gera o trânsito em fileiras. Cada fileira ocupa 1 ou 2 faixas e deixa uma faixa
 * livre (o "corredor"). O corredor de uma fileira fica no máximo a uma faixa do
 * corredor da anterior, e o espaço entre fileiras sempre dá tempo de reagir e
 * trocar de faixa. Assim existe sempre um caminho possível (regra de justiça).
 *
 * Todos os veículos andam na mesma velocidade, então a distância entre fileiras
 * não muda enquanto elas estão na tela.
 */
class TrafficGenerator(
    private val tuning: GameTuning,
    seed: Long,
) {
    private val rng = Random(seed)
    private val curve = DifficultyCurve(tuning)
    private val schedule = TerrainSchedule(tuning)
    private var nextId = 0

    /** Ponta mais distante da última fileira gerada. */
    var lastFar: Float = 0f
        private set
    var lastCorridor: Int = tuning.laneCount / 2
        private set
    private var pendingGap = -1f
    /** Faixas que a fileira anterior ocupava (para os buracos entre fileiras). */
    private var lastMask = 0
    private var lastHadSwerve = false
    /** Fileiras que chegam antes daqui (respiro inicial) não fecham a faixa do jogador. */
    private var safeLimit = Float.MAX_VALUE

    private val trafficFactor get() = 1f - tuning.trafficSpeedFraction

    fun reset(playerLane: Int, startSpeed: Float) {
        val rel = startSpeed * trafficFactor
        // Já começa com trânsito nas outras faixas, desde perto do carro; a faixa do
        // jogador fica livre pelos primeiros segundos.
        safeLimit = tuning.playerZ - tuning.playerLength / 2f - tuning.initialSafeSeconds * rel
        lastFar = tuning.playerZ - tuning.playerLength / 2f - 6f
        lastCorridor = playerLane
        pendingGap = -1f
        lastMask = 0
        lastHadSwerve = false
    }

    /** Desloca a referência junto com o trânsito. */
    fun advance(dz: Float) {
        lastFar += dz
        if (safeLimit != Float.MAX_VALUE) safeLimit += dz
    }

    /** Distância em que um ponto do trânsito em [z] vai cruzar o jogador. */
    fun meetDistance(currentDistance: Float, z: Float): Float =
        currentDistance + (tuning.playerZ - z) / trafficFactor

    fun fill(
        distance: Float,
        vehicles: MutableList<Vehicle>,
        rows: MutableList<TrafficRow>,
        cones: MutableList<Cone>,
        holes: MutableList<Hole> = ArrayList(),
    ) {
        while (true) {
            if (pendingGap < 0f) pendingGap = computeGap(distance)
            val near = lastFar - pendingGap
            if (near < tuning.spawnZ) break
            spawnRow(distance, near, vehicles, rows, cones, holes)
            pendingGap = -1f
        }
    }

    private fun relSpeedAround(meet: Float): Float {
        val speed = maxOf(curve.targetSpeedAt(meet), curve.targetSpeedAt(meet + 150f))
        return speed * trafficFactor
    }

    private fun computeGap(distance: Float): Float {
        val meet = meetDistance(distance, lastFar)
        val terrain = schedule.terrainAt(meet)
        val fair = curve.fairGapSeconds(terrain)
        val base = curve.gapSecondsAt(meet)
        val seconds = maxOf(fair, base * (1f + rng.nextFloat() * curve.gapJitterAt(meet)))
        return seconds * relSpeedAround(meet) + tuning.playerLength
    }

    private fun spawnRow(
        distance: Float,
        near: Float,
        vehicles: MutableList<Vehicle>,
        rows: MutableList<TrafficRow>,
        cones: MutableList<Cone>,
        holes: MutableList<Hole>,
    ) {
        val meet = meetDistance(distance, near)
        val terrain = schedule.terrainAt(meet)
        val lanes = tuning.laneCount

        val inSafeStart = near > safeLimit
        val corridor = when {
            inSafeStart -> lastCorridor
            rng.nextFloat() < tuning.corridorChangeChance -> {
                val options = listOf(lastCorridor - 1, lastCorridor + 1).filter { it in 0 until lanes }
                options[rng.nextInt(options.size)]
            }
            else -> lastCorridor
        }
        val count = if (rng.nextFloat() < curve.pairChanceAt(meet)) 2 else 1

        // Quando o corredor muda, a fileira fecha a faixa onde o corredor estava:
        // aparece carro na frente do jogador e ele precisa desviar.
        val candidates = (0 until lanes).filter { it != corridor }.shuffled(rng).toMutableList()
        if (corridor != lastCorridor && candidates.remove(lastCorridor)) candidates.add(0, lastCorridor)
        val blocked = candidates.take(count.coerceAtMost(lanes - 1))

        var far = Float.MAX_VALUE
        var rowNear = -Float.MAX_VALUE
        var mask = 0
        val created = ArrayList<Vehicle>(4)
        for (lane in blocked) {
            val type = pickType(meet, terrain)
            val offset = rng.nextFloat() * 2.5f
            val z = near - offset - type.length / 2f
            val v = Vehicle(
                id = nextId++,
                type = type,
                lane = lane,
                x = tuning.laneX(lane),
                z = z,
                color = NPC_COLORS[rng.nextInt(NPC_COLORS.size)],
                variant = rng.nextInt(1000),
            )
            vehicles += v
            created += v
            far = minOf(far, v.farEdge)
            rowNear = maxOf(rowNear, v.nearEdge)
            mask = mask or (1 shl lane)
            // Comboio: mais um carro na mesma faixa, um pouco à frente. Só alonga a fileira
            // (a regra de justiça mede pelas pontas), mas enche mais a pista.
            if (!type.isTruck && rng.nextFloat() < tuning.convoyChance) {
                val t2 = if (rng.nextFloat() < 0.75f) VehicleType.CAR else VehicleType.PICKUP
                val z2 = v.farEdge - (1.8f + rng.nextFloat() * 2.5f) - t2.length / 2f
                val v2 = Vehicle(
                    id = nextId++,
                    type = t2,
                    lane = lane,
                    x = tuning.laneX(lane),
                    z = z2,
                    color = NPC_COLORS[rng.nextInt(NPC_COLORS.size)],
                    variant = rng.nextInt(1000),
                )
                vehicles += v2
                created += v2
                far = minOf(far, v2.farEdge)
            }
        }

        if (rng.nextFloat() < tuning.coneRowChance) {
            placeCones(previousFar = lastFar, rowFar = far, lane = corridor, meet = meet, cones = cones)
        }

        val row = TrafficRow(corridor, mask, far, rowNear)
        for (v in created) v.row = row
        rows += row
        fillGap(corridor, inSafeStart, meet, rowNear, holes, vehicles)
        var swerved = false
        if (!maybeHole(blocked, corridor, inSafeStart, meet, far, rowNear, holes)) {
            swerved = maybeSwerve(created, blocked, corridor, inSafeStart, meet)
        }
        lastMask = mask
        lastHadSwerve = swerved
        lastFar = far
        lastCorridor = corridor
    }

    /**
     * Numa fileira de um carro só, a faixa que sobra (nem o carro, nem o corredor)
     * pode ganhar um buraco no trecho da fileira. Fica igual a uma fileira de dois
     * carros: só o corredor passa. O buraco é parado, então a posição usa a mesma
     * conversão dos cones.
     */
    private fun maybeHole(
        blocked: List<Int>, corridor: Int, safe: Boolean, meet: Float,
        rowFar: Float, rowNear: Float, holes: MutableList<Hole>,
    ): Boolean {
        if (safe || blocked.size != 1) return false
        if (rng.nextFloat() >= curve.holeChanceAt(meet)) return false
        val lane = (0 until tuning.laneCount).firstOrNull { it != corridor && it !in blocked } ?: return false
        val center = (rowFar + rowNear) / 2f
        val z = tuning.playerZ - (tuning.playerZ - center) / trafficFactor
        holes += Hole(tuning.laneX(lane), z, lane, tuning.holeLength, tuning.holeWidth, rng.nextInt(1000))
        return true
    }

    /**
     * Numa fileira de um carro só, o carro da frente pode trocar para a faixa
     * vizinha que está livre e que não é o corredor. O corredor nunca fecha, então
     * a regra de justiça continua valendo; quem está na outra faixa precisa reagir.
     */
    private fun maybeSwerve(created: List<Vehicle>, blocked: List<Int>, corridor: Int, safe: Boolean, meet: Float): Boolean {
        if (safe || blocked.size != 1) return false
        if (rng.nextFloat() >= curve.swerveChanceAt(meet)) return false
        val from = blocked[0]
        val target = (0 until tuning.laneCount).firstOrNull { it != from && it != corridor && kotlin.math.abs(it - from) == 1 }
            ?: return false
        val lead = created.filter { it.lane == from && (it.type == VehicleType.CAR || it.type == VehicleType.PICKUP) }
            .maxByOrNull { it.nearEdge } ?: return false
        lead.swerveTo = target
        lead.swerveDir = if (target > from) 1 else -1
        lead.swerveState = SwerveState.WAITING
        return true
    }

    /**
     * Buraco no espaço entre a fileira anterior e esta. Só numa faixa que a fileira
     * anterior ocupava (o jogador não podia estar nela) e que não é nenhum dos dois
     * corredores: quem segue a faixa livre nunca precisa passar por ali.
     */
    private fun fillGap(
        corridor: Int, safe: Boolean, meet: Float, rowNear: Float,
        holes: MutableList<Hole>, vehicles: MutableList<Vehicle>,
    ) {
        if (safe || lastHadSwerve || lastMask == 0) return
        // Faixas fora do caminho: nem o corredor da fileira anterior nem o desta.
        val offPath = (0 until tuning.laneCount).filter { it != corridor && it != lastCorridor }
        if (offPath.isEmpty()) return
        val gapLength = lastFar - rowNear
        // Buraco: só onde a fileira anterior tinha carro (o jogador não podia estar ali).
        val holeLanes = offPath.filter { (lastMask and (1 shl it)) != 0 }
        if (holeLanes.isNotEmpty() && rng.nextFloat() < curve.gapHoleChanceAt(meet) &&
            gapLength >= tuning.holeLength * trafficFactor + 2f
        ) {
            val lane = holeLanes[rng.nextInt(holeLanes.size)]
            val center = (lastFar + rowNear) / 2f
            val z = tuning.playerZ - (tuning.playerZ - center) / trafficFactor
            holes += Hole(tuning.laneX(lane), z, lane, tuning.holeLength, tuning.holeWidth, rng.nextInt(1000))
            return
        }
        // Carros no meio do espaço, nas faixas fora do caminho: a pista fica cheia
        // sem tirar o tempo de reação de quem segue a faixa livre.
        for (lane in offPath) {
            if (rng.nextFloat() >= curve.gapCarChanceAt(meet)) continue
            var front = lastFar - 1.5f - rng.nextFloat() * 3f
            while (true) {
                val type = if (rng.nextFloat() < 0.75f) VehicleType.CAR else VehicleType.PICKUP
                val z = front - type.length / 2f
                if (z - type.length / 2f < rowNear + 1.5f) break
                vehicles += Vehicle(
                    id = nextId++,
                    type = type,
                    lane = lane,
                    x = tuning.laneX(lane),
                    z = z,
                    color = NPC_COLORS[rng.nextInt(NPC_COLORS.size)],
                    variant = rng.nextInt(1000),
                )
                front = z - type.length / 2f - (2.5f + rng.nextFloat() * 5f)
            }
        }
    }

    /**
     * Cones ficam parados na pista, enquanto o trânsito anda. Uma posição z do
     * trânsito vira, para um objeto parado, playerZ - (playerZ - z) / (1 - f):
     * os dois chegam ao jogador no mesmo instante, qualquer que seja a velocidade.
     * Os cones só ocupam o trecho em que a faixa do corredor está garantidamente livre.
     */
    private fun placeCones(previousFar: Float, rowFar: Float, lane: Int, meet: Float, cones: MutableList<Cone>) {
        val terrain = schedule.terrainAt(meet)
        val laneChangeDist = tuning.laneChangeSeconds * terrain.laneChangeFactor * relSpeedAround(meet)
        val start = previousFar - tuning.playerLength - laneChangeDist - 2f
        val available = start - rowFar
        if (available < tuning.coneSpacing) return
        val n = minOf(tuning.maxConesPerLine, (available / tuning.coneSpacing).toInt() + 1)
        if (n < 2) return
        val x = tuning.laneX(lane)
        for (i in 0 until n) {
            val zTraffic = start - i * tuning.coneSpacing
            val zStatic = tuning.playerZ - (tuning.playerZ - zTraffic) / trafficFactor
            cones += Cone(x, zStatic, lane)
        }
    }

    private fun pickType(meet: Float, terrain: Terrain): VehicleType {
        if (rng.nextFloat() < curve.truckChanceAt(meet)) {
            return VehicleType.trucks[rng.nextInt(VehicleType.trucks.size)]
        }
        val r = rng.nextFloat()
        val busChance = 0.07f * terrain.busWeight
        return when {
            r < busChance -> VehicleType.BUS
            r < busChance + 0.22f -> VehicleType.PICKUP
            else -> VehicleType.CAR
        }
    }

    companion object {
        val NPC_COLORS = intArrayOf(
            0xFF378ADD.toInt(), // azul
            0xFF5DCAA5.toInt(), // verde-água
            0xFF9FD356.toInt(), // verde-limão
            0xFF7F77DD.toInt(), // roxo
            0xFFEDEDED.toInt(), // branco
            0xFFEF9F27.toInt(), // laranja
            0xFFF2D04A.toInt(), // amarelo
            0xFF8A93A0.toInt(), // cinza
            0xFFD4537E.toInt(), // rosa
        )
    }
}
