package com.games.crazyhighway.core.render

import com.games.crazyhighway.core.Terrain

/** Cores de cada terreno. */
data class TerrainPalette(
    val ground: Int,
    val groundAlt: Int,
    val sidewalk: Int,
    val curb: Int,
    val asphalt: Int,
    val line: Int,
    val sky: Int,
    /** Luz dos objetos (1 = dia). */
    val light: Float,
) {
    fun blend(other: TerrainPalette, t: Float): TerrainPalette {
        if (t <= 0f) return this
        if (t >= 1f) return other
        return TerrainPalette(
            ground = Colors.mix(ground, other.ground, t),
            groundAlt = Colors.mix(groundAlt, other.groundAlt, t),
            sidewalk = Colors.mix(sidewalk, other.sidewalk, t),
            curb = Colors.mix(curb, other.curb, t),
            asphalt = Colors.mix(asphalt, other.asphalt, t),
            line = Colors.mix(line, other.line, t),
            sky = Colors.mix(sky, other.sky, t),
            light = light + (other.light - light) * t,
        )
    }

    companion object {
        private fun c(v: Long) = v.toInt()

        fun of(terrain: Terrain): TerrainPalette = when (terrain) {
            Terrain.BEACH -> TerrainPalette(
                ground = c(0xFFEBD49A), groundAlt = c(0xFFE3C98B), sidewalk = c(0xFFCFE3EC), curb = c(0xFFB5CAD4),
                asphalt = c(0xFF3A3F47), line = c(0xFFF2F2F2), sky = c(0xFFEFD9A7), light = 1f,
            )
            Terrain.CITY -> TerrainPalette(
                ground = c(0xFFB4B8BF), groundAlt = c(0xFFAAAEB6), sidewalk = c(0xFFDCDCDC), curb = c(0xFFC2C2C2),
                asphalt = c(0xFF33373E), line = c(0xFFF2F2F2), sky = c(0xFFCFD8E3), light = 0.97f,
            )
            Terrain.DESERT -> TerrainPalette(
                ground = c(0xFFE8A65A), groundAlt = c(0xFFDE9B4E), sidewalk = c(0xFFD9C3A0), curb = c(0xFFC4AC86),
                asphalt = c(0xFF46403B), line = c(0xFFF5E6C8), sky = c(0xFFF3C98B), light = 1.02f,
            )
            Terrain.SNOW -> TerrainPalette(
                ground = c(0xFFF4F7FB), groundAlt = c(0xFFE7EDF5), sidewalk = c(0xFFC9D6E2), curb = c(0xFFAFC0D0),
                asphalt = c(0xFF3B4048), line = c(0xFFFFFFFF), sky = c(0xFFE1E9F2), light = 1f,
            )
            Terrain.NIGHT -> TerrainPalette(
                ground = c(0xFF233B26), groundAlt = c(0xFF1F3522), sidewalk = c(0xFF4A535E), curb = c(0xFF3C444E),
                asphalt = c(0xFF1C1F24), line = c(0xFFB8B890), sky = c(0xFF10172A), light = 0.5f,
            )
        }
    }
}
