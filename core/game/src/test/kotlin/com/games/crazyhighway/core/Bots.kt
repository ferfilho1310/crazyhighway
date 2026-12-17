package com.games.crazyhighway.core

import kotlin.math.abs
import kotlin.random.Random

/** Segue o corredor livre de cada fileira: se o gerador for justo, nunca bate. */
class PerfectBot {
    fun act(sim: Simulation) {
        val t = sim.tuning
        val back = t.playerZ + t.playerLength / 2f
        var row: TrafficRow? = null
        for (r in sim.rows) if (r.far < back && (row == null || r.far > row.far)) row = r
        val target = row?.corridorLane ?: return
        val lane = sim.player.lane
        if (!sim.player.isChanging && target != lane) sim.press(if (target > lane) 1 else -1)
    }
}

/**
 * Jogador casual simulado: só olha a própria faixa, reage com atraso,
 * às vezes demora a perceber e às vezes escolhe mal.
 */
class CasualBot(
    seed: Long,
    private val reaction: Float = 0.40f,
    private val mistakeRate: Float = 0.05f,
    private val lapseRate: Float = 0.08f,
) {
    private val rng = Random(seed)
    private var pendingDir = 0
    private var pendingAt = 0f
    private var nextLook = 0f
    private var threat: Any? = null
    private var threatNotice = 0f

    fun act(sim: Simulation) {
        val now = sim.elapsed
        if (pendingDir != 0 && now >= pendingAt) {
            sim.press(pendingDir)
            pendingDir = 0
            nextLook = now + 0.25f
            return
        }
        if (pendingDir != 0 || now < nextLook || sim.player.isChanging) return
        nextLook = now + 0.05f
        val lane = sim.player.lane
        val current = nearestThreat(sim, lane) ?: return
        if (current !== threat) {
            threat = current
            // Às vezes o jogador se distrai e só percebe muito em cima.
            threatNotice = if (rng.nextFloat() < lapseRate) 0.45f + rng.nextFloat() * 0.3f
            else 0.8f + rng.nextFloat() * 0.6f
        }
        if (timeToContact(sim, lane) > threatNotice) return
        // Escolhe a faixa vizinha com mais espaço.
        val options = listOf(lane - 1, lane + 1).filter { it in 0 until sim.tuning.laneCount }
        var best = options.maxByOrNull { timeToContact(sim, it) } ?: return
        if (rng.nextFloat() < mistakeRate) {
            best = options[rng.nextInt(options.size)]
        }
        pendingDir = if (best > lane) 1 else -1
        pendingAt = now + reaction * (0.7f + rng.nextFloat() * 0.6f)
    }

    /** Veículo ou buraco mais próximo à frente, na faixa. */
    private fun nearestThreat(sim: Simulation, lane: Int): Any? {
        val t = sim.tuning
        val back = t.playerZ + t.playerLength / 2f
        val front = t.playerZ - t.playerLength / 2f
        val rel = sim.speed * (1f - t.trafficSpeedFraction)
        var best: Any? = null
        var bestT = Float.MAX_VALUE
        for (v in sim.vehicles) {
            if (v.lane != lane || v.farEdge > back) continue
            val tt = (front - v.nearEdge) / rel
            if (tt < bestT) { bestT = tt; best = v }
        }
        for (o in sim.holes) {
            if (o.lane != lane || o.z - o.length / 2f > back) continue
            val tt = (front - (o.z + o.length / 2f)) / sim.speed
            if (tt < bestT) { bestT = tt; best = o }
        }
        return best
    }

    private fun timeToContact(sim: Simulation, lane: Int): Float {
        val t = sim.tuning
        val front = t.playerZ - t.playerLength / 2f
        val back = t.playerZ + t.playerLength / 2f
        val rel = sim.speed * (1f - t.trafficSpeedFraction)
        var best = Float.MAX_VALUE
        for (v in sim.vehicles) {
            if (v.lane != lane) continue
            if (v.farEdge > back) continue
            if (v.nearEdge >= front) return 0f
            val tt = (front - v.nearEdge) / rel
            if (tt < best) best = tt
        }
        for (o in sim.holes) {
            if (o.lane != lane || o.z - o.length / 2f > back) continue
            if (o.z + o.length / 2f >= front) return 0f
            val tt = (front - (o.z + o.length / 2f)) / sim.speed
            if (tt < best) best = tt
        }
        return best
    }
}

fun runBot(seed: Long, maxDistance: Float, tuning: GameTuning = GameTuning(), bot: (Simulation) -> Unit): Simulation {
    val sim = Simulation(tuning, seed)
    while (sim.state == RunState.RUNNING && sim.distance < maxDistance) {
        bot(sim)
        sim.step(tuning.fixedStep)
    }
    return sim
}

fun approx(a: Float, b: Float, eps: Float = 1e-3f) = abs(a - b) < eps
