package com.games.crazyhighway.core

/** Carro do jogador: só troca de faixa para a esquerda (-1) ou para a direita (+1). */
class Player(private val tuning: GameTuning) {
    /** Faixa de destino (ou atual, quando parado). */
    var lane: Int = tuning.laneCount / 2
        private set
    var fromLane: Int = lane
        private set
    /** 0..1 durante a troca de faixa. */
    var progress: Float = 1f
        private set
    val isChanging: Boolean get() = progress < 1f

    /** Até um comando guardado enquanto a troca atual não termina. */
    var queued: Int = 0
        private set

    var x: Float = tuning.laneX(lane)
        private set

    /** Quantas trocas de faixa começaram (para estatísticas). */
    var changesStarted: Int = 0
        private set

    fun reset(startLane: Int = tuning.laneCount / 2) {
        lane = startLane
        fromLane = startLane
        progress = 1f
        queued = 0
        x = tuning.laneX(lane)
        changesStarted = 0
    }

    /** Toque/deslize. [direction] é -1 (esquerda) ou +1 (direita). */
    fun press(direction: Int) {
        val dir = direction.coerceIn(-1, 1)
        if (dir == 0) return
        if (isChanging) {
            queued = dir
        } else {
            start(dir)
        }
    }

    private fun start(dir: Int) {
        val target = lane + dir
        if (target < 0 || target >= tuning.laneCount) return
        fromLane = lane
        lane = target
        progress = 0f
        changesStarted++
    }

    fun update(dt: Float, changeSeconds: Float) {
        if (isChanging) {
            progress = (progress + dt / changeSeconds).coerceAtMost(1f)
            if (!isChanging && queued != 0) {
                val q = queued
                queued = 0
                start(q)
            }
        }
        val t = progress * progress * (3f - 2f * progress)
        val from = tuning.laneX(fromLane)
        x = from + (tuning.laneX(lane) - from) * t
    }

    /** Inclinação visual (radianos) durante a troca. */
    val tilt: Float
        get() = if (!isChanging) 0f else (x - tuning.laneX(lane)) * 0.08f
}
