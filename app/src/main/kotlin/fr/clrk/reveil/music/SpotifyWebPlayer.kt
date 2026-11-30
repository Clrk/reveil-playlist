package fr.clrk.reveil.music

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import fr.clrk.reveil.core.SpotifyLibrary
import fr.clrk.reveil.core.SpotifyPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * The Spotify web player, opened out of sight with the session of the user. The Web API refuses its token (HTTP 429),
 * so the questions are asked from inside the page, the way the page asks them itself. Call it off the main thread.
 */
internal class SpotifyWebPlayer(private val context: Context, private val cookie: String) : SpotifyPlayer {
    override fun ask(operation: String, variables: String): String =
        call { id -> "__reveil.ask($id, ${JSONObject.quote(operation)}, '${HASHES.getValue(operation)}', $variables)" }

    override fun likedPlaylist(): String = call { id -> "__reveil.liked($id)" }

    private fun call(script: (Int) -> String): String {
        val id = next.incrementAndGet()
        val answer = CompletableDeferred<String>().also { waiting[id] = it }
        return runCatching { runBlocking { withTimeout(TIMEOUT_MS) { send(script(id), answer) } } }
            .onFailure { forget() }
            .onSuccess { main.post { closeLater() } }
            .also { waiting.remove(id) }
            .getOrElse { throw IOException(reason(it), it) }
    }

    private suspend fun send(script: String, answer: CompletableDeferred<String>): String {
        withContext(Dispatchers.Main) { open().run(script) }
        return answer.await()
    }

    private fun reason(failure: Throwable): String =
        if (failure is TimeoutCancellationException) "le lecteur Spotify ne répond pas" else failure.message.orEmpty()

    /** The page already open, or a new one. Main thread only. */
    private fun open(): Page {
        main.removeCallbacks(close)
        return page ?: Page(context, cookie).also { page = it }
    }

    /** One page of the web player, with the hook that listens to its requests. */
    @SuppressLint("SetJavaScriptEnabled")
    private class Page(context: Context, cookie: String) {
        private val ready = CompletableDeferred<Unit>()
        private val web = WebView(context)

        init {
            CookieManager.getInstance().setCookie(PLAYER, "sp_dc=$cookie; domain=.spotify.com; path=/; secure")
            web.settings.javaScriptEnabled = true
            web.settings.domStorageEnabled = true
            web.settings.userAgentString = DESKTOP
            web.layout(0, 0, WIDTH, HEIGHT)
            web.addJavascriptInterface(Bridge(ready), BRIDGE)
            hook()
            web.loadUrl("$PLAYER/collection/tracks")
        }

        private fun hook() {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(web, HOOK, setOf(PLAYER))
                return
            }
            web.webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    if (url.startsWith(PLAYER)) view.evaluateJavascript(HOOK, null)
                }
            }
        }

        suspend fun run(script: String) {
            ready.await()
            web.evaluateJavascript(script, null)
        }

        fun close() = web.destroy()
    }

    private class Bridge(private val ready: CompletableDeferred<Unit>) {
        @JavascriptInterface
        fun ready() {
            ready.complete(Unit)
        }

        @JavascriptInterface
        fun answer(id: Int, text: String) {
            waiting[id]?.complete(text)
        }

        @JavascriptInterface
        fun fail(id: Int, message: String) {
            waiting[id]?.completeExceptionally(IOException(message))
        }
    }

    companion object {
        private const val PLAYER = "https://open.spotify.com"
        private const val BRIDGE = "ReveilSpotify"
        private const val TIMEOUT_MS = 45_000L
        private const val IDLE_MS = 30_000L
        private const val WIDTH = 1280
        private const val HEIGHT = 800
        private const val DESKTOP = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

        /** The questions as the player knew them on 2026-11-30, used when the page has not asked them itself yet. */
        private val HASHES = mapOf(
            SpotifyLibrary.LIBRARY to "390c78e5b951029bad359785e69b07b536a509c581cbcd0aded5e5067f187455",
            SpotifyLibrary.CONTENTS to "21ea11a6ac75a5f3e01fd365d29c18e0a4a8b7dc09f89bbb5d73910190c6acaf",
        )

        private val main = Handler(Looper.getMainLooper())
        private val next = AtomicInteger()
        private val waiting = ConcurrentHashMap<Int, CompletableDeferred<String>>()
        private val close = Runnable { shut() }

        /** The one page shared by the whole app, on the application context, closed when idle. Main thread only. */
        @SuppressLint("StaticFieldLeak")
        private var page: Page? = null

        private fun closeLater() {
            main.removeCallbacks(close)
            main.postDelayed(close, IDLE_MS)
        }

        private fun shut() {
            page?.close()
            page = null
        }

        /** Closes the hidden page: the next question opens a fresh one. */
        fun forget() {
            main.post(close)
        }

        /**
         * Notes the address, the headers and the questions of the player's own requests, then asks ours the same way.
         * « Titres likés » is a real playlist: its address is the first one the page of liked titles asks for.
         */
        private val HOOK = """
            (function () {
              if (window.__reveil) return;
              var seen = { hashes: {}, headers: null, url: null, liked: null };
              var f = window.fetch;
              var plain = function (h) {
                if (!h || typeof h.forEach !== 'function') return h;
                var o = {}; h.forEach(function (v, k) { o[k] = v; }); return o;
              };
              var note = function (url, init) {
                if (url.indexOf('/pathfinder/') < 0 || !init || !init.headers) return;
                seen.url = url.split('?')[0]; seen.headers = plain(init.headers);
                var body = JSON.parse(init.body);
                seen.hashes[body.operationName] = body.extensions.persistedQuery.sha256Hash;
                var uri = body.variables && body.variables.uri;
                var liked = body.operationName === 'fetchPlaylist' && location.pathname.indexOf('/collection/tracks') >= 0;
                if (liked && !seen.liked && String(uri).indexOf('spotify:playlist:') === 0) seen.liked = uri;
              };
              window.fetch = function (input, init) {
                try { note(String((input && input.url) || input), init); } catch (e) {}
                return f.apply(this, arguments);
              };
              var wait = function (ready, then, fail, left) {
                if (ready()) return then();
                if (left <= 0) return fail('le lecteur Spotify ne donne pas accès à votre compte');
                setTimeout(function () { wait(ready, then, fail, left - 1); }, 250);
              };
              var hash = function (op, known) {
                return seen.hashes[op] || (op === 'fetchPlaylistContents' && seen.hashes.fetchPlaylist) || known;
              };
              window.__reveil = {
                ask: function (id, op, known, variables) {
                  var fail = function (e) { $BRIDGE.fail(id, String((e && e.message) || e)); };
                  wait(function () { return seen.headers; }, function () {
                    var query = { version: 1, sha256Hash: hash(op, known) };
                    var body = JSON.stringify({ variables: variables, operationName: op, extensions: { persistedQuery: query } });
                    f.call(window, seen.url, { method: 'POST', headers: seen.headers, body: body })
                      .then(function (r) { if (!r.ok) throw new Error('Spotify http ' + r.status); return r.text(); })
                      .then(function (t) { $BRIDGE.answer(id, t); }).catch(fail);
                  }, fail, 120);
                },
                liked: function (id) {
                  var fail = function (e) { $BRIDGE.fail(id, 'Titres likés introuvables'); };
                  wait(function () { return seen.liked; }, function () { $BRIDGE.answer(id, seen.liked); }, fail, 120);
                }
              };
              $BRIDGE.ready();
            })();
        """.trimIndent()
    }
}
