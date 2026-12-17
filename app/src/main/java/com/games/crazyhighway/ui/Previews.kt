package com.games.crazyhighway.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.GameTuning
import com.games.crazyhighway.core.Records
import com.games.crazyhighway.core.RunState
import com.games.crazyhighway.core.RunStats
import com.games.crazyhighway.core.Simulation
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.core.Wallet
import com.games.crazyhighway.core.render.SceneBuilder
import com.games.crazyhighway.data.Progress
import com.games.crazyhighway.data.RunResult
import com.games.crazyhighway.ui.game.GameContent
import com.games.crazyhighway.ui.game.GamePhase
import com.games.crazyhighway.ui.game.GameUiState
import com.games.crazyhighway.ui.garage.GarageContent
import com.games.crazyhighway.ui.home.HomeActions
import com.games.crazyhighway.ui.home.HomeContent
import com.games.crazyhighway.ui.home.HomePanel
import com.games.crazyhighway.core.Mission
import com.games.crazyhighway.core.MissionBoard
import com.games.crazyhighway.core.MissionType
import com.games.crazyhighway.ui.theme.CrazyhighwayTheme

// Dados falsos: uma corrida congelada na distância pedida, dirigida pelo corredor livre.
private fun frozenSim(distance: Float, seed: Long = 4): Simulation {
    val tuning = GameTuning()
    val sim = Simulation(tuning, seed)
    val back = tuning.playerZ + tuning.playerLength / 2f
    while (sim.distance < distance && sim.state == RunState.RUNNING) {
        val row = sim.rows.filter { it.far < back }.maxByOrNull { it.far }
        if (row != null && !sim.player.isChanging && row.corridorLane != sim.player.lane) {
            sim.press(if (row.corridorLane > sim.player.lane) 1 else -1)
        }
        sim.step(tuning.fixedStep)
    }
    return sim
}

private val fakeProgress = Progress(
    wallet = Wallet(cones = 640, unlocked = setOf("popular", "hatch_azul", "taxi"), selected = "taxi"),
    records = Records(bestScore = 2310, bestDistance = 2250, bestCones = 41, farthestTerrainIndex = 4),
    missions = MissionBoard(
        active = listOf(
            Mission(MissionType.DISTANCE_TOTAL, 2, stored = 2600),
            Mission(MissionType.CONES_RUN, 3),
            Mission(MissionType.REACH_TERRAIN, 3),
        ),
    ),
)

@Composable
private fun GamePreview(distance: Float, ui: GameUiState, carId: String = "popular", rewardedReady: Boolean = false) {
    val sim = frozenSim(distance)
    val scene = SceneBuilder()
    val car = CarCatalog.byId(carId)
    CrazyhighwayTheme {
        GameContent(
            ui = ui,
            render = { w, h -> scene.build(sim, car, w, h) },
            onPress = {}, onPause = {}, onResume = {}, onHome = {},
            rewardedReady = rewardedReady,
        )
    }
}

@Preview(name = "Home", widthDp = 360, heightDp = 780)
@Composable
fun HomePreview() {
    val sim = frozenSim(300f)
    val scene = SceneBuilder()
    CrazyhighwayTheme {
        HomeContent(
            progress = fakeProgress,
            render = { w, h -> scene.build(sim, CarCatalog.byId("taxi"), w, h) },
            actions = HomeActions(onSwapMission = {}, onDailyChest = {}),
        )
    }
}

@Preview(name = "Home - missões", widthDp = 360, heightDp = 780)
@Composable
fun HomeMissionsPreview() {
    val sim = frozenSim(300f)
    val scene = SceneBuilder()
    CrazyhighwayTheme {
        HomeContent(
            progress = fakeProgress,
            render = { w, h -> scene.build(sim, CarCatalog.byId("taxi"), w, h) },
            actions = HomeActions(onSwapMission = {}),
            initialPanel = HomePanel.MISSIONS,
        )
    }
}

@Preview(name = "Home - ajustes", widthDp = 360, heightDp = 780)
@Composable
fun HomeSettingsPreview() {
    val sim = frozenSim(300f)
    val scene = SceneBuilder()
    CrazyhighwayTheme {
        HomeContent(
            progress = fakeProgress,
            render = { w, h -> scene.build(sim, CarCatalog.byId("taxi"), w, h) },
            actions = HomeActions(),
            showPrivacy = true,
            initialPanel = HomePanel.SETTINGS,
        )
    }
}

@Preview(name = "Corrida - praia", widthDp = 360, heightDp = 780)
@Composable
fun GameBeachPreview() = GamePreview(250f, GameUiState(score = 250, cones = 7, showHint = true))

@Preview(name = "Corrida - cidade", widthDp = 360, heightDp = 780)
@Composable
fun GameCityPreview() = GamePreview(505f, GameUiState(score = 512, cones = 15, terrainBanner = Terrain.CITY))

@Preview(name = "Corrida - deserto com carretas", widthDp = 360, heightDp = 780)
@Composable
fun GameDesertPreview() = GamePreview(5300f, GameUiState(score = 5400, cones = 120, nearMiss = true), carId = "supercarro")

@Preview(name = "Corrida - noite", widthDp = 360, heightDp = 780)
@Composable
fun GameNightPreview() = GamePreview(2250f, GameUiState(score = 2290, cones = 52), carId = "viatura")

@Preview(name = "Pausa", widthDp = 360, heightDp = 780)
@Composable
fun PausePreview() = GamePreview(
    800f,
    GameUiState(
        phase = GamePhase.PAUSED,
        score = 800,
        cones = 20,
        missions = fakeProgress.missions.active,
        missionProgress = listOf(3400, 14, 1),
    ),
)

@Preview(name = "Missão concluída no HUD", widthDp = 360, heightDp = 780)
@Composable
fun MissionToastPreview() = GamePreview(
    620f,
    GameUiState(score = 620, cones = 12, missionDone = Mission(MissionType.DISTANCE_RUN, 2)),
)

@Preview(name = "Game over com recorde", widthDp = 360, heightDp = 780)
@Composable
fun GameOverPreview() {
    val stats = RunStats(distance = 2412f, score = 2482, cones = 47, nearMisses = 7, farthestTerrainIndex = 4)
    val update = fakeProgress.records.apply(stats)
    GamePreview(
        1700f,
        GameUiState(
            phase = GamePhase.OVER,
            score = stats.score,
            cones = stats.cones,
            result = RunResult(
                stats,
                update,
                687,
                missionsCompleted = listOf(Mission(MissionType.CONES_RUN, 3)),
                missionReward = 79,
            ),
            canRevive = true,
            bonusCones = 126,
        ),
        rewardedReady = true,
    )
}

@Preview(name = "Game over perto do recorde", widthDp = 360, heightDp = 780)
@Composable
fun GameOverNearRecordPreview() {
    val stats = RunStats(distance = 980f, score = 1010, cones = 0, nearMisses = 2, farthestTerrainIndex = 1)
    val update = fakeProgress.records.apply(stats)
    GamePreview(
        900f,
        GameUiState(
            phase = GamePhase.OVER,
            score = stats.score,
            result = RunResult(stats, update, 640),
            canRevive = true,
            recordGap = (update.records.bestDistance - stats.distance.toInt()).coerceAtLeast(0),
            bonusCones = 25,
        ),
        rewardedReady = true,
    )
}

@Preview(name = "Garagem - bloqueado", widthDp = 360, heightDp = 780)
@Composable
fun GarageLockedPreview() {
    val scene = SceneBuilder()
    CrazyhighwayTheme {
        GarageContent(
            wallet = fakeProgress.wallet,
            render = { i, w, h -> scene.buildShowroom(CarCatalog.cars[i], w, h, 0.7f, 0f) },
            onBuy = { Wallet.BuyResult.NotEnough(160) },
            onSelect = {}, onBack = {},
            startIndex = 4,
        )
    }
}

@Preview(name = "Garagem - em uso", widthDp = 360, heightDp = 780)
@Composable
fun GarageInUsePreview() {
    val scene = SceneBuilder()
    CrazyhighwayTheme {
        GarageContent(
            wallet = fakeProgress.wallet,
            render = { i, w, h -> scene.buildShowroom(CarCatalog.cars[i], w, h, 0.7f, 0f) },
            onBuy = { Wallet.BuyResult.AlreadyOwned },
            onSelect = {}, onBack = {},
        )
    }
}
