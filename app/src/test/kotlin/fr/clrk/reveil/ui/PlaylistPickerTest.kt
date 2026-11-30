package fr.clrk.reveil.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.display.LibraryUi
import fr.clrk.reveil.display.MusicService
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** The real picker, touched while its two libraries are still loading. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class PlaylistPickerTest {
    @get:Rule
    val screen = createComposeRule()

    /** Two connected accounts whose libraries answer only when the test says so. */
    private class SlowAccounts : PickerAccounts {
        private val answers = MusicService.entries.associateWith { CompletableDeferred<LibraryUi>() }

        override fun connected(service: MusicService) = true
        override fun signIn(service: MusicService) = Nothing::class.java
        override fun signOut(service: MusicService) = Unit
        override suspend fun load(service: MusicService) = answers.getValue(service).await()

        fun answer(service: MusicService, vararg titles: String) {
            answers.getValue(service).complete(LibraryUi.Loaded(titles.map { PlaylistChoice(PlaylistId("PL$it"), it) }))
        }
    }

    @Test
    fun `toucher Spotify pendant le chargement tient a l'arrivee des playlists`() {
        val accounts = SlowAccounts()
        screen.setContent { PlaylistPicker("test", accounts, onPick = {}, onClose = {}) }

        screen.onNodeWithText("Spotify").performClick()
        accounts.answer(MusicService.YOUTUBE, "Chill matin")
        screen.waitForIdle()
        screen.onNodeWithText("Spotify").assertIsSelected()

        accounts.answer(MusicService.SPOTIFY, "Morning Acoustic")
        screen.waitForIdle()
        screen.onNodeWithText("Spotify").assertIsSelected()
        screen.onNodeWithText("Morning Acoustic").assertIsDisplayed()
    }
}
