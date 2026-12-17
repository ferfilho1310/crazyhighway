package com.games.crazyhighway.core.render

/**
 * Lista de polígonos já projetados na tela (em pixels), na ordem de desenho.
 * O app só percorre a lista e pinta; nenhum objeto é alocado por quadro.
 */
class DrawList(initialCapacity: Int = 2048) {
    var capacity = initialCapacity
        private set
    var points = FloatArray(capacity * MAX_POINTS * 2)
        private set
    var counts = IntArray(capacity)
        private set
    var colors = IntArray(capacity)
        private set
    var size = 0
        private set

    /** Cor do céu/neblina (fundo da tela). */
    var backgroundColor: Int = 0xFF000000.toInt()

    private var open = -1

    fun clear() {
        size = 0
        open = -1
    }

    fun begin(color: Int) {
        if (size >= capacity) grow()
        open = size
        counts[open] = 0
        colors[open] = color
    }

    fun point(x: Float, y: Float) {
        val i = open
        if (i < 0) return
        val n = counts[i]
        if (n >= MAX_POINTS) return
        val base = (i * MAX_POINTS + n) * 2
        points[base] = x
        points[base + 1] = y
        counts[i] = n + 1
    }

    /** Descarta o polígono aberto (algum ponto ficou atrás da câmera). */
    fun clearOpen() {
        open = -1
    }

    fun end() {
        if (open >= 0 && counts[open] >= 3) size++
        open = -1
    }

    fun pointX(poly: Int, k: Int): Float = points[(poly * MAX_POINTS + k) * 2]
    fun pointY(poly: Int, k: Int): Float = points[(poly * MAX_POINTS + k) * 2 + 1]

    private fun grow() {
        val newCap = capacity * 2
        points = points.copyOf(newCap * MAX_POINTS * 2)
        counts = counts.copyOf(newCap)
        colors = colors.copyOf(newCap)
        capacity = newCap
    }

    companion object {
        const val MAX_POINTS = 8
    }
}

/** Utilidades de cor ARGB em Int. */
object Colors {
    fun a(c: Int) = (c ushr 24) and 0xFF
    fun r(c: Int) = (c shr 16) and 0xFF
    fun g(c: Int) = (c shr 8) and 0xFF
    fun b(c: Int) = c and 0xFF

    fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a.coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun shade(c: Int, k: Float): Int =
        argb(a(c), (r(c) * k).toInt(), (g(c) * k).toInt(), (b(c) * k).toInt())

    fun mix(c1: Int, c2: Int, t: Float): Int {
        val u = t.coerceIn(0f, 1f)
        return argb(
            (a(c1) + (a(c2) - a(c1)) * u).toInt(),
            (r(c1) + (r(c2) - r(c1)) * u).toInt(),
            (g(c1) + (g(c2) - g(c1)) * u).toInt(),
            (b(c1) + (b(c2) - b(c1)) * u).toInt(),
        )
    }

    /** Mistura só o RGB, mantendo o alfa de [c1]. */
    fun mixRgb(c1: Int, c2: Int, t: Float): Int = (mix(c1, c2, t) and 0x00FFFFFF) or (c1 and 0xFF000000.toInt())

    fun withAlpha(c: Int, alpha: Int): Int = (c and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
