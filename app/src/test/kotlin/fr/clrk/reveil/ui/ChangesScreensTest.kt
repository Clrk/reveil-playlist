package fr.clrk.reveil.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import fr.clrk.reveil.core.Alarm
import fr.clrk.reveil.core.WakeInfo
import fr.clrk.reveil.display.Changes
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

/** Screenshots of « Ce qui change », over the alarm list, once after an update. */
class ChangesScreensTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    private val weekdays = DayOfWeek.entries.take(5).toSet()
    private val boulot = Alarm("1", LocalTime.of(7, 0), weekdays, "Boulot", playlistId = "PL", playlistTitle = "Chill matin")
    private val next = WakeInfo.NextCard("lun. 07:00", "dans 8 h 12 min")

    private val noListEvents = object : ListEvents {
        override fun add() = Unit
        override fun open(alarm: Alarm) = Unit
        override fun toggle(alarm: Alarm, enabled: Boolean) = Unit
        override fun unskip(alarm: Alarm) = Unit
        override fun delete(alarm: Alarm) = Unit
        override fun weather() = Unit
    }

    private fun shot(changes: Changes) = paparazzi.settled {
        MaterialTheme(colorScheme = reveilColors()) {
            Box {
                AlarmListScreen(ListUi(listOf(boulot), next), noListEvents)
                ChangesSheet(changes) {}
            }
        }
    }

    @Test
    fun nouveautes() = shot(
        Changes(
            "0.9.24",
            listOf(
                "Les vraies pochettes d'album s'affichent.",
                "Le nom de l'album est écrit sur la pochette.",
                "L'écran reste allumé pendant la musique.",
            ),
            listOf("La pochette montre le bon artiste.", "La notification ouvre bien le réveil.", "Les playlists se préparent plus vite."),
        ),
    )

    @Test
    fun nouveautesSansCorrection() = shot(Changes("0.9.24", listOf("Le panneau dit ce qui change."), emptyList()))

    /** Several versions skipped: the phrases scroll, « Fermer » stays in view. */
    @Test
    fun nouveautesDeplusieursVersions() = shot(
        Changes("0.9.24", List(5) { "Nouveauté numéro ${it + 1}, écrite simplement." }, List(5) { "Correction numéro ${it + 1}." }),
    )
}
