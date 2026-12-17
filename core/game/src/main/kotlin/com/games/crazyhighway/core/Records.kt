package com.games.crazyhighway.core

/** Melhores marcas do jogador. */
data class Records(
    val bestScore: Int = 0,
    val bestDistance: Int = 0,
    val bestCones: Int = 0,
    val farthestTerrainIndex: Int = 0,
) {
    data class Update(
        val records: Records,
        val newBestScore: Boolean,
        val newBestDistance: Boolean,
        val newBestCones: Boolean,
        val newFarthestTerrain: Boolean,
    ) {
        val anyNew: Boolean get() = newBestScore || newBestDistance || newBestCones || newFarthestTerrain
    }

    fun apply(stats: RunStats): Update {
        val distance = stats.distance.toInt()
        val score = stats.score > bestScore
        val dist = distance > bestDistance
        val cones = stats.cones > bestCones
        val terrain = stats.farthestTerrainIndex > farthestTerrainIndex
        return Update(
            records = Records(
                bestScore = maxOf(bestScore, stats.score),
                bestDistance = maxOf(bestDistance, distance),
                bestCones = maxOf(bestCones, stats.cones),
                farthestTerrainIndex = maxOf(farthestTerrainIndex, stats.farthestTerrainIndex),
            ),
            newBestScore = score,
            newBestDistance = dist,
            newBestCones = cones,
            newFarthestTerrain = terrain,
        )
    }
}
