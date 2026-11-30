package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.CheckedTitle
import fr.clrk.reveil.core.Preparation
import fr.clrk.reveil.core.SpotifyReport
import fr.clrk.reveil.core.TitleCheck
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.WakeInfo
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.TestFactory

/** Testing API: the music of an alarm somewhere along its preparation. */
class PreparationWorld {
    var titles: List<CheckedTitle> = emptyList()
    var spotify = true
    var size = 0
    var download: WakeInfo.Download? = null
    private var kept: List<Track> = emptyList()
    private var played: Set<String> = emptySet()

    val report get() = SpotifyReport(titles)

    val preparation get() = Preparation(report.takeIf { spotify }, Preparation.Kept(kept, played, size), download)

    fun describe(text: String) {
        val each = Regex("\"([^\"]+)\" ([^,\"]+?)(?:,| et|$)")
        titles = each.findAll(text).map { title(it.groupValues[1], it.groupValues[2].trim()) }.toList()
    }

    private fun title(name: String, state: String): CheckedTitle {
        if (state in onPhone) kept = kept + Track(name, "$name · Artiste")
        if (state == "déjà joué") played = played + name
        return CheckedTitle("$name · Artiste", checks.getValue(state), name)
    }

    private val onPhone = setOf("téléchargé", "déjà joué")

    private val checks = mapOf(
        "téléchargé" to TitleCheck.FOUND, "déjà joué" to TitleCheck.FOUND, "retrouvé" to TitleCheck.FOUND,
        "introuvable" to TitleCheck.MISSING, "pas encore recherché" to TitleCheck.PENDING,
    )
}

class PreparationTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/preparation.feature", ::PreparationWorld) {
        step("une playlist Spotify de (\\d+) titres dont (\\d+) recherchés") { (total, checked) ->
            val state = { index: Int -> if (index < checked.toInt()) TitleCheck.FOUND else TitleCheck.PENDING }
            titles = List(total.toInt()) { CheckedTitle("Titre $it", state(it), "$it") }
        }
        step("une playlist Spotify avec (.+)") { (text) -> describe(text) }
        step("une playlist YouTube Music de (\\d+) titres avec (.+)") { (count, text) ->
            spotify = false
            size = count.toInt()
            describe(text)
        }
        step("la préparation démarre") { download = WakeInfo.Download.Running(0, 0) }
        step("la préparation télécharge, (\\d+) titres sur (\\d+)") { (done, total) ->
            download = WakeInfo.Download.Running(done.toInt(), total.toInt())
        }
        step("la préparation indique \"([^\"]+)\"") { (text) -> assertEquals(text, WakeInfo.download(download!!, report)) }
        detailSteps()
    }
}

private fun StepRegistry<PreparationWorld>.detailSteps() {
    step("le détail indique \"([^\"]+)\"") { (text) -> assertEquals(text, preparation.line) }
    step("le bloc du téléphone est \"([^\"]+)\" avec \"([^\"]+)\"") { (name, songs) ->
        assertEquals(name to songs, preparation.phone?.let { it.name to shown(it) })
    }
    step("le bloc du reste est \"([^\"]+)\" avec \"([^\"]+)\"") { (name, songs) ->
        assertEquals(name to songs, preparation.rest?.let { it.name to shown(it) })
    }
    step("le reste se résume par \"([^\"]+)\"") { (text) -> assertEquals(text, preparation.rest?.summary) }
    step("il n'y a pas de bloc du téléphone") { assertNull(preparation.phone) }
    step("il n'y a pas de bloc du reste") { assertNull(preparation.rest) }
}

/** « Bloom, Holocene (déjà joué) » : each title of a block, with the note its line carries. */
private fun shown(block: Preparation.Block): String =
    block.items.joinToString(", ") { item -> item.title.id + item.kind.note?.let { " ($it)" }.orEmpty() }
