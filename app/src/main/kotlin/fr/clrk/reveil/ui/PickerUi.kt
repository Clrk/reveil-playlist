package fr.clrk.reveil.ui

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

    fun withShown(shown: LibraryUi) = if (source == MusicService.SPOTIFY) copy(spotify = shown) else copy(library = shown)
}

/** Where « Mes playlists » come from, with what its sign-in card says. */
enum class MusicService(val label: String, val pitch: String) {
    YOUTUBE(
        "YouTube Music",
        "Connectez-vous une fois à YouTube Music pour voir vos playlists, même privées, et vos titres « J'aime ». Pas besoin d'abonnement.",
    ),
    SPOTIFY(
        "Spotify",
        "Connectez-vous une fois à Spotify pour voir vos playlists, même privées, et vos titres likés. Pas besoin d'abonnement.",
    ),
}

enum class PickerTab(val label: String) { MINE("Mes playlists"), SEARCH("Rechercher") }

sealed interface LibraryUi {
    data object NotConnected : LibraryUi

    data object Loading : LibraryUi

    data class Loaded(val playlists: List<PlaylistChoice>) : LibraryUi

    data class Failed(val message: String) : LibraryUi
}

/** What the picker can ask for. */
interface PickerEvents {
    fun query(text: String)
    fun tab(tab: PickerTab)
    fun source(source: MusicService)
    fun pick(choice: PlaylistChoice)
    fun signIn()
    fun signOut()
    fun close()
}
