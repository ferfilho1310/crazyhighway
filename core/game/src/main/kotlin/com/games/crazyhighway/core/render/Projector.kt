package com.games.crazyhighway.core.render

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Câmera em perspectiva, alta e atrás do carro, olhando para a pista.
 * Converte um ponto do mundo (x, y, z) em pixels.
 */
class Projector {
    var width = 1f
        private set
    var height = 1f
        private set

    var camX = 0f
    var camY = 15f
    var camZ = 12f
    var lookY = 0f
    var lookZ = -7f
    /** Campo de visão vertical (graus). */
    var fovDegrees = 48f
    /** Meia abertura horizontal mínima (tangente), para celulares estreitos. */
    var minHalfWidthTan = 0.246f

    private var ca = 1f
    private var sa = 0f
    var focal = 1f
        private set

    var outX = 0f
        private set
    var outY = 0f
        private set
    /** Profundidade do último ponto projetado (distância à frente da câmera). */
    var outDepth = 0f
        private set

    fun setup(width: Float, height: Float) {
        this.width = width
        this.height = height
        val pitch = atan2((camY - lookY).toDouble(), (camZ - lookZ).toDouble())
        ca = cos(pitch).toFloat()
        sa = sin(pitch).toFloat()
        val byHeight = (height / 2f) / tan(Math.toRadians(fovDegrees / 2.0)).toFloat()
        val byWidth = (width / 2f) / minHalfWidthTan
        focal = minOf(byHeight, byWidth)
    }

    /** Projeta; devolve false se o ponto está atrás da câmera. Resultado em [outX], [outY]. */
    fun project(x: Float, y: Float, z: Float): Boolean {
        val rx = x - camX
        val ry = y - camY
        val rz = z - camZ
        val cy = ry * ca - rz * sa
        val cz = -ry * sa - rz * ca
        if (cz < 0.5f) return false
        outDepth = cz
        outX = width / 2f + rx * focal / cz
        outY = height / 2f - cy * focal / cz
        return true
    }
}
