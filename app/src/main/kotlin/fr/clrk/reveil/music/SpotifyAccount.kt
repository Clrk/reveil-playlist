package fr.clrk.reveil.music

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.edit
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import fr.clrk.reveil.Http
import fr.clrk.reveil.core.SpotifyLibrary
import fr.clrk.reveil.core.WebPage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import java.io.IOException

/**
 * The Spotify session the user opened in the app: only its `sp_dc` cookie, kept privately on the phone.
 * Spotify gives small apps no access any more, so the library is read the way open.spotify.com reads it:
 * a hidden page of the web player hands over its own access token, used for the Web API.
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
        token = null
    }

    /** The library of the signed-in user, or null when nobody is signed in. Call it off the main thread. */
    fun library(): SpotifyLibrary? = cookie?.let { SpotifyLibrary(WebPage(::get)) }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("Authorization", "Bearer ${bearer()}").build()
        return Http.client.newCall(request).execute().use { response ->
            if (response.code == UNAUTHORIZED) token = null
            if (!response.isSuccessful) throw IOException("Spotify HTTP ${response.code}")
            response.body.string()
        }
    }

    private fun bearer(): String {
        token?.takeIf { it.second > System.currentTimeMillis() }?.let { return it.first }
        val fresh = runCatching { runBlocking { withContext(Dispatchers.Main) { withTimeout(TIMEOUT_MS) { capture() } } } }
            .getOrElse { throw IOException("le lecteur Spotify n'a pas donné d'accès", it) }
        token = fresh to System.currentTimeMillis() + KEEP_MS
        return fresh
    }

    /** Opens the web player out of sight and waits for the token it sends with its own requests. */
    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun capture(): String {
        val found = CompletableDeferred<String>()
        val session = cookie ?: throw IOException("Non connecté à Spotify")
        CookieManager.getInstance().setCookie(PLAYER, "$COOKIE=$session; domain=.spotify.com; path=/; secure")
        val web = WebView(context)
        try {
            web.settings.javaScriptEnabled = true
            web.settings.domStorageEnabled = true
            web.settings.userAgentString = DESKTOP
            web.addJavascriptInterface(Bridge(found), BRIDGE)
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(web, HOOK, setOf(PLAYER))
            }
            web.webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    view.evaluateJavascript(HOOK, null)
                }
            }
            web.loadUrl(PLAYER)
            return found.await()
        } finally {
            web.destroy()
        }
    }

    private class Bridge(private val found: CompletableDeferred<String>) {
        @JavascriptInterface
        fun token(value: String) {
            found.complete(value)
        }
    }

    private companion object {
        const val COOKIE = "sp_dc"
        const val PLAYER = "https://open.spotify.com"
        const val BRIDGE = "ReveilSpotify"
        const val TIMEOUT_MS = 45_000L
        const val KEEP_MS = 30 * 60_000L
        const val UNAUTHORIZED = 401
        const val DESKTOP = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

        /** Hands over the « Authorization: Bearer … » the web player puts on its own requests. */
        val HOOK = """
            (function () {
              if (window.__reveil) return; window.__reveil = true;
              var send = function (v) { if (v && String(v).indexOf('Bearer ') === 0) $BRIDGE.token(String(v).substring(7)); };
              var pick = function (h) {
                if (!h) return;
                if (typeof h.get === 'function') return send(h.get('authorization'));
                send(h.authorization || h.Authorization);
              };
              var f = window.fetch;
              window.fetch = function (input, init) {
                try { pick(init && init.headers); if (input && input.headers) pick(input.headers); } catch (e) {}
                var url = String((input && input.url) || input);
                var answer = f.apply(this, arguments);
                if (url.indexOf('/api/token') >= 0) answer.then(function (r) {
                  r.clone().json().then(function (j) { if (j && j.accessToken) send('Bearer ' + j.accessToken); }).catch(function () {});
                }).catch(function () {});
                return answer;
              };
              ['set', 'append'].forEach(function (m) {
                var o = Headers.prototype[m];
                Headers.prototype[m] = function (k, v) {
                  if (String(k).toLowerCase() === 'authorization') send(v);
                  return o.apply(this, arguments);
                };
              });
              var s = XMLHttpRequest.prototype.setRequestHeader;
              XMLHttpRequest.prototype.setRequestHeader = function (k, v) {
                if (String(k).toLowerCase() === 'authorization') send(v);
                return s.apply(this, arguments);
              };
            })();
        """.trimIndent()

        /** Shared by every account object, so one token serves the whole app until it expires. */
        @Volatile
        var token: Pair<String, Long>? = null
    }
}
