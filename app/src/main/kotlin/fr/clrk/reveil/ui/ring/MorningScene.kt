@file:Suppress("MagicNumber") // geometry measured on the plate pictures

package fr.clrk.reveil.ui.ring

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import fr.clrk.reveil.R
import fr.clrk.reveil.display.ArmPose
import fr.clrk.reveil.display.CoverCrop
import fr.clrk.reveil.display.LightStage
import fr.clrk.reveil.display.Platter
import fr.clrk.reveil.display.DropShadow
import fr.clrk.reveil.display.RainRunner
import fr.clrk.reveil.display.RainRunners
import fr.clrk.reveil.display.Sky
import fr.clrk.reveil.display.SleeveRain
import fr.clrk.reveil.display.SleeveSpot
import fr.clrk.reveil.display.SleeveText

/** Plate size of the Gemini pictures, and the x the screen is centred on (the turntable). */
internal const val PLATE_W = 572f
internal const val PLATE_H = 1024f
internal const val FOCUS_X = 310f

/** The six pictures share one framing: night, then a lit picture per sky (sun = pink, then gold on top). */
private class Plates(
    val night: ImageBitmap,
    val pink: ImageBitmap,
    val gold: ImageBitmap,
    val weather: Map<Sky, ImageBitmap>,
    val rainPatch: ImageBitmap,
    val sleeve: Sleeve?,
)

private data class PlateIds(
    val night: Int,
    val pink: Int,
    val gold: Int,
    val rain: Int,
    val snow: Int,
    val cloudy: Int,
    val frost: Int,
)

private fun plateIdsOf(spot: SleeveSpot?): PlateIds = when (spot) {
    null -> PlateIds(
        R.drawable.scene_nuit, R.drawable.scene_rose, R.drawable.scene_dore,
        R.drawable.scene_averse, R.drawable.scene_neige, R.drawable.scene_nuages, R.drawable.scene_gel,
    )
    SleeveSpot.RIGHT_WALL -> PlateIds(
        R.drawable.scene_droite_nuit, R.drawable.scene_droite_rose, R.drawable.scene_droite_dore,
        R.drawable.scene_droite_averse, R.drawable.scene_droite_neige, R.drawable.scene_droite_nuages, R.drawable.scene_droite_gel,
    )
    SleeveSpot.LEFT_WALL -> PlateIds(
        R.drawable.scene_gauche_nuit, R.drawable.scene_gauche_rose, R.drawable.scene_gauche_dore,
        R.drawable.scene_gauche_averse, R.drawable.scene_gauche_neige, R.drawable.scene_gauche_nuages, R.drawable.scene_gauche_gel,
    )
    SleeveSpot.FLAT -> PlateIds(
        R.drawable.scene_plat_nuit, R.drawable.scene_plat_rose, R.drawable.scene_plat_dore,
        R.drawable.scene_plat_averse, R.drawable.scene_plat_neige, R.drawable.scene_plat_nuages, R.drawable.scene_plat_gel,
    )
}

@Composable
private fun plates(spot: SleeveSpot?): Plates {
    val ids = plateIdsOf(spot)
    return Plates(
        ImageBitmap.imageResource(ids.night),
        ImageBitmap.imageResource(ids.pink),
        ImageBitmap.imageResource(ids.gold),
        mapOf(
            Sky.RAIN to ImageBitmap.imageResource(ids.rain),
            Sky.SNOW to ImageBitmap.imageResource(ids.snow),
            Sky.CLOUDY to ImageBitmap.imageResource(ids.cloudy),
            Sky.FROST to ImageBitmap.imageResource(ids.frost),
        ),
        ImageBitmap.imageResource(R.drawable.rain_patch),
        spot?.let { sleeveAssets(it) },
    )
}

/**
 * What the room shows: today's [sky] lit to [light]; the record label is the track [cover] turned by [spin] degrees;
 * the tonearm follows [arm]; [seconds] since the ring started slides the rain drop shadows;
 * [sleeve] places a blank vinyl sleeve in the room (null = no sleeve) onto which the track cover is printed;
 * [press] is where a finger presses the record, in plate coordinates: the record gives a little under it.
 */
data class SceneState(
    val light: LightStage,
    val sky: Sky,
    val cover: Label,
    val spin: Float,
    val arm: ArmPose,
    val seconds: Float = 0f,
    val sleeve: SleeveSpot? = null,
    val press: Offset? = null,
)

/** The record label: the track [cover], set down in a fade over the [previous] one while [blend] goes 0 to 1. */
data class Label(
    val cover: Painter?,
    val previous: Painter? = null,
    val blend: Float = 1f,
    val text: SleeveText? = null,
)

/** The room at dawn: the night picture, lit up by the morning picture of today's sky as the light rises. */
@Composable
fun MorningScene(state: SceneState, modifier: Modifier) {
    val plates = plates(state.sleeve)
    Canvas(modifier) {
        val scale = size.height / PLATE_H
        translate(left = size.width / 2 - FOCUS_X * scale) {
            scale(scale, pivot = Offset.Zero) { room(plates, state) }
        }
    }
}

private fun DrawScope.room(plates: Plates, state: SceneState) {
    val light = state.light
    val sunny = state.sky == Sky.CLEAR
    plate(plates.night)
    drawSleeve(plates, state)
    label(state.cover, state.spin, NIGHT_LABEL, lean(state.press))
    if (sunny) plate(plates.pink, light.glow * PINK_GLOW)
    if (light.sunPatch > 0f) lit(light, sunny) { litRoom(plates, state, sunny) }
    state.press?.let { fingerShade(it) }
    tonearm(state.arm, light.sunPatch)
}

private fun DrawScope.litRoom(plates: Plates, state: SceneState, sunny: Boolean) {
    plate(plates.weather[state.sky] ?: plates.pink)
    if (sunny) plate(plates.gold, state.light.gold)
    drawSleeve(plates, state)
    label(state.cover, state.spin, 1f, lean(state.press))
    if (state.sky == Sky.RAIN) rainShadows(plates, state.sleeve, state.seconds)
}

private fun DrawScope.drawSleeve(plates: Plates, state: SceneState) {
    val spot = state.sleeve ?: return
    val assets = plates.sleeve ?: return
    sleeveCover(spot, assets, state.cover)
}

/**
 * Most drop shadows are baked in true 3D perspective on the rainy plate; a few moving drops run in jerks,
 * leaving droplets that fade. Horizontal surfaces run up-left; a vertical sunlit sleeve runs downward.
 */
private fun DrawScope.rainShadows(plates: Plates, spot: SleeveSpot?, seconds: Float) {
    val horizSun = plates.sleeve?.rainSun?.takeIf { spot?.rain == SleeveRain.HORIZONTAL }
    drawRainLayer(RainRunners.at(seconds), RainRunner.RUN_DEGREES, plates.rainPatch, horizSun)
    val vertSun = plates.sleeve?.rainSun?.takeIf { spot?.rain == SleeveRain.VERTICAL } ?: return
    drawRainLayer(RainRunners.verticalAt(seconds), RainRunner.VERTICAL_DEGREES, vertSun, null)
}

private fun DrawScope.drawRainLayer(
    runners: List<DropShadow>,
    angle: Float,
    patch: ImageBitmap,
    extraPatch: ImageBitmap?,
) {
    val bounds = Rect(0f, 0f, PLATE_W, PLATE_H)
    drawContext.canvas.saveLayer(bounds, Paint().apply { blendMode = BlendMode.Multiply })
    runners.forEach { dropShadow(it, angle) }
    clipToPatches(patch, extraPatch)
    drawContext.canvas.restore()
}

private fun DrawScope.clipToPatches(patch: ImageBitmap, extra: ImageBitmap?) {
    val dst = IntSize(PLATE_W.toInt(), PLATE_H.toInt())
    if (extra == null) {
        drawImage(patch, dstSize = dst, blendMode = BlendMode.DstIn)
        return
    }
    val bounds = Rect(0f, 0f, PLATE_W, PLATE_H)
    drawContext.canvas.saveLayer(bounds, Paint().apply { blendMode = BlendMode.DstIn })
    drawImage(patch, dstSize = dst)
    drawImage(extra, dstSize = dst)
    drawContext.canvas.restore()
}

/** A fine optical cast drop shadow matching the window droplet size: soft core and subtle shadow ring. */
private fun DrawScope.dropShadow(drop: DropShadow, angle: Float) {
    val ring = DROP_SHADE.copy(alpha = drop.opacity * 0.55f)
    val r = drop.radius * 0.85f
    val brush = Brush.radialGradient(
        0f to Color.Transparent,
        0.28f to ring.copy(alpha = drop.opacity * 0.16f),
        0.58f to ring,
        0.85f to ring.copy(alpha = drop.opacity * 0.25f),
        1f to Color.Transparent,
        center = Offset.Zero,
        radius = r,
    )
    withTransform({
        translate(drop.x, drop.y)
        rotate(angle, Offset.Zero)
        scale(drop.stretch, 1f, Offset.Zero)
    }) { drawCircle(brush, r, Offset.Zero) }
}

private val DROP_SHADE = Color(0xFF7A6152)

/** Direction the shadows run in, toward the window (left and a little up), in degrees. */

/** The lit picture fades in while the sun patch enters from the window side (only with sun). */
private fun DrawScope.lit(light: LightStage, sweep: Boolean, content: DrawScope.() -> Unit) {
    val bounds = Rect(0f, 0f, PLATE_W, PLATE_H)
    drawContext.canvas.saveLayer(bounds, Paint().apply { alpha = light.sunPatch })
    content()
    if (sweep) drawRect(sweepBrush(light.sweep), size = Size(PLATE_W, PLATE_H), blendMode = BlendMode.DstIn)
    drawContext.canvas.restore()
}

private fun sweepBrush(edge: Float): Brush {
    val from = (edge - SWEEP_SOFT).coerceIn(0f, 1f)
    val to = (edge + SWEEP_SOFT).coerceIn(from, 1f)
    return Brush.linearGradient(
        0f to Color.Black, from to Color.Black, to to Color.Transparent, 1f to Color.Transparent,
        start = Offset(SWEEP_X0, SWEEP_Y0), end = Offset(SWEEP_X1, SWEEP_Y1),
    )
}

private fun DrawScope.plate(image: ImageBitmap, alpha: Float = 1f) =
    drawImage(image, dstSize = IntSize(PLATE_W.toInt(), PLATE_H.toInt()), alpha = alpha)

/** The record label is an ellipse on the tilted platter: draw the cover in a circle, squashed and spun. */
private fun DrawScope.label(label: Label, spin: Float, brightness: Float, lean: Offset) {
    withTransform({
        translate(LABEL_X + lean.x, LABEL_Y + lean.y)
        rotate(LABEL_TILT, Offset.Zero)
        scale(1f, LABEL_SQUASH, Offset.Zero)
        rotate(spin, Offset.Zero)
    }) {
        grooves(brightness)
        val circle = Path().apply { addOval(Rect(Offset.Zero, LABEL_R)) }
        clipPath(circle) {
            label.previous?.takeIf { label.blend < 1f }?.let { centreCrop(it, brightness, 1f - label.blend) }
            label.cover?.let { cover ->
                val drop = 1f + SET_DOWN * (1f - label.blend)
                scale(drop, drop, Offset.Zero) { centreCrop(cover, brightness, label.blend) }
            }
        }
        drawCircle(Color(0xFFCFC9C0), radius = 1.6f, center = Offset.Zero)
    }
}

/** Draws the centre square of the cover over the label circle, scaled, never stretched. */
private fun DrawScope.centreCrop(cover: Painter, brightness: Float, alpha: Float) {
    val known = cover.intrinsicSize.isSpecified && cover.intrinsicSize.minDimension > 0f
    val image = if (known) cover.intrinsicSize else Size(1f, 1f)
    val crop = CoverCrop.of(image.width, image.height)
    val k = LABEL_R * 2 / crop.side
    translate(-LABEL_R - crop.x * k, -LABEL_R - crop.y * k) {
        with(cover) { draw(Size(image.width * k, image.height * k), alpha, dim(brightness)) }
    }
}

/**
 * Faint worn arcs and dust on the vinyl, turning with the label: the eye reads the whole record spinning,
 * while the photographed reflections stay still as they would under a fixed window.
 */
private fun DrawScope.grooves(brightness: Float) {
    val shine = Color(0xFFF3E6D3).copy(alpha = 0.05f + 0.13f * brightness)
    GROOVES.forEach { (radius, start, sweep) ->
        drawArc(shine, start, sweep, useCenter = false, topLeft = Offset(-radius, -radius), size = Size(radius * 2, radius * 2),
            style = Stroke(width = 0.9f))
    }
    DUST.forEach { (radius, angle) ->
        val a = Math.toRadians(angle.toDouble())
        drawCircle(shine, 0.9f, Offset((radius * kotlin.math.cos(a)).toFloat(), (radius * kotlin.math.sin(a)).toFloat()))
    }
}

/** Radius, start angle and sweep of the worn arcs; radius and angle of the dust specks. */
private val GROOVES = listOf(
    Triple(52f, 10f, 70f),
    Triple(63f, 160f, 50f),
    Triple(74f, 250f, 85f),
    Triple(88f, 40f, 35f),
    Triple(97f, 200f, 60f),
)
private val DUST = listOf(58f to 120f, 71f to 330f, 84f to 205f, 93f to 75f)

private fun dim(brightness: Float): ColorFilter? =
    if (brightness >= 1f) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(brightness, brightness, brightness, 1f) })

private const val NIGHT_LABEL = 0.22f

/** The new cover starts slightly larger, as if coming down onto the record. */
private const val SET_DOWN = 0.08f
private const val PINK_GLOW = 0.38f
private const val SWEEP_SOFT = 0.18f
private const val SWEEP_X0 = 40f
private const val SWEEP_Y0 = 620f
private const val SWEEP_X1 = 660f
private const val SWEEP_Y1 = 770f
private const val LABEL_X = 304.5f
private const val LABEL_Y = 660.6f
private const val LABEL_R = 42.0f
private const val LABEL_SQUASH = 0.52f
private const val LABEL_TILT = 1.5f

/** The whole record, a little wider than drawn so a fingertip on its edge still holds it. */
private const val RECORD_R = 110f
internal val RECORD = Platter(LABEL_X, LABEL_Y, RECORD_R, LABEL_SQUASH, LABEL_TILT)
