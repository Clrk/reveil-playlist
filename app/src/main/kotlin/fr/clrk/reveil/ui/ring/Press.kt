package fr.clrk.reveil.ui.ring

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform

/** The record gives a little under the finger at [press]: its label and marks shift towards it. */
internal fun lean(press: Offset?): Offset {
    val (across, down) = press?.let { RECORD.lean(it.x, it.y) } ?: return Offset.Zero
    return Offset(across, down)
}

/** The soft shadow of the hand on the record, lying flat on it and never spilling off its edge. */
internal fun DrawScope.fingerShade(at: Offset) {
    withTransform({
        translate(RECORD.x, RECORD.y)
        scale(1f, RECORD.squash, Offset.Zero)
    }) {
        val spot = Offset(at.x - RECORD.x, (at.y - RECORD.y) / RECORD.squash)
        val shade = Brush.radialGradient(listOf(Color.Black.copy(alpha = SHADE), Color.Transparent), spot, SHADE_R)
        clipPath(Path().apply { addOval(Rect(Offset.Zero, DISC_R)) }) { drawCircle(shade, SHADE_R, spot) }
    }
}

private const val SHADE = 0.4f
private const val SHADE_R = 38f

/** The vinyl as drawn, a little smaller than the zone a fingertip can hold. */
private const val DISC_R = 97f
