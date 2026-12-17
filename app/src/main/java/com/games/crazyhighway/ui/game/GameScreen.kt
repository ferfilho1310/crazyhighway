package com.games.crazyhighway.ui.game

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import kotlin.math.abs
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.games.crazyhighway.R
import com.games.crazyhighway.core.render.DrawList
import com.games.crazyhighway.data.RunResult
import com.games.crazyhighway.ui.ConeCounter
import com.games.crazyhighway.ui.Pill
import com.games.crazyhighway.ui.PrimaryButton
import com.games.crazyhighway.ui.RoundIcon
import com.games.crazyhighway.ui.RoundIconButton
import com.games.crazyhighway.ui.SecondaryButton
import com.games.crazyhighway.ui.StatRow
import com.games.crazyhighway.ui.render.DrawListPainter
import com.games.crazyhighway.data.swipeStepDpFor
import com.games.crazyhighway.ui.theme.Amber100
import com.games.crazyhighway.ui.theme.Amber400
import com.games.crazyhighway.ui.theme.Green600
import com.games.crazyhighway.ui.theme.Ink
import com.games.crazyhighway.ui.theme.Red500
import com.games.crazyhighway.ui.welcomeRes
import com.games.crazyhighway.ui.MissionsCard
import com.games.crazyhighway.ui.missionText
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun GameScreen(vm: GameViewModel, onHome: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val rewardedReady by vm.rewardedReady.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val haptics = LocalHapticFeedback.current
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(vm) {
        vm.restart()
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) vm.frame((now - last) / 1_000_000_000f)
                last = now
                frameTick = now
            }
            val haptic = vm.controller.takeHaptic()
            if (haptic != null && vm.vibration) {
                haptics.performHapticFeedback(
                    if (haptic == Haptic.HEAVY) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                )
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.pause() }

    GameContent(
        ui = ui,
        render = { w, h ->
            frameTick // lido aqui para redesenhar a cada quadro sem recompor
            vm.controller.render(w, h)
        },
        onPress = vm::press,
        swipeStepDp = vm.swipeStepDp,
        onPause = vm::pause,
        onResume = vm::resume,
        onHome = onHome,
        rewardedReady = rewardedReady,
        onRevive = { activity?.let(vm::revive) },
        onDouble = { activity?.let(vm::doubleCones) },
        onGameOverRestart = { vm.leaveGameOver(activity) { vm.restart() } },
        onGameOverHome = { vm.leaveGameOver(activity, onHome) },
    )
}

/** Conteúdo da tela do jogo, separado para os previews. */
@Composable
fun GameContent(
    ui: GameUiState,
    render: (Float, Float) -> DrawList,
    onPress: (Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onHome: () -> Unit,
    rewardedReady: Boolean = false,
    onRevive: () -> Unit = {},
    onDouble: () -> Unit = {},
    onGameOverRestart: () -> Unit = {},
    onGameOverHome: () -> Unit = onHome,
    /** Quanto arrastar o dedo (dp) para trocar uma faixa. */
    swipeStepDp: Int = swipeStepDpFor(1),
) {
    val painter = remember { DrawListPainter() }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(swipeStepDp) {
                    // Deslize o dedo para os lados: a cada [step] de arrasto o carro troca uma
                    // faixa, na hora, sem esperar soltar. Dá para atravessar duas faixas num
                    // arrasto só. Toque parado não faz nada, e arrasto mais vertical que
                    // horizontal também não (evita troca sem querer).
                    val step = swipeStepDp.dp.toPx()
                    val anchors = HashMap<PointerId, Float>()
                    val anchorsY = HashMap<PointerId, Float>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                if (change.changedToDown()) {
                                    anchors[change.id] = change.position.x
                                    anchorsY[change.id] = change.position.y
                                }
                                val anchor = anchors[change.id] ?: continue
                                val dx = change.position.x - anchor
                                val dy = change.position.y - (anchorsY[change.id] ?: change.position.y)
                                if (abs(dx) >= step && abs(dx) >= abs(dy)) {
                                    val dir = if (dx > 0f) 1 else -1
                                    onPress(dir)
                                    anchors[change.id] = anchor + dir * step
                                    anchorsY[change.id] = change.position.y
                                }
                                if (change.changedToUp()) {
                                    anchors.remove(change.id)
                                    anchorsY.remove(change.id)
                                }
                                change.consume()
                            }
                        }
                    }
                },
        ) {
            val list = render(size.width, size.height)
            with(painter) { paint(list) }
        }

        Hud(ui, onPause)

        when (ui.phase) {
            GamePhase.PAUSED -> PauseOverlay(ui, onResume, onHome)
            GamePhase.OVER -> ui.result?.let {
                GameOverOverlay(
                    result = it,
                    fell = ui.fell,
                    canRevive = rewardedReady && ui.canRevive,
                    recordGap = ui.recordGap,
                    bonusCones = if (rewardedReady && !ui.doubled) ui.bonusCones else 0,
                    onRevive = onRevive,
                    onDouble = onDouble,
                    onRestart = onGameOverRestart,
                    onHome = onGameOverHome,
                )
            }
            else -> Unit
        }
        if (ui.countdown > 0) {
            Text(
                text = ui.countdown.toString(),
                fontSize = 96.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                style = TextStyle(shadow = Shadow(Color(0x99000000), blurRadius = 12f)),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun Hud(ui: GameUiState, onPause: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        Text(
            text = ui.score.toString(),
            fontSize = 48.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            style = TextStyle(shadow = Shadow(Color(0x88000000), blurRadius = 8f)),
            modifier = Modifier.align(Alignment.TopStart),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            ConeCounter(ui.cones)
            Spacer(Modifier.width(10.dp))
            if (ui.phase == GamePhase.RUNNING) {
                RoundIconButton(
                    description = stringResource(R.string.pause),
                    onClick = onPause,
                    icon = RoundIcon.PAUSE,
                    modifier = Modifier.shadow(4.dp, RoundedCornerShape(50)),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp),
        ) {
            ui.terrainBanner?.let { Pill(stringResource(it.welcomeRes()), fontSize = 18) }
            if (ui.nearMiss) {
                Spacer(Modifier.height(12.dp))
                Pill(stringResource(R.string.near_miss), background = Amber400, color = Ink, fontSize = 18)
            }
            ui.missionDone?.let {
                Spacer(Modifier.height(12.dp))
                Pill(
                    "${stringResource(R.string.mission_done)} ${missionText(it)}",
                    background = Green600,
                    color = Color.White,
                    fontSize = 14,
                )
            }
        }
        if (ui.showHint) {
            Pill(
                stringResource(R.string.tap_hint),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
                fontSize = 14,
            )
        }
    }
}

@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) {
                // bloqueia os toques no jogo por baixo
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            }
            .safeDrawingPadding()
            .padding(24.dp),
    ) { content() }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) { content() }
}

@Composable
private fun PauseOverlay(ui: GameUiState, onResume: () -> Unit, onHome: () -> Unit) {
    Scrim {
        Card {
            Text(stringResource(R.string.paused), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Ink)
            if (ui.missions.isNotEmpty()) {
                MissionsCard(ui.missions, ui.missionProgress, modifier = Modifier.border(1.dp, Color(0xFFE8E6E1), RoundedCornerShape(20.dp)))
            }
            PrimaryButton(stringResource(R.string.resume), onResume)
            SecondaryButton(stringResource(R.string.home), onHome)
        }
    }
}

@Composable
private fun GameOverOverlay(
    result: RunResult,
    fell: Boolean,
    canRevive: Boolean,
    recordGap: Int,
    /** Cones do premiado; 0 = botão escondido. */
    bonusCones: Int,
    onRevive: () -> Unit,
    onDouble: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
) {
    Scrim {
        Card {
            Text(
                stringResource(if (fell) R.string.fell_in_hole else R.string.crashed),
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = Red500,
                textAlign = TextAlign.Center,
            )
            if (result.records.anyNew) {
                Pill(stringResource(R.string.new_record), background = Amber400, color = Ink)
            }
            Column(Modifier.fillMaxWidth()) {
                StatRow(stringResource(R.string.score), result.stats.score.toString(), highlight = result.records.newBestScore)
                StatRow(
                    stringResource(R.string.distance),
                    stringResource(R.string.meters, result.stats.distance.toInt()),
                    highlight = result.records.newBestDistance,
                )
                StatRow(stringResource(R.string.cones), "+${result.stats.cones}", highlight = result.records.newBestCones)
                StatRow(stringResource(R.string.record), result.records.records.bestScore.toString())
            }
            if (result.missionsCompleted.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEAF3DE))
                        .padding(12.dp),
                ) {
                    Text(
                        stringResource(R.string.missions_reward, result.missionReward),
                        fontWeight = FontWeight.Black,
                        color = Green600,
                        fontSize = 16.sp,
                    )
                    for (m in result.missionsCompleted) {
                        Text("✓ ${missionText(m)}", fontSize = 14.sp, color = Ink)
                    }
                }
            }
            Text(
                stringResource(R.string.total_cones, result.totalCones),
                fontSize = 14.sp,
                color = Color(0xFF5E5E5E),
                textAlign = TextAlign.Center,
            )
            if (canRevive && recordGap > 0) {
                // Perto do recorde é quando "continuar" mais vale a pena.
                Pill(stringResource(R.string.record_gap, recordGap), background = Amber100, color = Ink, fontSize = 16)
            }
            if (canRevive) {
                PrimaryButton(stringResource(R.string.revive_video), onRevive, color = Green600)
            }
            if (bonusCones > 0) {
                SecondaryButton(stringResource(R.string.bonus_cones_video, bonusCones), onDouble)
            }
            PrimaryButton(stringResource(R.string.play_again), onRestart)
            SecondaryButton(stringResource(R.string.home), onHome)
        }
    }
}

