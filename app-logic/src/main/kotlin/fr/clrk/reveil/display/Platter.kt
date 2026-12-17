package fr.clrk.reveil.display

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The record as the picture shows it: a circle of [radius] centred on ([x], [y]), seen at an angle, so
 * flattened by [squash] and turned by [tilt] degrees. Tells where on the record a finger is.
 */
data class Platter(val x: Float, val y: Float, val radius: Float, val squash: Float, val tilt: Float) {
    fun holds(px: Float, py: Float): Boolean = flat(px, py).let { (fx, fy) -> hypot(fx, fy) <= radius }

    /** Where around the record the point is, in degrees from 0 to 360, clockwise from the right. */
    fun angleOf(px: Float, py: Float): Float {
        val (fx, fy) = flat(px, py)
        return Math.toDegrees(atan2(fy, fx).toDouble()).toFloat().mod(Turntable.TURN)
    }

    /**
     * How far the record gives under a finger at the point, in picture pixels across and down: it sinks a
     * little and dips towards the finger, the more so near its edge.
     */
    fun lean(px: Float, py: Float): Pair<Float, Float> {
        val (fx, fy) = flat(px, py)
        return fx / radius * LEAN to fy / radius * squash * LEAN + SINK
    }

    /** The point as seen from straight above the record, relative to its centre. */
    private fun flat(px: Float, py: Float): Pair<Float, Float> {
        val turn = Math.toRadians(tilt.toDouble())
        val (cos, sin) = cos(turn).toFloat() to sin(turn).toFloat()
        val (dx, dy) = px - x to py - y
        return dx * cos + dy * sin to (dy * cos - dx * sin) / squash
    }

    companion object {
        private const val HALF_TURN = Turntable.TURN / 2
        private const val LEAN = 2.5f
        private const val SINK = 1f

        /** Degrees the record turned between two finger angles, by the shortest way round. */
        fun turn(from: Float, to: Float): Float = (to - from + HALF_TURN).mod(Turntable.TURN) - HALF_TURN
    }
}
