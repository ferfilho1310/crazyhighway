package com.games.crazyhighway.core

import kotlin.math.abs

enum class RunState { RUNNING, PAUSED, CRASHED }

/** Como a corrida acabou. */
enum class CrashReason { NONE, VEHICLE, HOLE }

/** Eventos desde a última leitura; o controlador lê e zera (sons, vibração, avisos). */
class SimEvents {
    var conesCollected = 0
    var nearMisses = 0
    var laneChanges = 0
    var crashed = false
    var newTerrain: Terrain? = null

    fun clear() {
        conesCollected = 0
        nearMisses = 0
        laneChanges = 0
        crashed = false
        newTerrain = null
    }
}

/**
 * A corrida inteira, em Kotlin puro e determinística: mesma semente e mesmas
 * entradas nos mesmos passos dão o mesmo resultado.
 */
class Simulation(
    val tuning: GameTuning = GameTuning(),
    seed: Long = 0L,
) {
    val schedule = TerrainSchedule(tuning)
    val curve = DifficultyCurve(tuning)
    val player = Player(tuning)
    private val generator = TrafficGenerator(tuning, seed)

    val vehicles = ArrayList<Vehicle>(64)
    val rows = ArrayList<TrafficRow>(32)
    val cones = ArrayList<Cone>(64)
    val holes = ArrayList<Hole>(32)
    val stats = RunStats()
    val events = SimEvents()

    /** Faixas com carreta chegando (aviso antes de ela aparecer). */
    val truckWarning = BooleanArray(tuning.laneCount)

    var state = RunState.RUNNING
        private set
    var speed = tuning.baseSpeed
        private set
    val distance: Float get() = stats.distance
    var elapsed = 0f
        private set
    /** Segundos desde a batida (para a animação); -1 se não bateu. */
    var crashTime = -1f
        private set
    var crashReason = CrashReason.NONE
        private set
    var invincibleTime = 0f
        private set
    var revivesUsed = 0
        private set

    private var accumulator = 0f
    private var lastTerrainIndex = 0
    private var noChangeStart = 0f
    private var lastChanges = 0

    val terrain: Terrain get() = schedule.terrainAt(distance)

    init {
        player.reset()
        generator.reset(player.lane, speed)
        generator.fill(0f, vehicles, rows, cones, holes)
    }

    fun press(direction: Int) {
        if (state == RunState.RUNNING) player.press(direction)
    }

    fun pause() {
        if (state == RunState.RUNNING) state = RunState.PAUSED
    }

    fun resume() {
        if (state == RunState.PAUSED) state = RunState.RUNNING
    }

    /** Avança o tempo real; roda passos fixos de [GameTuning.fixedStep]. */
    fun advance(dt: Float) {
        val clamped = dt.coerceIn(0f, 0.1f)
        if (state == RunState.CRASHED) {
            crashTime += clamped
            return
        }
        if (state != RunState.RUNNING) return
        accumulator += clamped
        val h = tuning.fixedStep
        while (accumulator >= h && state == RunState.RUNNING) {
            step(h)
            accumulator -= h
        }
    }

    fun step(h: Float) {
        if (state != RunState.RUNNING) return
        elapsed += h
        stats.seconds = elapsed
        if (invincibleTime > 0f) invincibleTime = (invincibleTime - h).coerceAtLeast(0f)

        // Velocidade: sobe continuamente com a distância.
        speed = curve.targetSpeedAt(distance)

        stats.distance += speed * h
        val terrainIndex = schedule.indexAt(distance)
        if (terrainIndex != lastTerrainIndex) {
            lastTerrainIndex = terrainIndex
            stats.farthestTerrainIndex = maxOf(stats.farthestTerrainIndex, terrainIndex)
            events.newTerrain = Terrain.forIndex(terrainIndex)
        }

        // Jogador.
        val currentTerrain = Terrain.forIndex(terrainIndex)
        player.update(h, tuning.laneChangeSeconds * currentTerrain.laneChangeFactor)
        if (player.changesStarted != lastChanges) {
            val diff = player.changesStarted - lastChanges
            lastChanges = player.changesStarted
            stats.laneChanges += diff
            events.laneChanges += diff
            noChangeStart = distance
        }
        stats.longestNoChange = maxOf(stats.longestNoChange, distance - noChangeStart)

        // Mundo rola.
        val rel = speed * (1f - tuning.trafficSpeedFraction) * h
        for (v in vehicles) v.z += rel
        for (r in rows) {
            r.far += rel
            r.near += rel
        }
        generator.advance(rel)
        val roadDz = speed * h
        for (c in cones) c.z += roadDz
        for (o in holes) o.z += roadDz

        updateSwerves(h)
        generator.fill(distance, vehicles, rows, cones, holes)
        vehicles.removeAll { it.farEdge > tuning.despawnZ }
        holes.removeAll { it.z - it.length / 2f > tuning.despawnZ }
        rows.removeAll { it.far > tuning.despawnZ }
        cones.removeAll { it.z > tuning.despawnZ || it.collected }

        checkVehicles()
        if (state != RunState.RUNNING) return
        checkHoles()
        if (state != RunState.RUNNING) return
        checkCones()
        updateWarnings(currentTerrain)

        stats.score = (distance * tuning.pointsPerMeter).toInt() + stats.nearMisses * tuning.nearMissBonus
    }

    /** Carros que trocam de faixa: seta piscando, depois o movimento lateral. */
    private fun updateSwerves(h: Float) {
        val front = tuning.playerZ - tuning.playerLength / 2f
        val rel = speed * (1f - tuning.trafficSpeedFraction)
        for (v in vehicles) {
            when (v.swerveState) {
                SwerveState.WAITING -> {
                    if ((front - v.nearEdge) / rel <= tuning.swerveWarnSeconds) {
                        v.swerveState = SwerveState.BLINKING
                        v.swerveTime = 0f
                    }
                }
                SwerveState.BLINKING -> {
                    v.swerveTime += h
                    if (v.swerveTime >= tuning.swerveBlinkSeconds) {
                        v.swerveState = SwerveState.MOVING
                        v.swerveTime = 0f
                        v.swerveFromX = v.x
                        v.lane = v.swerveTo
                        v.row?.let { row -> row.blockedMask = maskOf(row) }
                    }
                }
                SwerveState.MOVING -> {
                    v.swerveTime = (v.swerveTime + h / tuning.swerveMoveSeconds).coerceAtMost(1f)
                    val t = v.swerveTime * v.swerveTime * (3f - 2f * v.swerveTime)
                    v.x = v.swerveFromX + (tuning.laneX(v.lane) - v.swerveFromX) * t
                    if (v.swerveTime >= 1f) v.swerveState = SwerveState.DONE
                }
                else -> Unit
            }
        }
    }

    private fun maskOf(row: TrafficRow): Int {
        var m = 0
        for (v in vehicles) if (v.row === row) m = m or (1 shl v.lane)
        return m
    }

    private fun checkVehicles() {
        val hb = tuning.hitboxFactor
        val pz = tuning.playerZ
        val pHalfLen = tuning.playerLength / 2f
        val pBack = pz + pHalfLen
        val pFront = pz - pHalfLen
        for (v in vehicles) {
            val dx = abs(v.x - player.x)
            val fullOverlap = v.nearEdge > pFront && v.farEdge < pBack
            if (fullOverlap) {
                v.overlapping = true
                if (dx < v.minDx) v.minDx = dx
                val dz = abs(v.z - pz)
                val hitZ = (v.type.length + tuning.playerLength) * hb / 2f
                val hitX = (v.type.width + tuning.playerWidth) * hb / 2f
                if (dz < hitZ && dx < hitX && invincibleTime <= 0f) {
                    crash(CrashReason.VEHICLE)
                    return
                }
            }
            if (!v.passed && v.farEdge > pBack) {
                v.passed = true
                stats.overtakes++
                if (v.type.isTruck) stats.trucksPassed++
                if (v.minDx < tuning.nearMissDx) {
                    stats.nearMisses++
                    events.nearMisses++
                }
            }
        }
    }

    /** Cai quando o centro do carro entra no buraco (raspar a borda não conta). */
    private fun checkHoles() {
        if (invincibleTime > 0f) return
        for (o in holes) {
            if (abs(o.z - tuning.playerZ) < o.length / 2f && abs(o.x - player.x) < o.width / 2f - 0.15f) {
                crash(CrashReason.HOLE)
                return
            }
        }
    }

    private fun checkCones() {
        val reachZ = tuning.playerLength / 2f + 0.4f
        for (c in cones) {
            if (c.collected) continue
            if (abs(c.z - tuning.playerZ) < reachZ && abs(c.x - player.x) < 1.2f) {
                c.collected = true
                stats.cones++
                events.conesCollected++
            }
        }
    }

    /** z a partir do qual algo aparece através da neblina neste terreno. */
    fun visibleZ(terrain: Terrain = this.terrain): Float =
        tuning.playerZ - (tuning.playerZ - tuning.visibleZ) * terrain.visibilityFactor

    private fun updateWarnings(terrain: Terrain) {
        truckWarning.fill(false)
        val visible = visibleZ(terrain)
        for (v in vehicles) {
            if (v.type.isTruck && v.nearEdge < visible) truckWarning[v.lane] = true
        }
    }

    private fun crash(reason: CrashReason) {
        state = RunState.CRASHED
        crashReason = reason
        crashTime = 0f
        events.crashed = true
    }

    /** Continua depois de bater (anúncio premiado): limpa a área e dá invencibilidade. */
    fun revive(): Boolean {
        if (state != RunState.CRASHED) return false
        val pz = tuning.playerZ
        vehicles.removeAll { it.nearEdge > pz - 30f }
        rows.removeAll { it.near > pz - 30f }
        holes.removeAll { it.z + it.length / 2f > pz - 40f }
        invincibleTime = tuning.reviveInvincibleSeconds
        revivesUsed++
        crashTime = -1f
        crashReason = CrashReason.NONE
        state = RunState.RUNNING
        return true
    }
}
