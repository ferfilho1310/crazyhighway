package com.games.crazyhighway.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.crazyhighway.R
import com.games.crazyhighway.core.Terrain
import com.games.crazyhighway.ui.theme.Cone
import com.games.crazyhighway.ui.theme.Ink
import com.games.crazyhighway.ui.theme.Red500

@StringRes
fun Terrain.welcomeRes(): Int = when (this) {
    Terrain.BEACH -> R.string.terrain_beach
    Terrain.CITY -> R.string.terrain_city
    Terrain.DESERT -> R.string.terrain_desert
    Terrain.SNOW -> R.string.terrain_snow
    Terrain.NIGHT -> R.string.terrain_night
}

@StringRes
fun carNameRes(id: String): Int = when (id) {
    "hatch_azul" -> R.string.car_hatch_azul
    "picape" -> R.string.car_picape
    "taxi" -> R.string.car_taxi
    "esportivo" -> R.string.car_esportivo
    "viatura" -> R.string.car_viatura
    "van_retro" -> R.string.car_van_retro
    "supercarro" -> R.string.car_supercarro
    else -> R.string.car_popular
}

/** Texto sobre o jogo sempre dentro de uma pílula sólida. */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Color.White,
    color: Color = Ink,
    fontSize: Int = 16,
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Ícone de cone desenhado em vetor. */
@Composable
fun ConeIcon(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.05f)
            lineTo(w * 0.85f, h * 0.85f)
            lineTo(w * 0.15f, h * 0.85f)
            close()
        }
        drawPath(path, Cone)
        drawRect(Color.White, topLeft = Offset(w * 0.32f, h * 0.45f), size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.12f))
        drawRect(Color(0xFFC85A18), topLeft = Offset(w * 0.05f, h * 0.85f), size = androidx.compose.ui.geometry.Size(w * 0.9f, h * 0.12f))
    }
}

/** Pílula com o ícone de cone e a quantidade. */
@Composable
fun ConeCounter(count: Int, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC1F2328))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        ConeIcon()
        Spacer(Modifier.width(6.dp))
        Text(count.toString(), color = Color(0xFFFAC775), fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Botão redondo flutuante (voltar, pausar), desenhado em vetor e centralizado. */
@Composable
fun RoundIconButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: RoundIcon,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (icon) {
                RoundIcon.BACK -> {
                    val p = Path().apply {
                        moveTo(w * 0.55f, h * 0.18f)
                        lineTo(w * 0.22f, h * 0.5f)
                        lineTo(w * 0.55f, h * 0.82f)
                        moveTo(w * 0.24f, h * 0.5f)
                        lineTo(w * 0.86f, h * 0.5f)
                    }
                    drawPath(p, Ink, style = stroke)
                }
                RoundIcon.PAUSE -> {
                    drawLine(Ink, Offset(w * 0.32f, h * 0.18f), Offset(w * 0.32f, h * 0.82f), strokeWidth = w * 0.18f, cap = StrokeCap.Round)
                    drawLine(Ink, Offset(w * 0.68f, h * 0.18f), Offset(w * 0.68f, h * 0.82f), strokeWidth = w * 0.18f, cap = StrokeCap.Round)
                }
                RoundIcon.SETTINGS -> {
                    // Engrenagem: anel + 8 dentes.
                    val c = Offset(w / 2f, h / 2f)
                    for (k in 0 until 8) {
                        val ang = k * (Math.PI / 4).toFloat()
                        val dx = kotlin.math.cos(ang)
                        val dy = kotlin.math.sin(ang)
                        drawLine(
                            Ink,
                            Offset(c.x + dx * w * 0.30f, c.y + dy * h * 0.30f),
                            Offset(c.x + dx * w * 0.46f, c.y + dy * h * 0.46f),
                            strokeWidth = w * 0.16f,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(Ink, radius = w * 0.30f, center = c)
                    drawCircle(Color.White, radius = w * 0.12f, center = c)
                }
                RoundIcon.LEFT, RoundIcon.RIGHT -> {
                    val dir = if (icon == RoundIcon.LEFT) 1f else -1f
                    val cx = w / 2f
                    val p = Path().apply {
                        moveTo(cx + dir * w * 0.18f, h * 0.15f)
                        lineTo(cx - dir * w * 0.18f, h * 0.5f)
                        lineTo(cx + dir * w * 0.18f, h * 0.85f)
                    }
                    drawPath(p, Ink, style = stroke)
                }
            }
        }
    }
}

enum class RoundIcon { BACK, PAUSE, LEFT, RIGHT, SETTINGS }

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Red500) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Linha "rótulo ........ valor" dos cartões de resultado. */
@Composable
fun StatRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(label, fontSize = 16.sp, color = Color(0xFF5E5E5E))
        Text(
            value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) Red500 else Ink,
        )
    }
}
