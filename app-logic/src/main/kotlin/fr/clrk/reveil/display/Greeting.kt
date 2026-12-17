package fr.clrk.reveil.display

/** The words of a stop farewell: a greeting [hello] under the time, then a [wish] before the screen closes. */
enum class Greeting(val hello: String, val wish: String) {
    DAY("Bonjour", "Bonne journée"),
    EVENING("Bonsoir", "Bonne soirée"),
    ;

    companion object {
        private const val MORNING = 5
        private const val NIGHTFALL = 18

        /** Day from 5 in the morning to 6 in the evening. */
        fun at(hour: Int): Greeting = if (hour in MORNING until NIGHTFALL) DAY else EVENING
    }
}
