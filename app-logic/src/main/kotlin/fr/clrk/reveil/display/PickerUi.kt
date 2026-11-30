package fr.clrk.reveil.display

import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.SearchResult

/** What the playlist picker displays. */
data class PickerUi(
    val query: String = "",
    val result: SearchResult = SearchResult.Idle,
    val loading: Boolean = false,
    val tab: PickerTab = PickerTab.MINE,
    val library: LibraryUi = LibraryUi.NotConnected,
    val source: MusicService = MusicService.YOUTUBE,
    val spotify: LibraryUi = LibraryUi.NotConnected,
) {
    /** The library of the service chosen in « Mes playlists ». */
    val shown: LibraryUi get() = if (source == MusicService.SPOTIFY) spotify else library

    fun withShown(shown: LibraryUi) = with(source, shown)

    /** The same picker with the [library] of that [service]. */
    fun with(service: MusicService, library: LibraryUi) =
        if (service == MusicService.SPOTIFY) copy(spotify = library) else copy(library = library)
}

/** Where « Mes playlists » come from, with what its sign-in card says. */
enum class MusicService(val label: String, val pitch: String) {
    YOUTUBE(
        "YouTube Music",
        "Vos playlists, même privées, et vos titres « J'aime ». Sans abonnement, la session reste sur ce téléphone.",
    ),
    SPOTIFY(
        "Spotify",
        "Vos playlists, même privées, et vos titres likés. Lues via YouTube Music, sans abonnement.",
    ),
}

enum class PickerTab(val label: String) { MINE("Mes playlists"), SEARCH("Rechercher") }

sealed interface LibraryUi {
    data object NotConnected : LibraryUi

    data object Loading : LibraryUi

    data class Loaded(val playlists: List<PlaylistChoice>) : LibraryUi

    data class Failed(val message: String) : LibraryUi
}

/**
 * The playlist picker while its libraries and its search answer late. It holds the state itself: every change
 * is applied to the state of the moment, so an answer never undoes what was touched while it was awaited.
 * [show] gets each new state.
 */
class PickerModel(start: PickerUi, private val show: (PickerUi) -> Unit) {
    private var ui = start

    private fun change(change: (PickerUi) -> PickerUi) {
        ui = change(ui)
        show(ui)
    }

    fun query(text: String) = change { it.copy(query = text) }

    fun tab(tab: PickerTab) = change { it.copy(tab = tab) }

    fun source(source: MusicService) = change { it.copy(source = source) }

    /** The library of the chosen service becomes [library]: loading after a sign-in, not connected after a sign-out. */
    fun shown(library: LibraryUi) = change { it.withShown(library) }

    /** The [library] of a [service] has answered. */
    fun loaded(service: MusicService, library: LibraryUi) = change { it.with(service, library) }

    fun searching() = change { it.copy(loading = true) }

    fun found(result: SearchResult) = change { it.copy(result = result, loading = false) }
}
