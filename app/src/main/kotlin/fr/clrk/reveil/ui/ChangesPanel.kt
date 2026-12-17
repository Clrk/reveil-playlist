package fr.clrk.reveil.ui

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import fr.clrk.reveil.display.Changes
import fr.clrk.reveil.display.WhatsNew

/**
 * Whether « Ce qui change » is open, and the version whose panel was seen last. A fresh install has nothing to tell:
 * the onboarding marks its version as seen.
 */
class ChangesPanel(private val prefs: SharedPreferences, private val installed: String) {
    var shown by mutableStateOf<Changes?>(null)
        private set

    /** At start: what changed since the last panel seen. [asked]: the notification was touched, show it again. */
    fun check(onboarded: Boolean, asked: Boolean) {
        if (!onboarded) return close()
        val seen = if (asked) null else prefs.getString(SEEN, null)
        shown = runCatching { WhatsNew.toShow(WhatsNew.bundled(), installed, seen) }.getOrNull()
    }

    /** The panel over the list, when there is something to tell and the list is [visible]. */
    @Composable
    fun Sheet(visible: Boolean) {
        if (visible) shown?.let { ChangesSheet(it, ::close) }
    }

    fun close() {
        shown = null
        prefs.edit { putString(SEEN, installed) }
    }

    companion object {
        /** In the intent of the notification shown after an update: open the panel. */
        const val ASKED = "fr.clrk.reveil.CHANGES"
        private const val SEEN = "changesSeen"
    }
}
