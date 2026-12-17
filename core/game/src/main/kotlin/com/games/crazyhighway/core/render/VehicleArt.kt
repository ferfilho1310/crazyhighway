package com.games.crazyhighway.core.render

import com.games.crazyhighway.core.CarModel
import com.games.crazyhighway.core.CarShape
import com.games.crazyhighway.core.VehicleType

/**
 * Monta cada veículo com caixas. A frente do veículo aponta para -z (para longe
 * da câmera); a traseira (+z) é a face que o jogador mais vê.
 */
object VehicleArt {
    private const val GLASS = 0xFF2B3A4A.toInt()
    private const val TIRE = 0xFF1A1A1A.toInt()
    private const val TAIL = 0xFFE0352B.toInt()
    private const val CHASSIS = 0xFF3A3A3A.toInt()
    private const val CAB_WINDOW = 0xFF24323F.toInt()

    private val TRAILER_COLORS = intArrayOf(
        0xFFF1F1F1.toInt(), 0xFFB9C1CB.toInt(), 0xFFC8453C.toInt(), 0xFF2F6FB8.toInt(), 0xFF3E8E4A.toInt(),
    )
    private val MINI_CAR_COLORS = intArrayOf(
        0xFFE24B4A.toInt(), 0xFF378ADD.toInt(), 0xFFEDEDED.toInt(), 0xFF2C2C2C.toInt(), 0xFFF2D04A.toInt(), 0xFF5DCAA5.toInt(),
    )

    fun drawTraffic(
        p: Painter, type: VehicleType, x: Float, z: Float, color: Int, variant: Int, night: Boolean, time: Float,
        /** Lado da troca de faixa em andamento: -1 esquerda, +1 direita, 0 nenhuma. */
        signal: Int = 0,
        /** 0..1 do movimento de troca de faixa (inclina o carro). */
        swerve: Float = 0f,
    ) {
        p.shadow(x, z, type.width, type.length, type.height)
        val yaw = if (swerve > 0f) -signal * 0.2f * kotlin.math.sin(Math.PI.toFloat() * swerve) else 0f
        p.setPivot(x, z, yaw)
        drawTrafficBody(p, type, x, z, color, variant, night)
        p.clearPivot()
    }

    private fun drawTrafficBody(p: Painter, type: VehicleType, x: Float, z: Float, color: Int, variant: Int, night: Boolean) {
        when (type) {
            VehicleType.CAR -> sedan(p, x, z, type.width, type.length, color, night, cabinScale = 0.5f)
            VehicleType.PICKUP -> pickup(p, x, z, type.width, type.length, color, night)
            VehicleType.BUS -> bus(p, x, z, type.width, type.length, color, night)
            VehicleType.TRUCK_BOX -> truckBox(p, x, z, type, color, TRAILER_COLORS[variant % TRAILER_COLORS.size], night)
            VehicleType.TRUCK_TANK -> truckTank(p, x, z, type, color, night)
            VehicleType.CAR_CARRIER -> carCarrier(p, x, z, type, color, variant, night)
            VehicleType.BITRAIN -> bitrain(p, x, z, type, color, TRAILER_COLORS[variant % TRAILER_COLORS.size], night)
        }
    }

    /** Carro do jogador, conforme o modelo escolhido na garagem. */
    fun drawPlayer(
        p: Painter, car: CarModel, x: Float, z: Float, yaw: Float, night: Boolean, time: Float,
        withShadow: Boolean = true,
        /** Encolhe o carro (caindo num buraco). */
        scale: Float = 1f,
    ) {
        val w = 1.7f
        val len = 3.2f
        if (withShadow && scale >= 1f) p.shadow(x, z, w, len, 1.4f)
        p.setPivot(x, z, yaw, scale)
        drawPlayerShape(p, car, x, z, 0f, w, len, night, time)
        p.clearPivot()
    }

    private fun drawPlayerShape(p: Painter, car: CarModel, x: Float, z: Float, yaw: Float, w: Float, len: Float, night: Boolean, time: Float) {
        when (car.shape) {
            CarShape.HATCH -> hatch(p, x, z, w, len, car.bodyColor, night, yaw)
            CarShape.SEDAN -> sedan(p, x, z, w, len, car.bodyColor, night, cabinScale = 0.5f, yaw = yaw)
            CarShape.PICKUP -> pickup(p, x, z, w, len + 0.3f, car.bodyColor, night, yaw)
            CarShape.TAXI -> {
                sedan(p, x, z, w, len, car.bodyColor, night, cabinScale = 0.5f, yaw = yaw)
                p.box(x, 0.62f, z, w + 0.03f, 0.12f, len * 0.86f, car.accentColor, yaw, top = false)
                p.box(x, 1.5f, z + 0.1f, 0.62f, 0.24f, 0.32f, 0xFFFFFFFF.toInt(), yaw, emissive = night)
            }
            CarShape.SPORT -> sport(p, x, z, w, len, car.bodyColor, car.accentColor, night, yaw, low = false)
            CarShape.POLICE -> {
                sedan(p, x, z, w, len, car.bodyColor, night, cabinScale = 0.5f, yaw = yaw)
                p.box(x, 0.3f, z + 0.05f, w + 0.03f, 0.38f, len * 0.46f, car.accentColor, yaw, top = false)
                val blink = ((time * 4f).toInt() % 2) == 0
                val red = if (blink) 0xFFFF3B30.toInt() else 0xFF8A1F1A.toInt()
                val blue = if (blink) 0xFF1F3B8A.toInt() else 0xFF3B7BFF.toInt()
                p.box(x - 0.3f, 1.5f, z + 0.1f, 0.55f, 0.16f, 0.3f, red, yaw, emissive = true)
                p.box(x + 0.3f, 1.5f, z + 0.1f, 0.55f, 0.16f, 0.3f, blue, yaw, emissive = true)
            }
            CarShape.VAN -> van(p, x, z, w, len + 0.2f, car.bodyColor, car.accentColor, night, yaw)
            CarShape.SUPER -> sport(p, x, z, w + 0.15f, len + 0.1f, car.bodyColor, car.accentColor, night, yaw, low = true)
        }
    }

    private fun wheels(p: Painter, x: Float, z: Float, w: Float, len: Float, yaw: Float = 0f, axles: Int = 2) {
        val wx = w / 2f - 0.02f
        for (a in 0 until axles) {
            val t = if (axles == 1) 0f else a / (axles - 1f)
            val wz = z - len * 0.32f + len * 0.64f * t
            p.box(x - wx, 0f, wz, 0.3f, 0.62f, 0.62f, TIRE, yaw)
            p.box(x + wx, 0f, wz, 0.3f, 0.62f, 0.62f, TIRE, yaw)
        }
    }

    private fun tailLights(p: Painter, x: Float, z: Float, w: Float, len: Float, y: Float, night: Boolean, yaw: Float = 0f) {
        val back = z + len / 2f + 0.02f
        p.box(x - (w / 2f - 0.28f), y, back, 0.36f, 0.16f, 0.05f, TAIL, yaw, emissive = night)
        p.box(x + (w / 2f - 0.28f), y, back, 0.36f, 0.16f, 0.05f, TAIL, yaw, emissive = night)
    }

    private fun sedan(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, night: Boolean, cabinScale: Float, yaw: Float = 0f) {
        wheels(p, x, z, w, len, yaw)
        p.box(x, 0.25f, z, w, 0.6f, len, color, yaw)
        p.box(x, 0.85f, z + 0.1f, w * 0.85f, 0.55f, len * cabinScale, GLASS, yaw)
        p.box(x, 1.38f, z + 0.15f, w * 0.87f, 0.1f, len * cabinScale * 0.84f, color, yaw)
        tailLights(p, x, z, w, len, 0.55f, night, yaw)
    }

    private fun hatch(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, night: Boolean, yaw: Float) {
        wheels(p, x, z, w, len, yaw)
        p.box(x, 0.25f, z, w, 0.6f, len, color, yaw)
        p.box(x, 0.85f, z + 0.3f, w * 0.85f, 0.55f, len * 0.56f, GLASS, yaw)
        p.box(x, 1.38f, z + 0.32f, w * 0.87f, 0.1f, len * 0.5f, color, yaw)
        tailLights(p, x, z, w, len, 0.55f, night, yaw)
    }

    private fun pickup(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, night: Boolean, yaw: Float = 0f) {
        wheels(p, x, z, w, len, yaw)
        p.box(x, 0.3f, z, w, 0.68f, len, color, yaw)
        p.box(x, 0.98f, z - len * 0.17f, w * 0.88f, 0.5f, len * 0.34f, GLASS, yaw)
        p.box(x, 1.46f, z - len * 0.16f, w * 0.9f, 0.1f, len * 0.3f, color, yaw)
        p.box(x, 0.98f, z + len * 0.22f, w * 0.78f, 0.03f, len * 0.42f, Colors.shade(color, 0.45f), yaw)
        tailLights(p, x, z, w, len, 0.62f, night, yaw)
    }

    private fun bus(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, night: Boolean) {
        wheels(p, x, z, w, len)
        p.box(x, 0.35f, z, w, 2.1f, len, color)
        p.box(x, 1.3f, z, w + 0.03f, 0.7f, len * 0.92f, GLASS, top = false)
        p.box(x, 2.45f, z, w * 0.94f, 0.12f, len * 0.9f, Colors.shade(color, 1.15f))
        tailLights(p, x, z, w, len, 0.6f, night)
    }

    private fun sport(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, accent: Int, night: Boolean, yaw: Float, low: Boolean) {
        wheels(p, x, z, w, len, yaw)
        val bodyH = if (low) 0.42f else 0.5f
        p.box(x, 0.22f, z, w, bodyH, len, color, yaw)
        p.box(x, 0.22f + bodyH, z - 0.15f, w * 0.78f, 0.38f, len * (if (low) 0.32f else 0.4f), GLASS, yaw)
        p.box(x - w / 2f + 0.02f, 0.3f, z + 0.2f, 0.05f, 0.25f, len * 0.3f, accent, yaw, top = false)
        p.box(x + w / 2f - 0.02f, 0.3f, z + 0.2f, 0.05f, 0.25f, len * 0.3f, accent, yaw, top = false)
        // aerofólio
        p.box(x - w * 0.3f, 0.22f + bodyH, z + len * 0.42f, 0.08f, 0.3f, 0.08f, accent, yaw)
        p.box(x + w * 0.3f, 0.22f + bodyH, z + len * 0.42f, 0.08f, 0.3f, 0.08f, accent, yaw)
        p.box(x, 0.52f + bodyH, z + len * 0.42f, w * 0.92f, 0.07f, 0.34f, accent, yaw)
        tailLights(p, x, z, w, len, 0.38f, night, yaw)
    }

    private fun van(p: Painter, x: Float, z: Float, w: Float, len: Float, color: Int, accent: Int, night: Boolean, yaw: Float) {
        wheels(p, x, z, w, len, yaw)
        p.box(x, 0.25f, z, w, 0.75f, len, color, yaw)
        p.box(x, 1.0f, z, w, 0.8f, len, accent, yaw)
        p.box(x, 1.18f, z, w + 0.03f, 0.42f, len * 0.86f, GLASS, yaw, top = false)
        p.box(x, 1.8f, z, w * 0.92f, 0.06f, len * 0.9f, accent, yaw)
        tailLights(p, x, z, w, len, 0.6f, night, yaw)
    }

    private fun cab(p: Painter, x: Float, front: Float, w: Float, color: Int) {
        val cz = front + 1.25f
        p.box(x, 0.4f, cz, w, 2.1f, 2.5f, color)
        p.box(x, 1.55f, cz - 0.2f, w + 0.03f, 0.65f, 1.6f, CAB_WINDOW, top = false)
        p.box(x, 2.5f, cz + 0.2f, w * 0.8f, 0.35f, 1.4f, Colors.shade(color, 0.9f))
    }

    private fun truckBox(p: Painter, x: Float, z: Float, type: VehicleType, cabColor: Int, trailer: Int, night: Boolean) {
        val len = type.length
        val w = type.width
        val front = z - len / 2f
        wheels(p, x, z, w, len, axles = 4)
        p.box(x, 0.3f, z, w * 0.7f, 0.3f, len * 0.98f, CHASSIS)
        cab(p, x, front, w, cabColor)
        val tLen = len - 2.8f
        val tz = front + 2.8f + tLen / 2f
        p.box(x, 0.55f, tz, w, 2.35f, tLen, trailer)
        p.box(x, 1.2f, tz, w + 0.03f, 0.18f, tLen * 0.96f, Colors.shade(trailer, 0.7f), top = false)
        tailLights(p, x, z, w, len, 0.45f, night)
    }

    private fun truckTank(p: Painter, x: Float, z: Float, type: VehicleType, cabColor: Int, night: Boolean) {
        val len = type.length
        val w = type.width
        val front = z - len / 2f
        val metal = 0xFFC9CED6.toInt()
        wheels(p, x, z, w, len, axles = 4)
        p.box(x, 0.3f, z, w * 0.7f, 0.35f, len * 0.98f, CHASSIS)
        cab(p, x, front, w, cabColor)
        val tLen = len - 3f
        val tz = front + 3f + tLen / 2f
        p.box(x, 0.65f, tz, w * 0.68f, 1.9f, tLen, metal)
        p.box(x, 0.95f, tz, w, 1.3f, tLen - 0.2f, metal)
        p.box(x, 2.55f, tz - tLen * 0.25f, 0.6f, 0.12f, 0.6f, Colors.shade(metal, 0.8f))
        p.box(x, 2.55f, tz + tLen * 0.25f, 0.6f, 0.12f, 0.6f, Colors.shade(metal, 0.8f))
        tailLights(p, x, z, w, len, 0.45f, night)
    }

    private fun carCarrier(p: Painter, x: Float, z: Float, type: VehicleType, cabColor: Int, variant: Int, night: Boolean) {
        val len = type.length
        val w = type.width
        val front = z - len / 2f
        wheels(p, x, z, w, len, axles = 4)
        cab(p, x, front, w, cabColor)
        val dLen = len - 2.9f
        val dz = front + 2.9f + dLen / 2f
        p.box(x, 0.55f, dz, w, 0.22f, dLen, CHASSIS)
        // colunas e deck de cima
        for (k in 0..3) {
            val pz = dz - dLen / 2f + 0.3f + k * (dLen - 0.6f) / 3f
            p.box(x - w / 2f + 0.08f, 0.77f, pz, 0.12f, 1.35f, 0.12f, CHASSIS)
            p.box(x + w / 2f - 0.08f, 0.77f, pz, 0.12f, 1.35f, 0.12f, CHASSIS)
        }
        p.box(x, 2.1f, dz, w, 0.14f, dLen, Colors.shade(CHASSIS, 1.3f))
        val miniLen = 2.3f
        val slots = 3
        for (level in 0..1) {
            val y = if (level == 0) 0.77f else 2.24f
            for (k in 0 until slots) {
                val mz = dz - dLen / 2f + miniLen / 2f + 0.25f + k * (dLen - miniLen - 0.5f) / (slots - 1f)
                val c = MINI_CAR_COLORS[(variant / (k + 1) + level * 3 + k) % MINI_CAR_COLORS.size]
                p.box(x, y, mz, 1.45f, 0.42f, miniLen, c)
                p.box(x, y + 0.42f, mz + 0.1f, 1.2f, 0.32f, miniLen * 0.5f, GLASS)
            }
        }
        tailLights(p, x, z, w, len, 0.45f, night)
    }

    private fun bitrain(p: Painter, x: Float, z: Float, type: VehicleType, cabColor: Int, trailer: Int, night: Boolean) {
        val len = type.length
        val w = type.width
        val front = z - len / 2f
        wheels(p, x, z, w, len, axles = 6)
        p.box(x, 0.3f, z, w * 0.7f, 0.3f, len * 0.98f, CHASSIS)
        cab(p, x, front, w, cabColor)
        val gap = 0.6f
        val tLen = (len - 2.8f - gap) / 2f
        val t1 = front + 2.8f + tLen / 2f
        val t2 = t1 + tLen + gap
        p.box(x, 0.55f, t1, w, 2.35f, tLen, trailer)
        p.box(x, 0.55f, t2, w, 2.35f, tLen, trailer)
        p.box(x, 1.2f, t1, w + 0.03f, 0.18f, tLen * 0.96f, Colors.shade(trailer, 0.7f), top = false)
        p.box(x, 1.2f, t2, w + 0.03f, 0.18f, tLen * 0.96f, Colors.shade(trailer, 0.7f), top = false)
        tailLights(p, x, z, w, len, 0.45f, night)
    }

    private val hx = FloatArray(8)
    private val hy = FloatArray(8)
    private val hz = FloatArray(8)

    /** Buraco no asfalto: borda quebrada, fundo escuro e um pouco de terra. */
    fun hole(p: Painter, x: Float, z: Float, w: Float, len: Float, variant: Int) {
        ring(p, x, z, w * 0.56f, len * 0.56f, variant, 0.025f, p.lit(0xFF5A5E66.toInt(), z))
        ring(p, x, z, w * 0.48f, len * 0.48f, variant + 3, 0.03f, p.lit(0xFF141518.toInt(), z))
        ring(p, x + 0.15f, z + len * 0.12f, w * 0.26f, len * 0.22f, variant + 7, 0.035f, p.lit(0xFF3B2A1C.toInt(), z))
    }

    private fun ring(p: Painter, x: Float, z: Float, rx: Float, rz: Float, seed: Int, y: Float, color: Int) {
        for (i in 0 until 8) {
            val a = i * (Math.PI.toFloat() / 4f)
            val jitter = 0.82f + ((seed * 31 + i * 17) % 7) * 0.05f
            hx[i] = x + kotlin.math.cos(a) * rx * jitter
            hy[i] = y
            hz[i] = z + kotlin.math.sin(a) * rz * jitter
        }
        p.polygon(hx, hy, hz, 8, color)
    }

    /** Cone de trânsito: base, corpo e faixa branca. */
    fun cone(p: Painter, x: Float, z: Float, yaw: Float) {
        p.shadow(x, z, 0.6f, 0.6f, 0.5f, alpha = 45)
        p.box(x, 0f, z, 0.78f, 0.07f, 0.78f, 0xFFC85A18.toInt(), yaw)
        p.pyramid(x, 0.07f, z, 0.66f, 0.85f, 0xFFF07A2A.toInt(), yaw)
        p.box(x, 0.36f, z, 0.42f, 0.13f, 0.42f, 0xFFFFFFFF.toInt(), yaw)
    }
}
