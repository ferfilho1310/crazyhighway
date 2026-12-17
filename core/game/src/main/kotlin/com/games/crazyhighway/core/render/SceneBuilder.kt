package com.games.crazyhighway.core.render

import com.games.crazyhighway.core.CarModel
import com.games.crazyhighway.core.CrashReason
import com.games.crazyhighway.core.GameTuning
import com.games.crazyhighway.core.Simulation
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.core.TerrainSchedule
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin

/**
 * Monta o quadro inteiro numa [DrawList]: chão, pista, faixas, decoração,
 * trânsito, cones e o carro do jogador, do mais longe para o mais perto.
 * Kotlin puro: roda nos testes e o app só pinta os polígonos.
 */
class SceneBuilder(private val tuning: GameTuning = GameTuning()) {
    val projector = Projector()
    val list = DrawList()
    private val painter = Painter(projector, list)
    private val schedule = TerrainSchedule(tuning)

    // Itens ordenados por profundidade (sem alocação por quadro).
    private var itemCount = 0
    private var itemZ = FloatArray(256)
    private var itemKind = IntArray(256)
    private var itemRef = IntArray(256)

    private var decoCount = 0
    private var decoKind = IntArray(128)
    private var decoX = FloatArray(128)
    private var decoZ = FloatArray(128)
    private var decoSeed = IntArray(128)

    private val beamX = FloatArray(4)
    private val beamY = FloatArray(4)
    private val beamZ = FloatArray(4)

    fun paletteAt(worldDistance: Float): TerrainPalette {
        val index = schedule.indexAt(worldDistance)
        val here = TerrainPalette.of(Terrain.forIndex(index))
        val blend = schedule.blendAt(worldDistance)
        return if (blend <= 0f) here else here.blend(TerrainPalette.of(Terrain.forIndex(index + 1)), blend)
    }

    fun build(sim: Simulation, car: CarModel, width: Float, height: Float): DrawList {
        list.clear()
        val pz = tuning.playerZ
        val distance = sim.distance
        val time = sim.elapsed

        // Câmera (com tremor logo depois da batida).
        projector.camY = CAM_Y
        projector.camZ = CAM_Z
        projector.lookY = 0f
        projector.lookZ = LOOK_Z
        projector.fovDegrees = FOV
        projector.camX = 0f
        if (sim.crashTime in 0f..0.45f) {
            val k = 1f - sim.crashTime / 0.45f
            projector.camX = sin(sim.crashTime * 70f) * 0.35f * k
        }
        projector.setup(width, height)

        val here = paletteAt(distance)
        val terrain = sim.terrain
        val night = here.light < 0.75f
        list.backgroundColor = here.sky
        painter.fogColor = here.sky
        painter.light = here.light
        painter.fogOriginZ = pz
        val vis = terrain.visibilityFactor
        painter.fogStart = tuning.fogStartDepth * vis
        painter.fogEnd = (pz - tuning.visibleZ + 2f) * vis
        val zFar = pz - painter.fogEnd - 4f
        val zNear = tuning.despawnZ + 4f

        drawGround(distance, zFar, zNear)
        drawDashes(distance, zFar, zNear, here)
        for (o in sim.holes) {
            if (o.z + o.length < zFar || o.z - o.length > zNear) continue
            VehicleArt.hole(painter, o.x, o.z, o.width, o.length, o.variant)
        }
        if (night) drawHeadlightBeam(sim.player.x)

        // Coleta itens.
        itemCount = 0
        decoCount = 0
        collectScenery(distance, zFar, zNear)
        for (i in sim.vehicles.indices) {
            val v = sim.vehicles[i]
            if (v.nearEdge < zFar || v.farEdge > zNear) continue
            addItem(v.z, KIND_VEHICLE, i)
        }
        for (i in sim.cones.indices) {
            val c = sim.cones[i]
            if (c.collected || c.z < zFar || c.z > zNear) continue
            addItem(c.z, KIND_CONE, i)
        }
        addItem(pz, KIND_PLAYER, 0)
        sortItems()

        for (k in 0 until itemCount) {
            val ref = itemRef[k]
            when (itemKind[k]) {
                KIND_VEHICLE -> {
                    val v = sim.vehicles[ref]
                    VehicleArt.drawTraffic(painter, v.type, v.x, v.z, v.color, v.variant, night, time, v.signal, v.swerveProgress)
                }
                KIND_CONE -> {
                    val c = sim.cones[ref]
                    VehicleArt.cone(painter, c.x, c.z, time * 1.6f + c.z * 0.1f)
                }
                KIND_DECO -> Scenery.draw(painter, decoKind[ref], decoX[ref], decoZ[ref], decoSeed[ref], night, time)
                KIND_PLAYER -> {
                    val blinkOff = sim.invincibleTime > 0f && ((sim.invincibleTime * 10f).toInt() % 2 == 0)
                    // Caiu no buraco: o carro afunda encolhendo e some.
                    val fall = if (sim.crashReason == CrashReason.HOLE) 1f - sim.crashTime / FALL_SECONDS else 1f
                    if (!blinkOff && fall > 0f) {
                        VehicleArt.drawPlayer(painter, car, sim.player.x, pz, sim.player.tilt, night, time, scale = fall)
                    }
                }
            }
        }
        return list
    }

    private fun drawGround(distance: Float, zFar: Float, zNear: Float) {
        val pz = tuning.playerZ
        val roadHalf = tuning.laneWidth * tuning.laneCount / 2f + 0.05f
        val sideOuter = roadHalf + 1.4f
        val step = 4f
        // Faixas alinhadas ao mundo para o xadrez do chão "andar" junto.
        val sStart = distance + (pz - zNear)
        val sEnd = distance + (pz - zFar)
        var s = floor(sStart / step) * step
        while (s < sEnd) {
            val zA = pz - (s - distance) + 0.35f   // mais perto (sobrepõe um pouco para não aparecer emenda)
            val zB = pz - (s + step - distance)    // mais longe
            val zc = (zA + zB) / 2f
            val pal = paletteAt(s + step / 2f)
            val fog = painter.fogAmount(zc)
            val alt = ((s / step).toInt() and 1) == 0
            val ground = Colors.mixRgb(if (alt) pal.ground else pal.groundAlt, painter.fogColor, fog)
            painter.flat(-90f, zB, -sideOuter, zA, 0f, ground)
            painter.flat(sideOuter, zB, 90f, zA, 0f, ground)
            val side = Colors.mixRgb(pal.sidewalk, painter.fogColor, fog)
            painter.flat(-sideOuter, zB, -roadHalf, zA, 0.01f, side)
            painter.flat(roadHalf, zB, sideOuter, zA, 0.01f, side)
            val curb = Colors.mixRgb(pal.curb, painter.fogColor, fog)
            painter.flat(-roadHalf - 0.25f, zB, -roadHalf, zA, 0.015f, curb)
            painter.flat(roadHalf, zB, roadHalf + 0.25f, zA, 0.015f, curb)
            painter.flat(-roadHalf, zB, roadHalf, zA, 0.01f, Colors.mixRgb(pal.asphalt, painter.fogColor, fog))
            val edge = Colors.mixRgb(pal.line, painter.fogColor, fog)
            painter.flat(-roadHalf + 0.15f, zB, -roadHalf + 0.32f, zA, 0.02f, edge)
            painter.flat(roadHalf - 0.32f, zB, roadHalf - 0.15f, zA, 0.02f, edge)
            s += step
        }
    }

    private fun drawDashes(distance: Float, zFar: Float, zNear: Float, pal: TerrainPalette) {
        val pz = tuning.playerZ
        val period = 4.5f
        val dashLen = 1.8f
        val sStart = distance + (pz - zNear)
        val sEnd = distance + (pz - zFar)
        var s = ceil(sStart / period) * period
        while (s < sEnd) {
            val zNearDash = pz - (s - distance)
            val zFarDash = zNearDash - dashLen
            val color = Colors.mixRgb(pal.line, painter.fogColor, painter.fogAmount(zNearDash))
            for (b in 0 until tuning.laneCount - 1) {
                val bx = tuning.laneX(b) + tuning.laneWidth / 2f
                painter.flat(bx - 0.09f, zFarDash, bx + 0.09f, zNearDash, 0.02f, color)
            }
            s += period
        }
    }

    private fun drawHeadlightBeam(px: Float) {
        val pz = tuning.playerZ
        val color = Colors.withAlpha(0xFFFFE9A8.toInt(), 70)
        beamX[0] = px - 0.6f; beamZ[0] = pz - 1.6f
        beamX[1] = px + 0.6f; beamZ[1] = pz - 1.6f
        beamX[2] = px + 2.6f; beamZ[2] = pz - 17f
        beamX[3] = px - 2.6f; beamZ[3] = pz - 17f
        for (i in 0 until 4) beamY[i] = 0.03f
        painter.polygon(beamX, beamY, beamZ, 4, color)
    }

    private fun collectScenery(distance: Float, zFar: Float, zNear: Float) {
        val pz = tuning.playerZ
        val sStart = distance + (pz - zNear)
        val sEnd = distance + (pz - zFar)

        // Decoração: um ponto a cada 9 m de cada lado (o direito defasado em 4,5 m).
        val slotStep = 9f
        var slot = floor(sStart / slotStep).toInt()
        while (slot * slotStep < sEnd + slotStep) {
            for (side in 0..1) {
                val s = slot * slotStep + side * slotStep / 2f
                if (s < sStart || s > sEnd) continue
                val terrain = schedule.terrainAt(s)
                val kind = Scenery.kindFor(terrain, slot, side)
                if (kind == Scenery.NONE) continue
                val jitter = (Scenery.hash(slot, side + 31) % 100) / 100f * 1.5f
                val x = if (side == 0) -9.2f - jitter else 9.2f + jitter
                addDeco(kind, x, pz - (s - distance), Scenery.hash(slot, side + 3))
            }
            slot++
        }

        // Postes (ou semáforos na cidade) na calçada, a cada 18 m, alternando os lados.
        val lampStep = 18f
        var lamp = floor(sStart / lampStep).toInt()
        while (lamp * lampStep < sEnd + lampStep) {
            val s = lamp * lampStep
            if (s in sStart..sEnd) {
                val terrain = schedule.terrainAt(s)
                if (Scenery.hasLamps(terrain)) {
                    val side = if (lamp % 2 == 0) -1f else 1f
                    val kind = if (terrain == Terrain.CITY && Scenery.hash(lamp, 77) % 3 == 0) Scenery.TRAFFIC_LIGHT else Scenery.LAMP
                    addDeco(kind, side * 5.9f, pz - (s - distance), lamp)
                }
            }
            lamp++
        }

        // Placa de boas-vindas no começo de cada terreno.
        val len = tuning.terrainLength
        var k = ceil(sStart / len).toInt()
        while (k * len <= sEnd) {
            if (k >= 1) addDeco(Scenery.WELCOME_SIGN, 7.4f, pz - (k * len - distance), k)
            k++
        }
    }

    private fun addDeco(kind: Int, x: Float, z: Float, seed: Int) {
        if (decoCount >= decoKind.size) {
            val n = decoKind.size * 2
            decoKind = decoKind.copyOf(n); decoX = decoX.copyOf(n); decoZ = decoZ.copyOf(n); decoSeed = decoSeed.copyOf(n)
        }
        decoKind[decoCount] = kind
        decoX[decoCount] = x
        decoZ[decoCount] = z
        decoSeed[decoCount] = seed
        addItem(z, KIND_DECO, decoCount)
        decoCount++
    }

    private fun addItem(z: Float, kind: Int, ref: Int) {
        if (itemCount >= itemZ.size) {
            val n = itemZ.size * 2
            itemZ = itemZ.copyOf(n); itemKind = itemKind.copyOf(n); itemRef = itemRef.copyOf(n)
        }
        itemZ[itemCount] = z
        itemKind[itemCount] = kind
        itemRef[itemCount] = ref
        itemCount++
    }

    /** Ordenação por inserção (lista pequena e quase ordenada entre quadros). */
    private fun sortItems() {
        for (i in 1 until itemCount) {
            val z = itemZ[i]; val kd = itemKind[i]; val rf = itemRef[i]
            var j = i - 1
            while (j >= 0 && itemZ[j] > z) {
                itemZ[j + 1] = itemZ[j]; itemKind[j + 1] = itemKind[j]; itemRef[j + 1] = itemRef[j]
                j--
            }
            itemZ[j + 1] = z; itemKind[j + 1] = kd; itemRef[j + 1] = rf
        }
    }

    /** Vitrine da garagem: o carro girando sobre um pedestal. */
    fun buildShowroom(car: CarModel, width: Float, height: Float, yaw: Float, time: Float): DrawList {
        list.clear()
        list.backgroundColor = 0xFFE6F1FB.toInt()
        projector.camX = 0f
        projector.camY = 6.2f
        projector.camZ = 10.5f
        projector.lookY = 0.4f
        projector.lookZ = 0f
        projector.fovDegrees = 48f
        projector.setup(width, height)
        painter.fogColor = list.backgroundColor
        painter.light = 1f
        painter.fogOriginZ = 0f
        painter.fogStart = 100f
        painter.fogEnd = 200f
        // Pedestal: octógono com borda.
        octagon(3.3f, -0.3f, 0xFF85B7EB.toInt())
        octagon(3.1f, 0f, 0xFFB5D4F4.toInt())
        painter.shadow(0f, 0f, 1.9f, 3.4f, 0.8f, alpha = 50)
        VehicleArt.drawPlayer(painter, car, 0f, 0f, yaw, night = false, time = time, withShadow = false)
        return list
    }

    private val octX = FloatArray(8)
    private val octY = FloatArray(8)
    private val octZ = FloatArray(8)

    private fun octagon(radius: Float, y: Float, color: Int) {
        for (i in 0 until 8) {
            val a = (i + 0.5f) * (Math.PI.toFloat() / 4f)
            octX[i] = kotlin.math.cos(a) * radius
            octY[i] = y
            octZ[i] = kotlin.math.sin(a) * radius
        }
        painter.polygon(octX, octY, octZ, 8, color)
    }

    companion object {
        /** Tempo que o carro leva para sumir no buraco. */
        const val FALL_SECONDS = 0.35f
        const val CAM_Y = 18f
        const val CAM_Z = 20f
        const val LOOK_Z = -6f
        const val FOV = 58f
        private const val KIND_VEHICLE = 0
        private const val KIND_CONE = 1
        private const val KIND_DECO = 2
        private const val KIND_PLAYER = 3
    }
}
