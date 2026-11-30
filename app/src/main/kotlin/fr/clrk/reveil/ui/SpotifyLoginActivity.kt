package fr.clrk.reveil.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import fr.clrk.reveil.music.SpotifyAccount

/** Lets the user sign in to Spotify in a web page; keeps only the session cookie. */
class SpotifyLoginActivity : ComponentActivity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) = capture()
        }
        setContentView(web)
        web.loadUrl(SIGN_IN)
    }

    private fun capture() {
        val cookies = CookieManager.getInstance().getCookie(PLAYER) ?: return
        if (SpotifyAccount(this).signIn(cookies)) {
            setResult(RESULT_OK)
            finish()
        }
    }

    private companion object {
        const val PLAYER = "https://open.spotify.com"
        const val SIGN_IN = "https://accounts.spotify.com/fr/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
    }
}
