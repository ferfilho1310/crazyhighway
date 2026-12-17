package com.games.crazyhighway.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.crazyhighway.R
import com.games.crazyhighway.core.Mission
import com.games.crazyhighway.core.MissionType
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.ui.theme.Amber100
import com.games.crazyhighway.ui.theme.Amber400
import com.games.crazyhighway.ui.theme.Green600
import com.games.crazyhighway.ui.theme.Ink

@StringRes
fun Terrain.nameRes(): Int = when (this) {
    Terrain.BEACH -> R.string.name_beach
    Terrain.CITY -> R.string.name_city
    Terrain.DESERT -> R.string.name_desert
    Terrain.SNOW -> R.string.name_snow
    Terrain.NIGHT -> R.string.name_night
}

/** Texto da missão, no idioma do aparelho. */
@Composable
fun missionText(m: Mission): String {
    val t = m.target
    return when (m.type) {
        MissionType.DISTANCE_RUN -> stringResource(R.string.mission_distance_run, t)
        MissionType.DISTANCE_TOTAL -> stringResource(R.string.mission_distance_total, t / 1000)
        MissionType.CONES_RUN -> stringResource(R.string.mission_cones_run, t)
        MissionType.OVERTAKES_RUN -> stringResource(R.string.mission_overtakes_run, t)
        MissionType.NEAR_MISS_RUN -> pluralStringResource(R.plurals.mission_near_miss_run, t, t)
        MissionType.TRUCKS_TOTAL -> stringResource(R.string.mission_trucks_total, t)
        MissionType.REACH_TERRAIN -> {
            val name = stringResource(Terrain.forIndex(t).nameRes())
            val lap = t / Terrain.entries.size + 1
            if (lap > 1) stringResource(R.string.mission_reach_terrain_lap, name, lap)
            else stringResource(R.string.mission_reach_terrain, name)
        }
        MissionType.NO_CHANGE_RUN -> stringResource(R.string.mission_no_change_run, t)
        MissionType.CROSS_DESERT -> pluralStringResource(R.plurals.mission_cross_desert, t, t)
    }
}

/**
 * Cartão com as 3 missões e o progresso. [onSwap] (opcional) mostra o botão
 * "Trocar" com o anúncio premiado.
 */
@Composable
fun MissionsCard(
    missions: List<Mission>,
    progress: List<Int>,
    modifier: Modifier = Modifier,
    onSwap: ((Int) -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(stringResource(R.string.missions), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Ink)
        missions.forEachIndexed { i, m ->
            val p = progress.getOrElse(i) { 0 }.coerceIn(0, m.target)
            val done = p >= m.target
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        missionText(m),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (done) Green600 else Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    ConeIcon(size = 14.dp)
                    Text("+${m.reward}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { p / m.target.toFloat() },
                        color = if (done) Green600 else Amber400,
                        trackColor = Amber100,
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("$p/${m.target}", fontSize = 12.sp, color = Color(0xFF5E5E5E))
                    if (onSwap != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.swap_video),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Green600)
                                .clickable(role = Role.Button) { onSwap(i) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Botão liga/desliga em forma de pílula (música, sons, vibração). */
@Composable
fun TogglePill(label: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = if (checked) Color.White else Ink,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (checked) Green600 else Color.White)
            .clickable(role = Role.Switch) { onToggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}
