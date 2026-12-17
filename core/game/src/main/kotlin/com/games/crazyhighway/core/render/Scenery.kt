package com.games.crazyhighway.core.render

import com.games.crazyhighway.core.Terrain
import kotlin.math.cos
import kotlin.math.sin

/** Decoração da beira da pista, sorteada de forma determinística por posição. */
object Scenery {
    const val NONE = 0
    const val PALM = 1
    const val UMBRELLA = 2
    const val BUILDING = 3
    const val TREE = 4
    const val TRAFFIC_LIGHT = 5
    const val CACTUS = 6
    const val ROCK = 7
    const val DESERT_SIGN = 8
    const val PINE = 9
    const val SNOW_MOUND = 10
    const val BUSH = 11
    const val LAMP = 12
    const val WELCOME_SIGN = 13

    fun hash(i: Int, salt: Int): Int {
        var h = i * 0x27d4eb2d + salt * 0x165667b1
        h = h xor (h ushr 15)
        h *= 0x2c1b3c6d
        h = h xor (h ushr 12)
        h *= 0x297a2d39
        h = h xor (h ushr 15)
        return h and 0x7fffffff
    }

    /** Decoração de um ponto (slot) da beira da pista. */
    fun kindFor(terrain: Terrain, slot: Int, side: Int): Int {
        val r = hash(slot, side + 7) % 100
        return when (terrain) {
            Terrain.BEACH -> when {
                r < 55 -> PALM
                r < 75 -> UMBRELLA
                else -> NONE
            }
            Terrain.CITY -> when {
                r < 55 -> BUILDING
                r < 85 -> TREE
                else -> NONE
            }
            Terrain.DESERT -> when {
                r < 40 -> CACTUS
                r < 65 -> ROCK
                r < 72 -> DESERT_SIGN
                else -> NONE
            }
            Terrain.SNOW -> when {
                r < 60 -> PINE
                r < 80 -> SNOW_MOUND
                else -> NONE
            }
            Terrain.NIGHT -> when {
                r < 45 -> BUSH
                r < 60 -> PALM
                else -> NONE
            }
        }
    }

    /** Terrenos com postes de iluminação na calçada. */
    fun hasLamps(terrain: Terrain): Boolean =
        terrain == Terrain.BEACH || terrain == Terrain.CITY || terrain == Terrain.NIGHT

    private val lx = FloatArray(3)
    private val ly = FloatArray(3)
    private val lz = FloatArray(3)

    fun draw(p: Painter, kind: Int, x: Float, z: Float, seed: Int, night: Boolean, time: Float) {
        val side = if (x < 0f) -1f else 1f
        when (kind) {
            PALM -> palm(p, x, z, seed)
            UMBRELLA -> umbrella(p, x, z, seed)
            BUILDING -> building(p, x, z, seed, night)
            TREE -> tree(p, x, z, seed)
            TRAFFIC_LIGHT -> trafficLight(p, x, z, time)
            CACTUS -> cactus(p, x, z, seed)
            ROCK -> rock(p, x, z, seed)
            DESERT_SIGN -> desertSign(p, x, z)
            PINE -> pine(p, x, z, seed)
            SNOW_MOUND -> snowMound(p, x, z, seed)
            BUSH -> bush(p, x, z, seed)
            LAMP -> lamp(p, x, z, side, night)
            WELCOME_SIGN -> welcomeSign(p, x, z, seed)
        }
    }

    private fun palm(p: Painter, x: Float, z: Float, seed: Int) {
        val h = 3.2f + (seed % 5) * 0.15f
        p.shadow(x + 1.2f, z + 0.5f, 2.4f, 1.6f, 0.3f, alpha = 40)
        p.box(x, 0f, z, 0.35f, h, 0.35f, 0xFF8A5A2B.toInt())
        val rot = (seed % 7) * 0.3f
        for (k in 0 until 5) {
            val a = k * (Math.PI.toFloat() * 2f / 5f) + rot
            val ex = cos(a) * 2.2f
            val ez = sin(a) * 2.2f
            val nx = -sin(a) * 0.38f
            val nz = cos(a) * 0.38f
            lx[0] = x + nx; ly[0] = h + 0.05f; lz[0] = z + nz
            lx[1] = x + ex; ly[1] = h - 0.55f; lz[1] = z + ez
            lx[2] = x - nx; ly[2] = h + 0.05f; lz[2] = z - nz
            val leaf = if (k % 2 == 0) 0xFF74C94C.toInt() else 0xFF5FAE3C.toInt()
            p.polygon(lx, ly, lz, 3, p.lit(leaf, z))
        }
    }

    private fun umbrella(p: Painter, x: Float, z: Float, seed: Int) {
        val colors = intArrayOf(0xFFE24B4A.toInt(), 0xFF378ADD.toInt(), 0xFFF2D04A.toInt(), 0xFF5DCAA5.toInt())
        val c = colors[seed % colors.size]
        p.shadow(x + 0.8f, z + 0.3f, 2.2f, 2.2f, 0.3f, alpha = 40)
        p.box(x, 0f, z, 0.1f, 2.2f, 0.1f, 0xFFEDEDED.toInt())
        p.pyramid(x, 1.95f, z, 2.4f, 0.6f, c)
        p.box(x + 1.1f, 0f, z + 0.4f, 0.8f, 0.12f, 1.8f, 0xFFF4F1E8.toInt())
    }

    private fun building(p: Painter, x: Float, z: Float, seed: Int, night: Boolean) {
        val colors = intArrayOf(0xFFD9C7A7.toInt(), 0xFFB7C4D1.toInt(), 0xFFE0B49A.toInt(), 0xFFC9D3C0.toInt(), 0xFFEDE6DA.toInt())
        val c = colors[seed % colors.size]
        val h = 5f + (seed % 4) * 2.2f
        val w = 5f
        val d = 6.5f
        val bx = x + (if (x < 0) -1.5f else 1.5f)
        p.box(bx, 0f, z, w, h, d, c)
        // faixas de janelas
        val window = if (night) 0xFFF6D77A.toInt() else 0xFF3F5568.toInt()
        var y = 1.2f
        while (y < h - 0.8f) {
            p.box(bx, y, z, w + 0.04f, 0.7f, d * 0.86f, window, emissive = night, top = false)
            y += 1.8f
        }
        p.box(bx, h, z, w * 0.9f, 0.3f, d * 0.9f, Colors.shade(c, 0.85f))
    }

    private fun tree(p: Painter, x: Float, z: Float, seed: Int) {
        p.shadow(x + 0.8f, z + 0.4f, 1.8f, 1.8f, 0.6f, alpha = 45)
        p.box(x, 0f, z, 0.3f, 1.4f, 0.3f, 0xFF7A5230.toInt())
        val green = if (seed % 2 == 0) 0xFF4E9A35.toInt() else 0xFF5FAE3C.toInt()
        p.box(x, 1.3f, z, 1.8f, 1.5f, 1.8f, green)
    }

    private fun trafficLight(p: Painter, x: Float, z: Float, time: Float) {
        p.box(x, 0f, z, 0.16f, 3.4f, 0.16f, 0xFF4A4F55.toInt())
        p.box(x, 3.0f, z, 0.45f, 1.1f, 0.35f, 0xFF2C2C2C.toInt())
        val green = ((time / 3f).toInt() % 2) == 0
        p.box(x, 3.1f, z + 0.18f, 0.25f, 0.25f, 0.04f, if (green) 0xFF2FD15A.toInt() else 0xFF2C2C2C.toInt(), emissive = true)
        p.box(x, 3.65f, z + 0.18f, 0.25f, 0.25f, 0.04f, if (!green) 0xFFFF3B30.toInt() else 0xFF2C2C2C.toInt(), emissive = true)
    }

    private fun cactus(p: Painter, x: Float, z: Float, seed: Int) {
        val g = 0xFF4E8F3A.toInt()
        val h = 2.2f + (seed % 3) * 0.4f
        p.shadow(x + 0.7f, z + 0.3f, 0.5f, 0.5f, h * 0.6f, alpha = 45)
        p.box(x, 0f, z, 0.45f, h, 0.45f, g)
        p.box(x - 0.45f, 0.9f, z, 0.5f, 0.3f, 0.32f, g)
        p.box(x - 0.6f, 0.9f, z, 0.3f, 1.0f, 0.3f, g)
        p.box(x + 0.45f, 1.3f, z, 0.5f, 0.3f, 0.32f, g)
        p.box(x + 0.6f, 1.3f, z, 0.3f, 0.8f, 0.3f, g)
    }

    private fun rock(p: Painter, x: Float, z: Float, seed: Int) {
        val c = if (seed % 2 == 0) 0xFFB0764A.toInt() else 0xFF9C6A43.toInt()
        p.shadow(x + 0.4f, z + 0.2f, 1.6f, 1.2f, 0.6f, alpha = 45)
        p.box(x, 0f, z, 1.6f, 0.7f, 1.2f, c, yaw = (seed % 5) * 0.3f)
        p.box(x + 0.2f, 0.6f, z, 0.9f, 0.35f, 0.8f, Colors.shade(c, 1.1f), yaw = (seed % 3) * 0.4f)
    }

    private fun desertSign(p: Painter, x: Float, z: Float) {
        p.box(x - 0.6f, 0f, z, 0.12f, 1.8f, 0.12f, 0xFF7A5230.toInt())
        p.box(x + 0.6f, 0f, z, 0.12f, 1.8f, 0.12f, 0xFF7A5230.toInt())
        p.box(x, 1.4f, z, 1.8f, 0.8f, 0.1f, 0xFFF2C230.toInt())
    }

    private fun pine(p: Painter, x: Float, z: Float, seed: Int) {
        val g = if (seed % 2 == 0) 0xFF2F6B45.toInt() else 0xFF3A7A50.toInt()
        val s = 1f + (seed % 3) * 0.15f
        p.shadow(x + 1f, z + 0.4f, 2.0f * s, 1.6f * s, 0.6f, alpha = 40)
        p.box(x, 0f, z, 0.3f, 0.8f, 0.3f, 0xFF6B4A2E.toInt())
        p.pyramid(x, 0.6f, z, 2.4f * s, 1.6f * s, g)
        p.pyramid(x, 1.5f * s, z, 1.9f * s, 1.4f * s, g)
        p.pyramid(x, 2.3f * s, z, 1.3f * s, 1.2f * s, 0xFFEFF4F8.toInt())
    }

    private fun snowMound(p: Painter, x: Float, z: Float, seed: Int) {
        p.box(x, 0f, z, 1.8f, 0.45f, 1.4f, 0xFFFFFFFF.toInt(), yaw = (seed % 4) * 0.4f)
        p.box(x, 0.4f, z, 1.0f, 0.3f, 0.8f, 0xFFF4F8FC.toInt(), yaw = (seed % 3) * 0.5f)
    }

    private fun bush(p: Painter, x: Float, z: Float, seed: Int) {
        val g = if (seed % 2 == 0) 0xFF3E7A3A.toInt() else 0xFF4B8A44.toInt()
        p.box(x, 0f, z, 1.4f, 0.8f, 1.2f, g)
        p.box(x + 0.4f, 0.4f, z + 0.1f, 0.8f, 0.6f, 0.7f, Colors.shade(g, 1.1f))
    }

    private fun lamp(p: Painter, x: Float, z: Float, side: Float, night: Boolean) {
        p.box(x, 0f, z, 0.18f, 3.6f, 0.18f, 0xFFB8C4CC.toInt())
        val armX = x - side * 0.6f
        p.box(armX, 3.55f, z, 1.4f, 0.15f, 0.3f, 0xFFB8C4CC.toInt())
        val headX = x - side * 1.2f
        p.box(headX, 3.4f, z, 0.5f, 0.15f, 0.3f, if (night) 0xFFFFF1B8.toInt() else 0xFFE6EEF2.toInt(), emissive = night)
    }

    /** Placa verde de rodovia anunciando o terreno (o texto aparece no HUD). */
    private fun welcomeSign(p: Painter, x: Float, z: Float, seed: Int) {
        val post = 0xFF8C959E.toInt()
        p.box(x - 1.4f, 0f, z, 0.18f, 3.4f, 0.18f, post)
        p.box(x + 1.4f, 0f, z, 0.18f, 3.4f, 0.18f, post)
        p.box(x, 2.2f, z, 3.6f, 1.6f, 0.14f, 0xFFF4F4F4.toInt())
        p.box(x, 2.3f, z + 0.02f, 3.3f, 1.4f, 0.14f, 0xFF1F7A3A.toInt())
        // "texto" simbólico: três faixas brancas
        p.box(x, 3.25f, z + 0.05f, 2.4f, 0.16f, 0.12f, 0xFFF4F4F4.toInt())
        p.box(x - 0.3f, 2.9f, z + 0.05f, 1.8f, 0.14f, 0.12f, 0xFFF4F4F4.toInt())
        p.box(x + 0.2f, 2.58f, z + 0.05f, 2.2f, 0.14f, 0.12f, 0xFFF4F4F4.toInt())
    }
}
