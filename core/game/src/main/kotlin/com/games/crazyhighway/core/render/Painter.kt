package com.games.crazyhighway.core.render

import kotlin.math.cos
import kotlin.math.sin

/**
 * Desenha primitivas do mundo (caixas, pirâmides, polígonos no chão) já com
 * sombreado por face, luz do terreno e neblina, gravando na [DrawList].
 */
class Painter(
    private val projector: Projector,
    private val list: DrawList,
) {
    var fogColor: Int = 0xFFEFD9A7.toInt()
    /** Profundidade (metros à frente do jogador) onde a neblina começa e onde cobre tudo. */
    var fogStart = 28f
    var fogEnd = 68f
    /** Multiplicador de luz dos objetos (noite < 1). */
    var light = 1f
    /** z de referência para medir a profundidade da neblina. */
    var fogOriginZ = 6f

    private var pivotOn = false
    private var pivotX = 0f
    private var pivotZ = 0f
    private var pivotYaw = 0f
    private var pc = 1f
    private var ps = 0f
    private var pivotScale = 1f

    /** Gira tudo o que for desenhado em seguida em torno de (x, z) (carro inclinando ou girando na vitrine). */
    fun setPivot(x: Float, z: Float, yaw: Float, scale: Float = 1f) {
        pivotOn = yaw != 0f || scale != 1f
        pivotScale = scale
        pivotX = x
        pivotZ = z
        pivotYaw = yaw
        pc = cos(yaw)
        ps = sin(yaw)
    }

    fun clearPivot() {
        pivotOn = false
        pivotYaw = 0f
        pivotScale = 1f
    }

    private val cx = FloatArray(8)
    private val cy = FloatArray(8)
    private val cz = FloatArray(8)
    private val px = FloatArray(8)
    private val py = FloatArray(8)

    fun fogAmount(z: Float): Float {
        val depth = fogOriginZ - z
        if (depth <= fogStart) return 0f
        if (depth >= fogEnd) return 1f
        val t = (depth - fogStart) / (fogEnd - fogStart)
        return t * t * (3f - 2f * t)
    }

    /** Cor final de um objeto em [z] (luz + neblina). */
    fun lit(color: Int, z: Float, k: Float = 1f): Int {
        val shaded = Colors.shade(color, k * light)
        return Colors.mixRgb(shaded, fogColor, fogAmount(z))
    }

    /** Cor de algo que emite luz (não escurece à noite). */
    fun glow(color: Int, z: Float): Int = Colors.mixRgb(color, fogColor, fogAmount(z))

    /**
     * Caixa com base em y0, centrada em (x, z), largura [w] (x), altura [h] (y),
     * comprimento [d] (z), girada [yaw] radianos em torno do eixo vertical.
     */
    fun box(
        x: Float, y0: Float, z: Float,
        w: Float, h: Float, d: Float,
        color: Int, yaw: Float = 0f, emissive: Boolean = false,
        /** false para faixas decorativas que "abraçam" outra caixa (o topo ficaria por cima dela). */
        top: Boolean = true,
    ) {
        var x = x
        var z = z
        var y0 = y0
        var w = w
        var h = h
        var d = d
        if (pivotOn) {
            val k = pivotScale
            val dx = (x - pivotX) * k
            val dz = (z - pivotZ) * k
            x = pivotX + dx * pc + dz * ps
            z = pivotZ - dx * ps + dz * pc
            y0 *= k
            w *= k
            h *= k
            d *= k
        }
        val angle = yaw + pivotYaw
        val c = cos(angle)
        val s = sin(angle)
        val hw = w / 2f
        val hd = d / 2f
        for (i in 0 until 8) {
            val lx = if (i and 1 == 0) -hw else hw
            val ly = if (i and 2 == 0) 0f else h
            val lz = if (i and 4 == 0) -hd else hd
            cx[i] = x + lx * c + lz * s
            cy[i] = y0 + ly
            cz[i] = z - lx * s + lz * c
            if (!projector.project(cx[i], cy[i], cz[i])) return
            px[i] = projector.outX
            py[i] = projector.outY
        }
        val fog = fogAmount(z)
        if (top) face(2, 3, 7, 6, 0f, 1f, 0f, color, fog, emissive)
        // +x e -x
        face(1, 3, 7, 5, c, 0f, -s, color, fog, emissive)
        face(0, 2, 6, 4, -c, 0f, s, color, fog, emissive)
        // +z (traseira, voltada para a câmera) e -z
        face(4, 5, 7, 6, s, 0f, c, color, fog, emissive)
        face(0, 1, 3, 2, -s, 0f, -c, color, fog, emissive)
    }

    private fun face(a: Int, b: Int, cc: Int, d: Int, nx: Float, ny: Float, nz: Float, color: Int, fog: Float, emissive: Boolean) {
        val mx = (cx[a] + cx[cc]) / 2f
        val my = (cy[a] + cy[cc]) / 2f
        val mz = (cz[a] + cz[cc]) / 2f
        val vx = projector.camX - mx
        val vy = projector.camY - my
        val vz = projector.camZ - mz
        if (nx * vx + ny * vy + nz * vz <= 0f) return
        val k = 0.62f + 0.46f * maxOf(ny, 0f) + 0.18f * maxOf(nx, 0f) + 0.10f * maxOf(-nx, 0f)
        val base = if (emissive) Colors.shade(color, 0.85f + 0.15f * k) else Colors.shade(color, k * light)
        list.begin(Colors.mixRgb(base, fogColor, fog))
        list.point(px[a], py[a])
        list.point(px[b], py[b])
        list.point(px[cc], py[cc])
        list.point(px[d], py[d])
        list.end()
    }

    /** Pirâmide de base quadrada (cone de trânsito, copa de pinheiro). */
    fun pyramid(x: Float, y0: Float, z: Float, base: Float, h: Float, color: Int, yaw: Float = 0f) {
        val c = cos(yaw)
        val s = sin(yaw)
        val hb = base / 2f
        for (i in 0 until 4) {
            val lx = if (i == 0 || i == 3) -hb else hb
            val lz = if (i < 2) -hb else hb
            cx[i] = x + lx * c + lz * s
            cy[i] = y0
            cz[i] = z - lx * s + lz * c
            if (!projector.project(cx[i], cy[i], cz[i])) return
            px[i] = projector.outX
            py[i] = projector.outY
        }
        cx[4] = x; cy[4] = y0 + h; cz[4] = z
        if (!projector.project(cx[4], cy[4], cz[4])) return
        px[4] = projector.outX
        py[4] = projector.outY
        val fog = fogAmount(z)
        for (i in 0 until 4) {
            val j = (i + 1) % 4
            // normal aproximada: do centro da base para o meio da aresta, inclinada para cima
            val ex = (cx[i] + cx[j]) / 2f - x
            val ez = (cz[i] + cz[j]) / 2f - z
            val len = kotlin.math.sqrt(ex * ex + ez * ez).coerceAtLeast(1e-4f)
            val nx = ex / len * 0.8f
            val nz = ez / len * 0.8f
            val ny = 0.6f * (hb / h).coerceAtMost(1f) + 0.2f
            val vx = projector.camX - (cx[i] + cx[j] + cx[4]) / 3f
            val vy = projector.camY - (cy[i] + cy[j] + cy[4]) / 3f
            val vz = projector.camZ - (cz[i] + cz[j] + cz[4]) / 3f
            if (nx * vx + ny * vy + nz * vz <= 0f) continue
            val k = 0.62f + 0.46f * ny + 0.18f * maxOf(nx, 0f) + 0.10f * maxOf(-nx, 0f)
            list.begin(Colors.mixRgb(Colors.shade(color, k * light), fogColor, fog))
            list.point(px[i], py[i])
            list.point(px[j], py[j])
            list.point(px[4], py[4])
            list.end()
        }
    }

    /** Retângulo plano no chão (y fixo), sem sombreado de face. */
    fun flat(x0: Float, z0: Float, x1: Float, z1: Float, y: Float, color: Int) {
        if (!projector.project(x0, y, z0)) return
        val ax = projector.outX; val ay = projector.outY
        if (!projector.project(x1, y, z0)) return
        val bx = projector.outX; val by = projector.outY
        if (!projector.project(x1, y, z1)) return
        val ccx = projector.outX; val ccy = projector.outY
        if (!projector.project(x0, y, z1)) return
        list.begin(color)
        list.point(ax, ay)
        list.point(bx, by)
        list.point(ccx, ccy)
        list.point(projector.outX, projector.outY)
        list.end()
    }

    /** Polígono do mundo com cor já calculada (até 8 pontos: xs, ys, zs). */
    fun polygon(xs: FloatArray, ys: FloatArray, zs: FloatArray, n: Int, color: Int) {
        list.begin(color)
        for (i in 0 until n) {
            if (!projector.project(xs[i], ys[i], zs[i])) {
                list.clearOpen()
                return
            }
            list.point(projector.outX, projector.outY)
        }
        list.end()
    }

    private val sx = FloatArray(6)
    private val sy = FloatArray(6)
    private val sz = FloatArray(6)

    /** Sombra pintada no chão, deslocada na direção da luz (vem da esquerda, à frente). */
    fun shadow(x: Float, z: Float, w: Float, d: Float, h: Float, alpha: Int = 60) {
        val dx = h * 0.55f
        val dz = h * 0.2f
        val x0 = x - w / 2f
        val x1 = x + w / 2f
        val z0 = z - d / 2f
        val z1 = z + d / 2f
        sx[0] = x0; sz[0] = z0
        sx[1] = x1; sz[1] = z0
        sx[2] = x1 + dx; sz[2] = z0 + dz
        sx[3] = x1 + dx; sz[3] = z1 + dz
        sx[4] = x0 + dx; sz[4] = z1 + dz
        sx[5] = x0; sz[5] = z1
        for (i in 0 until 6) sy[i] = 0.02f
        val shadowColor = Colors.withAlpha(0xFF281E0A.toInt(), (alpha * (1f - fogAmount(z))).toInt())
        polygon(sx, sy, sz, 6, shadowColor)
    }
}
