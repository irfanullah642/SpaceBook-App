package pk.wantuch.spacebook.data.prep

import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.TestMeta
import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import pk.wantuch.spacebook.data.remote.Endpoint
import java.io.ByteArrayInputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Reads the student's Tests Preps and Study Plans.
 *
 * The website keeps them in the browser's own storage, which only a page of the website's address can open. So a tiny, empty
 * page of that address is loaded in a WebView nobody sees (it comes from the app itself, nothing is downloaded), assets/prep_summary.js
 * runs in it and returns the summary, and the WebView is thrown away. Takes a fraction of a second.
 */
@Singleton
class PrepReaderImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val endpoint: Endpoint,
    private val json: Json,
) : pk.wantuch.spacebook.domain.repository.PrepReader {
    private val summaryJs by lazy { context.assets.open("prep_summary.js").bufferedReader().use { it.readText() } }
    private val testsJson by lazy { context.assets.open("prep_tests.json").bufferedReader().use { it.readText() } }

    /** the tests PST, CT, SST ... (also used to name a test the student started) */
    override val tests: List<TestMeta> by lazy { runCatching { json.decodeFromString<List<TestMeta>>(testsJson) }.getOrDefault(emptyList()) }

    /** @param hints how the student may be named in the test record (id, name), most likely first
     *  @return null when the page could not be read (the caller keeps what it showed before) */
    @SuppressLint("SetJavaScriptEnabled")
    override suspend fun read(hints: List<String>): PrepSnapshot? = withContext(Dispatchers.Main) {
        withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                val wv = WebView(context)
                fun finish(value: PrepSnapshot?) {
                    if (cont.isActive) cont.resume(value)
                    wv.stopLoading(); wv.destroy()
                }
                cont.invokeOnCancellation { wv.post { wv.stopLoading(); wv.destroy() } }
                wv.settings.javaScriptEnabled = true
                wv.settings.domStorageEnabled = true
                wv.settings.allowFileAccess = false
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                        if (request.url.path?.endsWith(PAGE_PATH) == true && request.isForMainFrame)
                            WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(PAGE_HTML.toByteArray()))
                        else WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), ByteArrayInputStream(ByteArray(0)))

                    override fun onPageFinished(view: WebView, url: String) {
                        val hintArray = JSONArray(hints.map { it.lowercase() })
                        val call = "$summaryJs\n;SBPrepSummary($hintArray, $testsJson, ${System.currentTimeMillis()})"
                        view.evaluateJavascript(call) { raw ->
                            val parsed = runCatching {
                                val text = JSONObject("{\"v\":$raw}").getString("v")
                                json.decodeFromString<PrepSnapshot>(text)
                            }.getOrNull()
                            finish(parsed)
                        }
                    }
                }
                wv.loadUrl(endpoint.absolute(PAGE_PATH.trimStart('/')))
            }
        }
    }

    /** answers waiting to be written, so a quick run of answers needs one page load */
    private val logScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
    private val pending = HashMap<String, IntArray>()       // test id -> [right, wrong, ms]
    private var flushing = false

    /**
     * Counts answers from the Tests Preps practice page in the website's own study records, so My Stats (here and on the website) shows them:
     * sbStudyLog:v1 (the website's study log, per day) and the Tests Preps record sbTP:v1:<student> (per test and in total, per day).
     */
    override fun logAnswer(hints: List<String>, testId: String, ok: Boolean, ms: Long) {
        synchronized(pending) {
            val a = pending.getOrPut(testId) { IntArray(3) }
            if (ok) a[0]++ else a[1]++
            a[2] += ms.coerceIn(0, 10 * 60_000).toInt()
        }
        logScope.launch { flush(hints) }
    }

    /** study time on the page without an answer (added to today's minutes) */
    override fun logTime(hints: List<String>, testId: String, ms: Long) {
        if (ms <= 0) return
        synchronized(pending) { pending.getOrPut(testId) { IntArray(3) }[2] += ms.coerceAtMost(60 * 60_000).toInt() }
        logScope.launch { flush(hints) }
    }

    private suspend fun flush(hints: List<String>) {
        if (flushing) return
        flushing = true
        try {
            while (true) {
                val batch = synchronized(pending) { if (pending.isEmpty()) null else HashMap(pending).also { pending.clear() } } ?: break
                val list = JSONArray()
                batch.forEach { (id, a) -> list.put(JSONArray().put(id).put(a[0]).put(a[1]).put(a[2])) }
                val ok = runScript(LOG_JS + "\n;SBLogPast(${JSONArray(hints.map { it.lowercase() })}, $list)")
                if (ok == null) { synchronized(pending) { batch.forEach { (id, a) -> pending.getOrPut(id) { IntArray(3) }.let { p -> for (i in 0..2) p[i] += a[i] } } }; break }
            }
        } finally { flushing = false }
    }

    /** runs a script in the website's storage (the same empty page as [read]); null when it could not run */
    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun runScript(script: String): String? = withContext(Dispatchers.Main) {
        withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                val wv = WebView(context)
                fun finish(value: String?) { if (cont.isActive) cont.resume(value); wv.stopLoading(); wv.destroy() }
                cont.invokeOnCancellation { wv.post { wv.stopLoading(); wv.destroy() } }
                wv.settings.javaScriptEnabled = true
                wv.settings.domStorageEnabled = true
                wv.settings.allowFileAccess = false
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                        if (request.url.path?.endsWith(PAGE_PATH) == true && request.isForMainFrame)
                            WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(PAGE_HTML.toByteArray()))
                        else WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                    override fun onPageFinished(view: WebView, url: String) { view.evaluateJavascript(script) { raw -> finish(raw) } }
                }
                wv.loadUrl(endpoint.absolute(PAGE_PATH.trimStart('/')))
            }
        }
    }

    private companion object {
        const val PAGE_PATH = "/__sb_prep.html"
        const val PAGE_HTML = "<!doctype html><meta charset=\"utf-8\"><title>SpaceBook</title>"
        /** adds [test, right, wrong, ms] rows to today in sbStudyLog:v1 and in the student's sbTP:v1 record (as prep_summary.js reads them) */
        const val LOG_JS = """
function SBLogPast(hints, rows) {
  var ls = window.localStorage;
  function pad(n) { return (n < 10 ? '0' : '') + n; }
  var d = new Date(), day = d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  function get(k) { try { return JSON.parse(ls.getItem(k) || 'null'); } catch (e) { return null; } }
  var L = get('sbStudyLog:v1');
  if (!L || typeof L !== 'object' || !L.days) L = {days: {}, before: {q: 0, c: 0, w: 0}};
  var t = L.days[day] || (L.days[day] = {q: 0, c: 0, w: 0, ms: 0});
  var keys = [];
  for (var i = 0; i < ls.length; i++) { var k = ls.key(i); if (k && k.indexOf('sbTP:v1:') === 0) keys.push(k); }
  var key = null;
  hints.forEach(function (h) { var c = 'sbTP:v1:' + h; if (!key && keys.indexOf(c) >= 0) key = c; });
  if (!key && keys.indexOf('sbTP:v1:guest') >= 0) key = 'sbTP:v1:guest';
  if (!key) { var best = -1; keys.forEach(function (k) { var v = get(k); var at = (v && v.updatedAt) || 0; if (at > best) { best = at; key = k; } }); }
  if (!key) key = 'sbTP:v1:' + (hints.length ? hints[0] : 'guest');
  var db = get(key);
  if (!db || typeof db !== 'object') db = {sessions: []};
  db.days = db.days || {};
  rows.forEach(function (r) {
    var right = r[1] | 0, wrong = r[2] | 0, ms = r[3] | 0;
    t.q += right + wrong; t.c += right; t.w += wrong; t.ms = (t.ms || 0) + ms;
    [r[0], 'all'].forEach(function (id) {
      var rec = db.days[id] || (db.days[id] = {});
      var a = rec[day] || (rec[day] = [0, 0, 0]);
      a[0] += ms; a[1] += right + wrong; a[2] += right;
    });
  });
  db.updatedAt = Date.now();
  ls.setItem('sbStudyLog:v1', JSON.stringify(L));
  ls.setItem(key, JSON.stringify(db));
  return 'ok';
}
"""
    }
}
