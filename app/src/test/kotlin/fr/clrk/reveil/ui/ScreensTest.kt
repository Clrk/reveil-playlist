package fr.clrk.reveil.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import fr.clrk.reveil.core.Alarm
import fr.clrk.reveil.display.Download
import fr.clrk.reveil.display.HalfDay
import fr.clrk.reveil.display.Sky
import fr.clrk.reveil.core.CheckedTitle
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SearchResult
import fr.clrk.reveil.core.Preparation
import fr.clrk.reveil.core.SpotifyReport
import fr.clrk.reveil.core.TitleCheck
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.display.UpdateBanner
import fr.clrk.reveil.core.WakeInfo
import fr.clrk.reveil.display.LibraryUi
import fr.clrk.reveil.display.MusicService
import fr.clrk.reveil.display.PickerTab
import fr.clrk.reveil.display.PickerUi
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Screenshots of every screen, recorded with `./gradlew :app:recordPaparazziDebug`. */
class ScreensTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    private val weekdays = DayOfWeek.entries.take(5).toSet()
    private val boulot = Alarm("1", LocalTime.of(7, 0), weekdays, "Boulot", playlistId = "PLchill", playlistTitle = "Chill matin")
    private val weekend = Alarm("2", LocalTime.of(9, 30), setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Week-end", enabled = false)

    private val next = WakeInfo.NextCard("lun. 07:00", "dans 8 h 12 min")
    private val sunday = ZonedDateTime.of(2026, 11, 15, 22, 48, 0, 0, ZoneId.of("Europe/Paris"))
    private val ready = mapOf("1" to "✓ Prête hors ligne")

    private val matin = WeatherLine("Claix", HalfDay(Sky.CLEAR, 4))

    private val noActions = object : EditorActions {
        override fun save(alarm: Alarm) = Unit
        override fun delete(alarm: Alarm) = Unit
        override fun test(alarm: Alarm) = Unit
        override fun prefetch(playlist: String) = Unit
        override fun skip(alarm: Alarm) = Unit
        override fun close() = Unit
    }

    private val noListEvents = object : ListEvents {
        override fun add() = Unit
        override fun open(alarm: Alarm) = Unit
        override fun toggle(alarm: Alarm, enabled: Boolean) = Unit
        override fun unskip(alarm: Alarm) = Unit
        override fun delete(alarm: Alarm) = Unit
        override fun weather() = Unit
    }

    private fun shot(content: @Composable () -> Unit) =
        paparazzi.settled { MaterialTheme(colorScheme = reveilColors()) { content() } }

    @Test
    fun liste() = shot {
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, offline = ready, weather = matin), noListEvents)
    }

    @Test
    fun listeNomLong() = shot {
        val long = WakeInfo.NextCard("lun. 07:00", "dans 8 h 12 min")
        AlarmListScreen(ListUi(listOf(boulot, weekend), long, offline = ready, weather = matin), noListEvents)
    }

    @Test
    fun listeYouTubeEnPanne() = shot {
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, offline = ready, youtubeBroken = true), noListEvents)
    }

    @Test
    fun listeMiseAJour() = shot {
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, offline = ready, update = UpdateBanner.of("0.9.8", null)), noListEvents)
    }

    @Test
    fun listeMiseAJourTelechargement() = shot {
        val banner = UpdateBanner.of("0.9.12", Download.Running(3_400_000, 6_800_000))
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, offline = ready, update = banner), noListEvents)
    }

    @Test
    fun listeMiseAJourPrete() = shot {
        val banner = UpdateBanner.of("0.9.12", Download.Done)
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, offline = ready, update = banner), noListEvents)
    }

    @Test
    fun edition() = shot {
        AlarmEditor(boulot, "", noActions, existing = true, now = { sunday }) { "✓ Prête hors ligne" }
    }

    @Test
    fun editionTelechargement() = shot {
        AlarmEditor(boulot, "", noActions, existing = true, now = { sunday }) { "Préparation… 27 %" }
    }

    @Test
    fun nouveauReveil() = shot { AlarmEditor(Alarm.at(LocalTime.of(7, 0), "3"), "", noActions, now = { sunday }) }

    @Test
    fun listeSaut() = shot {
        val ui = ListUi(listOf(boulot, weekend), WakeInfo.NextCard("mar. 07:00", "dans 1 j 8 h"), offline = ready)
        AlarmListScreen(ui.copy(skipped = mapOf("1" to "lun. 07:00 sauté")), noListEvents)
    }

    private val found = SearchResult.Found(
        listOf(
            PlaylistChoice(PlaylistId("PLa"), "Chill matin", "YouTube Music", 87),
            PlaylistChoice(PlaylistId("PLb"), "Réveil en douceur", "Lofi Girl", 120),
            PlaylistChoice(PlaylistId("PLc"), "Morning Jazz", "Jazz Vibes", 54),
            PlaylistChoice(PlaylistId("PLd"), "Café du matin — acoustique", "Coffee Music", 200),
        ),
    )

    private val noPickerEvents = object : PickerEvents {
        override fun query(text: String) = Unit
        override fun tab(tab: PickerTab) = Unit
        override fun source(source: MusicService) = Unit
        override fun pick(choice: PlaylistChoice) = Unit
        override fun signIn() = Unit
        override fun signOut() = Unit
        override fun close() = Unit
    }

    private val mine = listOf(
        PlaylistChoice(PlaylistId("LM"), "Titres J'aime", "Playlist automatique"),
        PlaylistChoice(PlaylistId("PLlundi"), "Réveil du lundi", "Thibault • 12 titres"),
        PlaylistChoice(PlaylistId("PLroad"), "Road trip", "Thibault • 48 titres"),
    )

    private fun picker(ui: PickerUi) = shot { PlaylistPickerScreen(ui, noPickerEvents) }

    @Test
    fun mesPlaylistsNonConnecte() = picker(PickerUi())

    @Test
    fun mesPlaylists() = picker(PickerUi(library = LibraryUi.Loaded(mine)))

    private val mySpotify = listOf(
        PlaylistChoice(PlaylistId("sp_liked"), "Titres likés", "Vous sur Spotify", 214),
        PlaylistChoice(PlaylistId("sp_37i9dQZF1DXcBWIGoYBM5M"), "Morning Acoustic", "Thibault sur Spotify", 62),
        PlaylistChoice(PlaylistId("sp_37i9dQZEVXcJZyENOWUFo7"), "Discover Weekly", "Spotify", 30),
        PlaylistChoice(PlaylistId("sp_4rOoJ6Egrf8K2IrywzwOMk"), "Road trip 2025", "Thibault sur Spotify", 48),
    )

    @Test
    fun mesPlaylistsSpotifyNonConnecte() = picker(PickerUi(source = MusicService.SPOTIFY))

    @Test
    fun mesPlaylistsSpotify() = picker(PickerUi(source = MusicService.SPOTIFY, spotify = LibraryUi.Loaded(mySpotify)))

    @Test
    fun rechercheVide() = picker(PickerUi(tab = PickerTab.SEARCH))

    @Test
    fun rechercheResultats() = picker(PickerUi("matin", found, tab = PickerTab.SEARCH))

    @Test
    fun rechercheSpotify() {
        val choice = PlaylistChoice(PlaylistId("sp_37i9dQZF1DXcBWIGoYBM5M"), "Morning Acoustic", "Thibault sur Spotify", 62)
        val link = "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"
        picker(PickerUi(link, SearchResult.Found(listOf(choice)), tab = PickerTab.SEARCH))
    }

    @Test
    fun rechercheErreur() {
        val message = SearchResult.Message("YouTube Music ne répond pas. Vérifiez votre connexion et réessayez.")
        picker(PickerUi("matin", message, tab = PickerTab.SEARCH))
    }

    private val spotifyAlarm = boulot.copy(
        playlistId = "sp_37i9dQZF1DXcBWIGoYBM5M", playlistTitle = "Morning Acoustic", playlistCover = null,
    )

    private fun spotifyTitles(pending: TitleCheck) = listOf(
        CheckedTitle("Banana Pancakes · Jack Johnson", TitleCheck.FOUND, "1"),
        CheckedTitle("Holocene · Bon Iver", TitleCheck.FOUND, "2"),
        CheckedTitle("Riptide · Vance Joy", TitleCheck.FOUND, "3"),
        CheckedTitle("Morning Song (Spotify Session) · The Lumineers", TitleCheck.MISSING, "4"),
        CheckedTitle("Bloom · The Paper Kites", TitleCheck.FOUND, "5"),
        CheckedTitle("Skinny Love · Birdy", pending, "6"),
        CheckedTitle("Lost in the Light · Bahamas", pending, "7"),
    )

    private fun kept(vararg ids: String, played: Set<String> = emptySet(), size: Int = 0) =
        Preparation.Kept(spotifyTitles(TitleCheck.FOUND).filter { it.id in ids }.map { Track(it.id, it.title) }, played, size)

    private val spotifySearching =
        Preparation(SpotifyReport(spotifyTitles(TitleCheck.PENDING)), kept("1", "2"), WakeInfo.Download.Running(0, 0))
    private val spotifyReady = Preparation(SpotifyReport(spotifyTitles(TitleCheck.FOUND)), kept("1", "2", "5", "7", played = setOf("5")))
    private val youtubeReady = Preparation(null, kept("1", "2", "3", "5", "6", played = setOf("3", "6"), size = 62))

    private fun spotifyEditor(preparation: Preparation, status: String) = shot {
        AlarmEditor(spotifyAlarm, "", noActions, existing = true, now = { sunday }, spotify = { preparation }) { status }
    }

    @Test
    fun editionSpotify() = spotifyEditor(spotifyReady, "✓ Prête hors ligne")

    @Test
    fun editionSpotifyPreparation() = spotifyEditor(spotifySearching, searching)

    private val searching = WakeInfo.download(spotifySearching.download!!, spotifySearching.spotify)

    private val spotifyChoice = PlaylistChoice(PlaylistId("sp_37i9dQZF1DXcBWIGoYBM5M"), "Morning Acoustic", "Thibault sur Spotify", 7)

    @Test
    fun titresSpotify() = shot { SpotifyPreparationScreen(spotifyChoice, spotifyReady, "✓ Prête hors ligne") {} }

    @Test
    fun titresSpotifyDeplie() = shot {
        SpotifyPreparationScreen(spotifyChoice, spotifyReady, "✓ Prête hors ligne", unfolded = true) {}
    }

    @Test
    fun titresYouTube() = shot {
        SpotifyPreparationScreen(PlaylistChoice(PlaylistId("PLchill"), "Chill matin"), youtubeReady, "✓ Prête hors ligne") {}
    }

    @Test
    fun editionDetail() = shot {
        AlarmEditor(boulot, "", noActions, existing = true, now = { sunday }, spotify = { youtubeReady }) { "✓ Prête hors ligne" }
    }

    @Test
    fun titresSpotifyPreparation() = shot {
        SpotifyPreparationScreen(spotifyChoice, spotifySearching, searching) {}
    }

    @Test
    fun editionSansPlaylist() = shot { AlarmEditor(weekend, "", noActions, existing = true, now = { sunday }) }

    @Test
    fun listeAvertissement() = shot {
        val warning = "La batterie peut bloquer la préparation de nuit" to {}
        AlarmListScreen(ListUi(listOf(boulot, weekend), next, listOf(warning), ready), noListEvents)
    }

    @Test
    fun listeAnnonce() = shot {
        val ui = ListUi(listOf(boulot, weekend), next, offline = mapOf("1" to "Sera prête la veille"))
        AlarmListScreen(ui.copy(announcement = "Réveil dans 8 h 12 min"), noListEvents)
    }

    @Test
    fun listeSuppression() = shot {
        AlarmListScreen(ListUi(listOf(weekend), next, announcement = "Réveil supprimé", undo = {}), noListEvents)
    }

    @Test
    fun accueil() = shot {
        val steps = listOf(
            PermissionStep("Notifications", "Pour sonner, et vous prévenir une heure avant.", "", true) {},
            PermissionStep("Plein écran", "Pour s'afficher sur l'écran verrouillé.", "", false) {},
            PermissionStep("Batterie", "Pour préparer la musique pendant la nuit.", "", false) {},
        )
        OnboardingScreen(steps, null, {}) {}
    }

    @Test
    fun listePreparation() = shot {
        val ui = ListUi(listOf(boulot, weekend), next, offline = mapOf("1" to "Préparation… 40 %"), preparing = mapOf("1" to 0.4f))
        AlarmListScreen(ui, noListEvents)
    }

    @Test
    fun listeVide() = shot {
        val none = WakeInfo.NextCard("Aucun réveil prévu", "Touchez + pour en créer un")
        AlarmListScreen(ListUi(emptyList(), none), noListEvents)
    }
}
