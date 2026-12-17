package com.games.crazyhighway.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import com.games.crazyhighway.ui.Pill
import com.games.crazyhighway.ui.RoundIcon
import com.games.crazyhighway.ui.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.crazyhighway.R
import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.CarModel
import com.games.crazyhighway.core.GameTuning
import com.games.crazyhighway.core.RunState
import com.games.crazyhighway.core.Simulation
import com.games.crazyhighway.core.render.DrawList
import com.games.crazyhighway.core.render.SceneBuilder
import com.games.crazyhighway.data.DAILY_CHEST_CONES
import com.games.crazyhighway.data.Progress
import com.games.crazyhighway.ui.ConeCounter
import com.games.crazyhighway.ui.MissionsCard
import com.games.crazyhighway.ui.TogglePill
import com.games.crazyhighway.ui.PrimaryButton
import com.games.crazyhighway.ui.SecondaryButton
import com.games.crazyhighway.ui.render.DrawListPainter
import com.games.crazyhighway.ui.theme.Amber400
import com.games.crazyhighway.ui.theme.Ink

/**
 * Corrida de demonstração no fundo da home: o carro escolhido dirige sozinho
 * seguindo a faixa livre de cada fileira.
 */
class AttractMode(private var car: CarModel, private val tuning: GameTuning = GameTuning()) {
    private var seed = 1L
    var sim = Simulation(tuning, seed)
        private set
    private val scene = SceneBuilder(tuning)

    fun setCar(car: CarModel) {
        this.car = car
    }

    fun frame(dt: Float) {
        val back = tuning.playerZ + tuning.playerLength / 2f
        var target = -1
        var best = -Float.MAX_VALUE
        for (r in sim.rows) if (r.far < back && r.far > best) { best = r.far; target = r.corridorLane }
        val lane = sim.player.lane
        if (target >= 0 && !sim.player.isChanging && target != lane) sim.press(if (target > lane) 1 else -1)
        sim.advance(dt)
        if (sim.state == RunState.CRASHED || sim.distance > 2400f) {
            seed++
            sim = Simulation(tuning, seed)
        }
    }

    fun render(w: Float, h: Float): DrawList = scene.build(sim, car, w, h)
}

/** O que a home pode fazer (agrupado para não passar dez parâmetros soltos). */
class HomeActions(
    val onPlay: () -> Unit = {},
    val onGarage: () -> Unit = {},
    val onVibration: (Boolean) -> Unit = {},
    val onMusic: (Boolean) -> Unit = {},
    val onSounds: (Boolean) -> Unit = {},
    /** Sensibilidade do deslize: 0 = baixa, 1 = média, 2 = alta. */
    val onSwipeSensitivity: (Int) -> Unit = {},
    val onPrivacy: () -> Unit = {},
    /** null quando não dá para trocar missão agora (sem vídeo pronto ou já trocou hoje). */
    val onSwapMission: ((Int) -> Unit)? = null,
    /** null quando o baú do dia já foi aberto ou não há vídeo pronto. */
    val onDailyChest: (() -> Unit)? = null,
)

@Composable
fun HomeScreen(
    progress: Progress,
    actions: HomeActions,
    showPrivacy: Boolean = false,
) {
    val car = CarCatalog.byId(progress.wallet.selected)
    val attract = remember { AttractMode(car) }
    attract.setCar(car)
    var frameTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(attract) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) attract.frame(((now - last) / 1_000_000_000f).coerceAtMost(0.05f))
                last = now
                frameTick = now
            }
        }
    }
    HomeContent(
        progress = progress,
        render = { w, h ->
            frameTick
            attract.render(w, h)
        },
        actions = actions,
        showPrivacy = showPrivacy,
    )
}

/** Fração da altura que a cena de demonstração sobe na home. */
private const val SCENE_SHIFT = 0.22f

/** Painel aberto por cima da home (missões ou ajustes). */
enum class HomePanel { NONE, MISSIONS, SETTINGS }

@Composable
fun HomeContent(
    progress: Progress,
    render: (Float, Float) -> DrawList,
    actions: HomeActions,
    showPrivacy: Boolean = false,
    initialPanel: HomePanel = HomePanel.NONE,
) {
    val painter = remember { DrawListPainter() }
    var panel by remember { mutableStateOf(initialPanel) }
    BackHandler(enabled = panel != HomePanel.NONE) { panel = HomePanel.NONE }

    Box(Modifier.fillMaxSize()) {
        // A corrida de demonstração ocupa a tela toda: é ela que mostra do que o jogo se trata.
        // A cena sobe um pouco para o carro do jogador ficar acima dos botões.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFF1F2328))
            translate(top = -size.height * SCENE_SHIFT) {
                with(painter) { paint(render(size.width, size.height)) }
            }
            drawRect(
                Brush.verticalGradient(
                    0f to Color(0x661F2328),
                    0.22f to Color.Transparent,
                    0.55f to Color.Transparent,
                    // escurece até ficar sólido onde a cena termina (1 - SCENE_SHIFT)
                    (1f - SCENE_SHIFT) to Color(0xFF1F2328),
                    1f to Color(0xFF1F2328),
                ),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ConeCounter(progress.wallet.cones)
                Spacer(Modifier.weight(1f))
                RoundIconButton(
                    description = stringResource(R.string.settings),
                    onClick = { panel = HomePanel.SETTINGS },
                    icon = RoundIcon.SETTINGS,
                )
            }
            Spacer(Modifier.height(8.dp))
            // Logo do nome (tools/logo/gerar_logo_titulo.py).
            Image(
                painter = painterResource(R.drawable.logo_title),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.width(260.dp),
            )

            Spacer(Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
                if (progress.records.bestScore > 0) {
                    Pill(
                        "${stringResource(R.string.best)}: ${progress.records.bestScore}",
                        background = Color(0xCC1F2328),
                        color = Color(0xFFFAC775),
                        fontSize = 16,
                    )
                }
                PrimaryButton(stringResource(R.string.play), actions.onPlay)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(stringResource(R.string.garage), actions.onGarage, Modifier.weight(1f))
                    SecondaryButton(stringResource(R.string.missions), { panel = HomePanel.MISSIONS }, Modifier.weight(1f))
                }
                actions.onDailyChest?.let { open ->
                    Pill(
                        stringResource(R.string.daily_chest_video, DAILY_CHEST_CONES),
                        background = Amber400,
                        color = Ink,
                        fontSize = 15,
                        modifier = Modifier.clickable(role = Role.Button, onClick = open),
                    )
                }
            }
        }

        when (panel) {
            HomePanel.MISSIONS -> HomePanelSheet(onClose = { panel = HomePanel.NONE }) {
                MissionsCard(
                    missions = progress.missions.active,
                    progress = progress.missions.active.map { it.progress(null) },
                    onSwap = actions.onSwapMission,
                )
            }
            HomePanel.SETTINGS -> HomePanelSheet(onClose = { panel = HomePanel.NONE }) {
                SettingsCard(progress, actions, showPrivacy)
            }
            HomePanel.NONE -> Unit
        }
    }
}

/** Fundo escuro + cartão embaixo; tocar fora fecha. */
@Composable
private fun HomePanelSheet(onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x991F2328))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                // não deixa o toque dentro do cartão fechar o painel
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            content()
            SecondaryButton(stringResource(R.string.close), onClose)
        }
    }
}

@Composable
private fun SettingsCard(progress: Progress, actions: HomeActions, showPrivacy: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Text(stringResource(R.string.settings), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TogglePill(stringResource(R.string.music), progress.settings.music, actions.onMusic)
            TogglePill(stringResource(R.string.sounds), progress.settings.sounds, actions.onSounds)
            TogglePill(stringResource(R.string.vibration), progress.settings.vibration, actions.onVibration)
        }
        // Toque troca entre baixa, média e alta.
        val level = progress.settings.swipeSensitivity
        val levelName = stringResource(
            when (level) {
                0 -> R.string.sensitivity_low
                2 -> R.string.sensitivity_high
                else -> R.string.sensitivity_medium
            },
        )
        TogglePill(
            stringResource(R.string.swipe_sensitivity, levelName),
            checked = true,
            onToggle = { actions.onSwipeSensitivity((level + 1) % 3) },
        )
        if (showPrivacy) {
            TextButton(onClick = actions.onPrivacy) {
                Text(stringResource(R.string.privacy_options), color = Ink, fontWeight = FontWeight.Bold)
            }
        }
    }
}
