package com.games.crazyhighway.ui.render

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.games.crazyhighway.core.render.DrawList

/**
 * Pinta a [DrawList] montada pelo core. Reaproveita um único [Path]:
 * nenhum objeto é criado por polígono.
 */
class DrawListPainter {
    private val path = Path()

    fun DrawScope.paint(list: DrawList) {
        drawRect(Color(list.backgroundColor))
        for (i in 0 until list.size) {
            val n = list.counts[i]
            path.reset()
            path.moveTo(list.pointX(i, 0), list.pointY(i, 0))
            for (k in 1 until n) path.lineTo(list.pointX(i, k), list.pointY(i, k))
            path.close()
            drawPath(path, Color(list.colors[i]))
        }
    }
}
