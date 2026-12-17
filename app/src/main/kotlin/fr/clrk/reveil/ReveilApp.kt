package fr.clrk.reveil

import android.app.Application
import androidx.core.content.edit
import fr.clrk.reveil.alarm.AndroidAlarmScheduler
import fr.clrk.reveil.alarm.FileTextStore
import fr.clrk.reveil.alarm.RingChannels
import fr.clrk.reveil.alarm.RingHost
import fr.clrk.reveil.alarm.RingScreen
import fr.clrk.reveil.alarm.RingState
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.AlarmRepository
import fr.clrk.reveil.core.AlarmService
import fr.clrk.reveil.core.FallbackPlaylistSource
import fr.clrk.reveil.core.PlaylistSource
import fr.clrk.reveil.core.SpotifyMatching
import fr.clrk.reveil.core.SpotifyMemory
import fr.clrk.reveil.core.SpotifyTitles
import fr.clrk.reveil.core.TrackCover
import fr.clrk.reveil.core.WebPage
import fr.clrk.reveil.core.WithSpotify
import fr.clrk.reveil.core.spotifySource
import fr.clrk.reveil.core.StreamResolver
import fr.clrk.reveil.music.AudioResolver
import fr.clrk.reveil.music.HealthStore
import fr.clrk.reveil.music.NewPipePlaylistSource
import fr.clrk.reveil.music.NewPipeTrackSearch
import fr.clrk.reveil.music.PrefetchScheduler
import fr.clrk.reveil.music.SpotifyAccount
import fr.clrk.reveil.music.SpotifyChecks
import fr.clrk.reveil.music.YouTube
import fr.clrk.reveil.music.YouTubeHealth
import fr.clrk.reveil.music.YtMusicAccount
import fr.clrk.reveil.ui.MainActivity
import fr.clrk.reveil.ui.RingActivity
import fr.clrk.reveil.update.UpdateWorker
import fr.clrk.reveil.weather.WeatherRepository
import java.io.File
import java.time.ZonedDateTime

/** Wires the pure core to its Android adapters, and hosts the ringing library. */
open class ReveilApp : Application(), RingHost {
    final override lateinit var alarms: AlarmService
        private set

    /** Each Spotify title checked once on YouTube Music, the answers kept on the phone. */
    val spotifyTitles by lazy { SpotifyTitles(SpotifyMemory(FileTextStore(File(noBackupFilesDir, "spotify.json"))), NewPipeTrackSearch) }

    /**
     * Spotify playlists with the signed-in account, else from their public page;
     * YouTube ones with the signed-in account first, then NewPipe.
     */
    override val playlists: PlaylistSource
        get() = WithSpotify(
            spotifySource(SpotifyAccount(this).library(), SpotifyWeb.playlists), spotifyTitles,
            FallbackPlaylistSource(YtMusicAccount(this), NewPipePlaylistSource()), SpotifyChecks::publish,
        )

    /** Spotify titles are played from the YouTube Music song found for them. */
    private val matching by lazy { SpotifyMatching(spotifyTitles, AudioResolver) }
    override val streams: StreamResolver get() = matching
    override val downloads get() = Http.audio
    override val ringScreen = RingActivity::class.java
    override val homeScreen = MainActivity::class.java
    override val notificationIcon = R.drawable.ic_alarm
    override val display by lazy { RingScreen(this) }

    override fun onCreate() {
        super.onCreate()
        YouTube.init(Http.client)
        YouTubeHealth.init(PrefsHealthStore())
        val store = FileTextStore(File(noBackupFilesDir, "alarms.json"))
        alarms = AlarmService(AlarmRepository(store), AndroidAlarmScheduler(this, homeScreen)) { ZonedDateTime.now() }
        RingChannels.create(this, "Réveil", "Rappel avant le réveil")
        UpdateWorker.schedule(this)
    }

    /** Call after any alarm change so the evening pre-download follows the next alarm. */
    override fun alarmsChanged() = PrefetchScheduler.reschedule(this, alarms.next())

    /** The evening download also fetches tomorrow's weather. */
    override fun beforePrefetch() = WeatherRepository(this).refresh()

    private val covers by lazy {
        TrackCover(WebPage { url -> Http.client.text(url).orEmpty() }) { track ->
            matching.youtube(track)?.let(RingState::coverOf)
        }
    }

    override fun coverOf(track: Track) = covers.of(track)

    /** YouTube's health survives restarts in the same preferences as before. */
    private inner class PrefsHealthStore : HealthStore {
        private val prefs = getSharedPreferences("youtube", MODE_PRIVATE)

        override var unreadable: Int
            get() = prefs.getInt(UNREADABLE, 0)
            set(value) = prefs.edit { putInt(UNREADABLE, value) }
    }

    private companion object {
        const val UNREADABLE = "unreadable"
    }
}

val android.content.Context.app: ReveilApp get() = applicationContext as ReveilApp
