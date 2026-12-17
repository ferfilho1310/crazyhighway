package com.games.crazyhighway.core

/** Números de uma corrida, usados no HUD, nos recordes e nas missões. */
data class RunStats(
    var distance: Float = 0f,
    var score: Int = 0,
    var cones: Int = 0,
    var overtakes: Int = 0,
    var trucksPassed: Int = 0,
    var nearMisses: Int = 0,
    var laneChanges: Int = 0,
    /** Maior trecho (metros) percorrido sem trocar de faixa. */
    var longestNoChange: Float = 0f,
    /** Índice do terreno mais distante alcançado (0 = primeira praia). */
    var farthestTerrainIndex: Int = 0,
    var seconds: Float = 0f,
)
