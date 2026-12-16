@file:Suppress("MagicNumber") // geometry measured on the 1536x2750 plate pictures, scaled to 572x1024

package fr.clrk.reveil.ui.ring

import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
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
import fr.clrk.reveil.display.SleeveText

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
    drawWarpedSleeve(spot, cover, label.text, label.blend)
    drawImage(assets.mask, dstSize = IntSize(PLATE_W.toInt(), PLATE_H.toInt()), blendMode = BlendMode.DstIn)
    drawContext.canvas.restore()
    drawContext.canvas.restore()
}

/** [aboveArt]: the text sits over the cover, so a one-line title starts a line lower to stay close to it. */
private data class SleeveLayout(
    val artSize: Float,
    val left: Float,
    val top: Float,
    val ruleY: Float,
    val textBaseY: Float,
    val aboveArt: Boolean = false,
)

private fun layoutOf(spot: SleeveSpot): SleeveLayout {
    if (spot == SleeveSpot.LEFT_WALL) {
        val size = SLEEVE_BOX * ART_FRACTION_LEFT
        val top = SLEEVE_BOX * ART_TOP_BELOW_TEXT
        return SleeveLayout(size, (SLEEVE_BOX - size) / 2f, top, top - SLEEVE_BOX * RULE_GAP, HEADER_TOP, aboveArt = true)
    }
    val size = SLEEVE_BOX * ART_FRACTION
    val top = SLEEVE_BOX * ART_TOP
    val ruleY = top + size + SLEEVE_BOX * RULE_GAP
    return SleeveLayout(size, (SLEEVE_BOX - size) / 2f, top, ruleY, ruleY)
}

private fun DrawScope.drawWarpedSleeve(spot: SleeveSpot, cover: Painter, text: SleeveText?, alpha: Float) {
    drawContext.canvas.nativeCanvas.withMatrix(perspectiveOf(spot)) {
        drawFramedArtwork(cover, text, layoutOf(spot), alpha)
    }
}

private fun DrawScope.drawFramedArtwork(cover: Painter, text: SleeveText?, layout: SleeveLayout, alpha: Float) {
    clipRect(layout.left, layout.top, layout.left + layout.artSize, layout.top + layout.artSize) {
        drawCoverSquare(cover, layout.left, layout.top, layout.artSize, alpha)
    }
    drawRect(
        color = Color(0xFF373430),
        topLeft = Offset(layout.left - 1f, layout.top - 1f),
        size = Size(layout.artSize + 2f, layout.artSize + 2f),
        alpha = alpha * 0.85f,
        style = Stroke(width = 1.6f),
    )
    drawHairline(layout.left, layout.artSize, layout.ruleY, alpha)
    if (text != null) drawSleeveTypography(text, layout, alpha)
}

private fun DrawScope.drawHairline(left: Float, artSize: Float, y: Float, alpha: Float) {
    drawLine(
        color = Color(0xFF6B655E),
        start = Offset(left, y),
        end = Offset(left + artSize * 0.28f, y),
        strokeWidth = 1.3f,
        alpha = alpha * 0.65f,
    )
}

/** The title on up to two lines, ended by « … » when still too long, then the subtitle on one line. */
private fun DrawScope.drawSleeveTypography(text: SleeveText, layout: SleeveLayout, alpha: Float) {
    val canvas = drawContext.canvas.nativeCanvas
    val maxWidth = layout.artSize
    val titlePaint = sleeveTextPaint(TITLE_SIZE, Typeface.BOLD, TITLE_COLOR, alpha)
    val lines = text.titleLines({ titlePaint.measureText(it) <= maxWidth })
    val baseY = layout.textBaseY + if (layout.aboveArt) (TITLE_LINES - lines.size) * TITLE_LINE else 0f
    lines.forEachIndexed { i, line ->
        val shown = TextUtils.ellipsize(line, titlePaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(shown, layout.left, baseY + TITLE_OFFSET + i * TITLE_LINE, titlePaint)
    }
    val sub = text.subtitle ?: return
    val subPaint = sleeveTextPaint(SUBTITLE_SIZE, Typeface.ITALIC, SUBTITLE_COLOR, alpha)
    val subtitle = TextUtils.ellipsize(sub, subPaint, maxWidth, TextUtils.TruncateAt.END).toString()
    canvas.drawText(subtitle, layout.left, baseY + SUBTITLE_OFFSET + (lines.size - 1) * TITLE_LINE, subPaint)
}

private fun sleeveTextPaint(size: Float, style: Int, argb: Int, alpha: Float) = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    textSize = size
    typeface = Typeface.create(Typeface.SERIF, style)
    color = argb
    this.alpha = (255 * alpha).toInt().coerceIn(0, 255)
    letterSpacing = 0.03f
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
private const val ART_FRACTION = 0.60f
private const val ART_FRACTION_LEFT = 0.50f
private const val ART_TOP = 0.085f
private const val ART_TOP_BELOW_TEXT = 0.31f
private const val HEADER_TOP = 16f
private const val RULE_GAP = 0.042f
private const val TITLE_SIZE = 16.5f
private const val SUBTITLE_SIZE = 12f
private const val TITLE_OFFSET = 21f
private const val SUBTITLE_OFFSET = 38f
private const val TITLE_LINE = 19f
private const val TITLE_LINES = 2
private const val TITLE_COLOR = 0xFF23201D.toInt()
private const val SUBTITLE_COLOR = 0xFF5A544C.toInt()
