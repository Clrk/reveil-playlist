package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SearchResult
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.display.LibraryUi
import fr.clrk.reveil.display.MusicService
import fr.clrk.reveil.display.PickerModel
import fr.clrk.reveil.display.PickerTab
import fr.clrk.reveil.display.PickerUi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.TestFactory

/** Testing API: the playlist picker, and what its screen was last told to show. */
class ChoixPlaylistWorld {
    var shown = PickerUi()
    var model = PickerModel(PickerUi()) { shown = it }

    fun start(library: LibraryUi) {
        model = PickerModel(PickerUi(library = library, spotify = library)) { shown = it }
    }

    fun service(label: String) = MusicService.entries.first { it.label == label }

    fun playlists(count: Int) = LibraryUi.Loaded(List(count) { PlaylistChoice(PlaylistId("PL$it"), "Playlist $it") })

    fun library(service: MusicService) = if (service == MusicService.SPOTIFY) shown.spotify else shown.library
}

class ChoixPlaylistTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/choix-playlist.feature", ::ChoixPlaylistWorld) {
        step("les deux bibliothèques en cours de chargement") { start(LibraryUi.Loading) }
        step("aucun compte connecté") { start(LibraryUi.NotConnected) }
        step("je touche « (.+) »") { (label) -> model.source(service(label)) }
        step("je passe à l'onglet « Rechercher »") { model.tab(PickerTab.SEARCH) }
        step("je tape \"([^\"]+)\"") { (text) -> model.query(text) }
        step("la bibliothèque (YouTube Music|Spotify) arrive avec (\\d+) playlists") { (label, count) ->
            model.loaded(service(label), playlists(count.toInt()))
        }
        step("la bibliothèque du service choisi se recharge") { model.shown(LibraryUi.Loading) }
        step("la recherche démarre") { model.searching() }
        step("la recherche ne trouve rien") { model.found(SearchResult.Idle) }
        shownSteps()
    }
}

private fun StepRegistry<ChoixPlaylistWorld>.shownSteps() {
    step("la bibliothèque affichée est celle de (.+), avec (\\d+) playlists") { (label, count) ->
        assertEquals(service(label) to playlists(count.toInt()), shown.source to shown.shown)
    }
    step("l'onglet affiché est « Rechercher »") { assertEquals(PickerTab.SEARCH, shown.tab) }
    step("la recherche est en cours") { assertEquals(true, shown.loading) }
    step("la recherche est finie") { assertEquals(false to SearchResult.Idle, shown.loading to shown.result) }
    step("le texte cherché est \"([^\"]+)\"") { (text) -> assertEquals(text, shown.query) }
    step("le service choisi est « (.+) »") { (label) -> assertEquals(service(label), shown.source) }
    step("la bibliothèque (YouTube Music|Spotify) est en cours de chargement") { (label) ->
        assertEquals(LibraryUi.Loading, library(service(label)))
    }
    step("la bibliothèque (YouTube Music|Spotify) n'est pas connectée") { (label) ->
        assertEquals(LibraryUi.NotConnected, library(service(label)))
    }
}
