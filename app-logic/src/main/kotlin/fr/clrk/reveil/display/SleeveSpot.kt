package fr.clrk.reveil.display

import kotlin.random.Random

/** How raindrop shadows fall across a sleeve resting in the room. */
enum class SleeveRain { NONE, VERTICAL, HORIZONTAL }

/** Where the blank vinyl sleeve sits in the morning room: one spot is picked at random each morning. */
enum class SleeveSpot(val rain: SleeveRain) {
    RIGHT_WALL(SleeveRain.VERTICAL),
    LEFT_WALL(SleeveRain.NONE),
    FLAT(SleeveRain.HORIZONTAL),
    ;

    companion object {
        /** Deterministically picks one spot for a given morning [seed] (e.g. alarm start time). */
        fun forMorning(seed: Long): SleeveSpot = entries[Random(seed).nextInt(entries.size)]
    }
}
