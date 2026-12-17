package com.games.crazyhighway.ui.garage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.crazyhighway.R
import com.games.crazyhighway.core.CarCatalog
import com.games.crazyhighway.core.Wallet
import com.games.crazyhighway.core.render.DrawList
import com.games.crazyhighway.core.render.SceneBuilder
import com.games.crazyhighway.ui.ConeCounter
import com.games.crazyhighway.ui.ConeIcon
import com.games.crazyhighway.ui.PrimaryButton
import com.games.crazyhighway.ui.RoundIcon
import com.games.crazyhighway.ui.RoundIconButton
import com.games.crazyhighway.ui.SecondaryButton
import com.games.crazyhighway.ui.carNameRes
import com.games.crazyhighway.ui.render.DrawListPainter
import com.games.crazyhighway.ui.theme.Amber400
import com.games.crazyhighway.ui.theme.Blue600
import com.games.crazyhighway.ui.theme.Green600
import com.games.crazyhighway.ui.theme.Ink
import com.games.crazyhighway.ui.theme.Sky

@Composable
fun GarageScreen(
    wallet: Wallet,
    onBuy: (String) -> Wallet.BuyResult,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scene = remember { SceneBuilder() }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }
    GarageContent(
        wallet = wallet,
        render = { index, w, h -> scene.buildShowroom(CarCatalog.cars[index], w, h, 0.6f + time * 0.6f, time) },
        onBuy = onBuy,
        onSelect = onSelect,
        onBack = onBack,
    )
}

@Composable
fun GarageContent(
    wallet: Wallet,
    render: (Int, Float, Float) -> DrawList,
    onBuy: (String) -> Wallet.BuyResult,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    startIndex: Int = CarCatalog.cars.indexOfFirst { it.id == wallet.selected }.coerceAtLeast(0),
) {
    val cars = CarCatalog.cars
    var index by remember { mutableIntStateOf(startIndex) }
    var missing by remember { mutableIntStateOf(0) }
    val car = cars[index]
    val painter = remember { DrawListPainter() }

    fun move(delta: Int) {
        index = (index + delta + cars.size) % cars.size
        missing = 0
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Sky),
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .padding(top = 40.dp)
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total > 60f) move(-1) else if (total < -60f) move(1)
                        },
                    ) { _, dx -> total += dx }
                },
        ) {
            with(painter) { paint(render(index, size.width, size.height)) }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                RoundIconButton(stringResource(R.string.back), onBack, icon = RoundIcon.BACK)
                Text(stringResource(R.string.garage), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
                ConeCounter(wallet.cones)
            }
            Spacer(Modifier.weight(1f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                RoundIconButton(stringResource(R.string.previous_car), { move(-1) }, icon = RoundIcon.LEFT)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(carNameRes(car.id)), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
                    Text("${index + 1} / ${cars.size}", fontSize = 14.sp, color = Blue600)
                }
                RoundIconButton(stringResource(R.string.next_car), { move(1) }, icon = RoundIcon.RIGHT)
            }
            Spacer(Modifier.height(20.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
            ) {
                when {
                    wallet.selected == car.id -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Green600),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.in_use), fontWeight = FontWeight.Bold, color = Green600, fontSize = 18.sp)
                        }
                    }
                    wallet.owns(car.id) -> PrimaryButton(stringResource(R.string.use_car), { onSelect(car.id) }, color = Blue600)
                    else -> {
                        PrimaryButton(
                            stringResource(R.string.unlock, car.price),
                            onClick = {
                                when (val r = onBuy(car.id)) {
                                    is Wallet.BuyResult.NotEnough -> missing = r.missing
                                    else -> missing = 0
                                }
                            },
                            color = Amber400,
                        )
                        if (missing > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConeIcon()
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.missing_cones, missing), color = Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                SecondaryButton(stringResource(R.string.back), onBack)
            }
        }
    }
}
