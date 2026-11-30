package fr.clrk.reveil.music

import android.content.Context
import androidx.core.content.edit
import fr.clrk.reveil.core.SpotifyLibrary

/**
 * The Spotify session the user opened in the app: only its `sp_dc` cookie, kept privately on the phone.
 * Spotify gives small apps no access any more, so the library is read by a hidden page of the web player.
 */
class SpotifyAccount(private val context: Context) {
    private val prefs = context.getSharedPreferences("spotify", Context.MODE_PRIVATE)

    val connected: Boolean get() = cookie != null

    private val cookie: String? get() = prefs.getString(COOKIE, null)

    /** Keeps the session from the cookies of the sign-in page; false while the user is not signed in yet. */
    fun signIn(cookies: String): Boolean {
        val value = cookies.split(";").map { it.trim() }.firstOrNull { it.startsWith("$COOKIE=") }?.substringAfter("=")
        value?.takeIf { it.isNotEmpty() }?.let { prefs.edit { putString(COOKIE, it) } }
        return connected
    }

    fun signOut() {
        prefs.edit { clear() }
        SpotifyWebPlayer.forget()
    }

    /** The library of the signed-in user, or null when nobody is signed in. Call it off the main thread. */
    fun library(): SpotifyLibrary? = cookie?.let { SpotifyLibrary(SpotifyWebPlayer(context.applicationContext, it)) }

    private companion object {
        const val COOKIE = "sp_dc"
    }
}
