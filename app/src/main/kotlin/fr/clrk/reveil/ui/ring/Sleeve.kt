@file:Suppress("MagicNumber") // geometry measured on the 1536x2750 plate pictures, scaled to 572x1024

package fr.clrk.reveil.ui.ring

import android.graphics.Matrix
import androidx.compose.runtime.Composable
import androidx.core.graphics.withMatrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntSize
import fr.clrk.reveil.R
import fr.clrk.reveil.display.CoverCrop
import fr.clrk.reveil.display.SleeveSpot

/** Occlusion mask (turntable in front of the sleeve) and optional sunlit rain patch for one [SleeveSpot]. */
internal class Sleeve(val mask: ImageBitmap, val rainSun: ImageBitmap?)

@Composable
internal fun sleeveAssets(spot: SleeveSpot): Sleeve = when (spot) {
    SleeveSpot.RIGHT_WALL -> Sleeve(
        ImageBitmap.imageResource(R.drawable.sleeve_mask_droite),
        ImageBitmap.imageResource(R.drawable.sleeve_sun_droite),
    )
    SleeveSpot.LEFT_WALL -> Sleeve(ImageBitmap.imageResource(R.drawable.sleeve_mask_gauche), null)
    SleeveSpot.FLAT -> Sleeve(
        ImageBitmap.imageResource(R.drawable.sleeve_mask_plat),
        ImageBitmap.imageResource(R.drawable.sleeve_sun_plat),
    )
}

/**
 * Prints the track cover onto the blank matte cardboard sleeve in perspective, using Multiply blend so
 * the photographed sunlight, window bars, snowflake and frost shadows fall naturally across the artwork.
 * Framed inset layout (~62% width) keeps generous off-white cardboard margins and stays clear of the turntable.
 */
internal fun DrawScope.sleeveCover(spot: SleeveSpot, assets: Sleeve, label: Label) {
    val cover = label.cover ?: return
    val bounds = Rect(0f, 0f, PLATE_W, PLATE_H)
    drawContext.canvas.saveLayer(bounds, Paint().apply { blendMode = BlendMode.Multiply })
    drawContext.canvas.saveLayer(bounds, Paint())
    drawWarpedSleeve(spot, cover, label.blend)
    drawImage(assets.mask, dstSize = IntSize(PLATE_W.toInt(), PLATE_H.toInt()), blendMode = BlendMode.DstIn)
    drawContext.canvas.restore()
    drawContext.canvas.restore()
}

private fun DrawScope.drawWarpedSleeve(spot: SleeveSpot, cover: Painter, alpha: Float) {
    drawContext.canvas.nativeCanvas.withMatrix(perspectiveOf(spot)) {
        drawFramedArtwork(cover, alpha)
    }
}

private fun DrawScope.drawFramedArtwork(cover: Painter, alpha: Float) {
    val artSize = SLEEVE_BOX * ART_FRACTION
    val left = (SLEEVE_BOX - artSize) / 2f
    val top = SLEEVE_BOX * ART_TOP
    clipRect(left, top, left + artSize, top + artSize) {
        drawCoverSquare(cover, left, top, artSize, alpha)
    }
    drawRect(
        color = Color(0xFF373430),
        topLeft = Offset(left - 1f, top - 1f),
        size = Size(artSize + 2f, artSize + 2f),
        alpha = alpha * 0.85f,
        style = Stroke(width = 1.6f),
    )
    drawLine(
        color = Color(0xFF6B655E),
        start = Offset(left, top + artSize + SLEEVE_BOX * RULE_GAP),
        end = Offset(left + artSize * 0.34f, top + artSize + SLEEVE_BOX * RULE_GAP),
        strokeWidth = 1.4f,
        alpha = alpha * 0.65f,
    )
}

private fun DrawScope.drawCoverSquare(cover: Painter, left: Float, top: Float, side: Float, alpha: Float) {
    val known = cover.intrinsicSize.isSpecified && cover.intrinsicSize.minDimension > 0f
    val image = if (known) cover.intrinsicSize else Size(1f, 1f)
    val crop = CoverCrop.of(image.width, image.height)
    val k = side / crop.side
    translate(left - crop.x * k, top - crop.y * k) {
        with(cover) { draw(Size(image.width * k, image.height * k), alpha) }
    }
}

private fun perspectiveOf(spot: SleeveSpot): Matrix {
    val src = floatArrayOf(0f, 0f, SLEEVE_BOX, 0f, SLEEVE_BOX, SLEEVE_BOX, 0f, SLEEVE_BOX)
    val dst = quadOf(spot)
    return Matrix().apply { setPolyToPoly(src, 0, dst, 0, 4) }
}

private fun quadOf(spot: SleeveSpot): FloatArray = when (spot) {
    SleeveSpot.RIGHT_WALL -> floatArrayOf(348.2f, 361.6f, 543.8f, 442.0f, 489.7f, 683.3f, 300.2f, 591.7f)
    SleeveSpot.LEFT_WALL -> floatArrayOf(36.9f, 474.4f, 232.0f, 383.2f, 294.6f, 616.3f, 102.0f, 706.4f)
    SleeveSpot.FLAT -> floatArrayOf(262.2f, 742.1f, 525.1f, 820.0f, 428.7f, 987.5f, 141.1f, 900.8f)
}

private const val SLEEVE_BOX = 300f
private const val ART_FRACTION = 0.62f
private const val ART_TOP = 0.12f
private const val RULE_GAP = 0.055f
