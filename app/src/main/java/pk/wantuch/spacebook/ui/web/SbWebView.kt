package pk.wantuch.spacebook.ui.web

import pk.wantuch.spacebook.ui.Features
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceResponse
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONObject
import pk.wantuch.spacebook.BuildConfig
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.platform.WebSiteServer
import pk.wantuch.spacebook.domain.model.DeviceDto
import pk.wantuch.spacebook.domain.repository.SiteAddress
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.ui.reader.Lang

/** A file the page asked the app to save (SBDownload in reader_bridge.js). */
@Serializable
data class SaveFileDto(val name: String = "", val mime: String = "", val text: String = "")

/** What reader_bridge.js reports about the page on screen. */
@Serializable
data class WebPageState(
    val ready: Boolean = false,
    val pages: Int = 1,
    val page: Int = 0,
    val tab: String = "",
    val title: String = "",
    val mode: String = "",
    val rtl: Boolean = false,
    /** the section on screen ("Solved Exercises · Long Questions"); the chapter is one row of pages across all its sections */
    val part: String = "",
    val parts: List<WebPart> = emptyList(),
    /** the first / last page of the whole chapter (not just of the section) */
    val first: Boolean = true,
    val last: Boolean = true,
    /** the BISE Board centre is on screen (opened over the chapter): Back returns to the chapter */
    val board: Boolean = false,
)

/** One section of the chapter for the Contents list: tab [t], its sub-part [s] (-1 for the tab itself). A [tool] (Word Stats) is not turned to. */
@Serializable
data class WebPart(val label: String = "", val t: Int = 0, val s: Int = -1, val on: Boolean = false, val tool: Boolean = false)

/**
 * One WebView showing the SpaceBook website (the same renderer, books, meanings and animations as spacebook.pk),
 * with the website's own header and sidebar removed and one page shown at a time. The Kotlin code reaches the page only
 * through window.SBApp (assets/reader_bridge.js).
 */
class WebController(
    private val appContext: Context,
    private val endpoint: SiteAddress,
    private val json: Json,
    private val store: WebSiteServer,
    private val owner: pk.wantuch.spacebook.access.OwnerPass,
) {
    var webView: WebView? = null
        private set
    var ready by mutableStateOf(false)
        private set
    private var loadingState by mutableStateOf(true)
    /** a loading screen is up; it never stays forever: after [LOAD_LIMIT_MS] it turns into a message with Try again ([armLoadWatch]) */
    var loading: Boolean
        get() = loadingState
        private set(v) { loadingState = v; if (v) armLoadWatch() }
    private var loadingSince = 0L
    private fun armLoadWatch() {
        val mark = System.nanoTime()
        loadingSince = mark
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (loadingSince == mark && loadingState && error == null && missing == null) {
                // a question of the page is on screen (it holds the page's JavaScript): not a lost connection, wait for the answer
                if (jsDialogOpen) { armLoadWatch(); return@postDelayed }
                loadingState = false
                error = "This is taking too long. Check your internet connection and try again."
            }
        }, LOAD_LIMIT_MS)
    }

    /**
     * the page asked something with confirm()/alert() (js/core/consent.js: add a guest's saved progress to the account?). Such a box stops the
     * page's JavaScript until it is answered, so no loading watch may call that a lost connection (2026-11-22: "No connection / This is taking
     * too long" while the box was waiting). The box is the app's own dialog; a page not on screen (the warm page) keeps its question until a
     * screen takes the page ([attach]).
     */
    var jsDialogOpen by mutableStateOf(false)
        private set
    /** counts the page's "still opening" calls: the reader's own 45 s "taking too long" starts again on each (ReaderScreen) */
    var busyBeat by mutableStateOf(0)
        private set
    private var dialogShowing = false
    private var pendingDialog: (() -> Unit)? = null
    private fun jsDialogDone() {
        jsDialogOpen = false; dialogShowing = false
        if (loadingState) armLoadWatch()   // a fresh 40 s from the answer
    }
    private fun showJsDialog(message: String, confirm: Boolean, result: android.webkit.JsResult) {
        jsDialogOpen = true
        val show = show@{
            var c: Context? = ctxWrapper?.baseContext
            while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
            val act = c as? android.app.Activity
            if (act == null || act.isFinishing || act.isDestroyed) return@show false
            dialogShowing = true
            val guest = message.startsWith("Progress, study plans")
            val b = android.app.AlertDialog.Builder(act)
            if (guest) {
                b.setTitle("Add your saved progress to your account?")
                    .setMessage("Progress, study plans, practice, bookmarks or notes were saved on this phone while nobody was signed in.")
                    .setPositiveButton("Add to my account") { _, _ -> result.confirm(); jsDialogDone() }
                    .setNegativeButton("Keep on this phone") { _, _ -> result.cancel(); jsDialogDone() }
            } else {
                b.setTitle("SpaceBook").setMessage(message)
                    .setPositiveButton("OK") { _, _ -> result.confirm(); jsDialogDone() }
                if (confirm) b.setNegativeButton("Cancel") { _, _ -> result.cancel(); jsDialogDone() }
            }
            b.setOnCancelListener { result.cancel(); jsDialogDone() }
            runCatching { b.show() }.onFailure { result.cancel(); jsDialogDone() }
            true
        }
        if (!show()) pendingDialog = { if (!show()) { result.cancel(); jsDialogDone() } }
    }
    var error by mutableStateOf<String?>(null)
        private set
    var state by mutableStateOf(WebPageState())
        private set

    /**
     * The chapter this page has drawn and reported ("class|subject|call"). The page is recycled (WebPool) with the chapter still drawn, so
     * opening the SAME chapter again shows it at once: no "Opening your book" screen ([shows], ReaderScreen). Before this, every open set
     * [loading] (and recycling set it too), so a chapter already on the page still sat behind the loading bar until the page reported again.
     * The page itself checks it really still has that chapter (reader_bridge.js sameChapter); if not it says "drawing" and the loading screen
     * comes back for the full open.
     */
    var shownChapter by mutableStateOf<String?>(null)
        private set
    private var openingChapter: String? = null
    private fun chapterKey(classId: String, subjectId: String, call: String) = "$classId|$subjectId|$call"

    /** this page already shows that chapter: the reader opens it with no loading screen */
    fun shows(classId: String?, subjectId: String?, call: String?): Boolean =
        classId != null && subjectId != null && call != null && ready && webView != null && error == null && missing == null &&
            state.pages > 0 && shownChapter == chapterKey(classId, subjectId, call)

    /** how much of the page the WebView has loaded, 0..100 (the loading screens show it as a percent) */
    var pageProgress by mutableStateOf(0)
        private set

    /** the sentence or word the student tapped / held: shown by the app over the page */
    var meaning by mutableStateOf<MeaningState?>(null)
        private set

    fun dismissMeaning() { meaning = null }

    /** a book file the page asked for that is not on the phone and could not be downloaded (offline): the screen offers to download */
    var missing by mutableStateOf<String?>(null)
        private set

    /** called on the main thread: ("auth" | "end" | "start" | "error" | "done", detail) */
    var onAction: (String, String) -> Unit = { _, _ -> }

    private val main = Handler(Looper.getMainLooper())

    /** the strips of a chapter, read off this page for the app's chapter list (SBApp.chapterInfo): the raw json the page sent */
    var onChapterInfo: (String) -> Unit = {}
    /** the page logged an answer in the study record (reader_bridge.js): true when it was right; the app pays XP for it ([pk.wantuch.spacebook.domain.model.PlayState]) */
    var onAnswer: (Boolean) -> Unit = {}

    /** called once the WebView is destroyed (WebPool then warms the next one) */
    var onDestroyed: () -> Unit = {}
    private var ctxWrapper: android.content.MutableContextWrapper? = null
    private var t0 = android.os.SystemClock.elapsedRealtime()
    private var openT0 = 0L

    /** debug-only timing lines: adb logcat -s SBPERF */
    private fun perf(what: String) {
        if (BuildConfig.DEBUG) android.util.Log.i("SBPERF", "$what +${android.os.SystemClock.elapsedRealtime() - t0}ms" + if (openT0 > 0) " (open +${android.os.SystemClock.elapsedRealtime() - openT0}ms)" else "")
    }
    private var pendingAfterReady = mutableListOf<String>()
    private val css by lazy { appContext.assets.open("reader_mobile.css").bufferedReader().use { it.readText() } }
    private val bridgeJs by lazy { appContext.assets.open("reader_bridge.js").bufferedReader().use { it.readText() } }
    // the light theme of the header's sun/moon button (ui/home/HeaderLook.kt): the website's own public/sb-theme-light.css and html.sb-light
    private val themeCss by lazy { runCatching { appContext.assets.open("site/sb-theme-light.css").bufferedReader().use { it.readText() } }.getOrDefault("") }
    // the app's own dark rules for pages the website only draws light (Ask SpaceBook): assets/app_dark.css, present only in the dark look
    private val darkCss by lazy { runCatching { appContext.assets.open("app_dark.css").bufferedReader().use { it.readText() } }.getOrDefault("") }
    private fun lookJs(light: Boolean) = "(function(){var d=document;if(d.head&&!d.getElementById('sb-theme-css')){var s=d.createElement('style');s.id='sb-theme-css';" +
        "s.textContent=${quote(themeCss)};d.head.appendChild(s);}d.documentElement.classList.toggle('sb-light',$light);" +
        "var k=d.getElementById('sb-dark-app');if($light){if(k)k.remove();}else if(!k&&d.head){k=d.createElement('style');k.id='sb-dark-app';k.textContent=${quote(darkCss)};d.head.appendChild(k);}" +
        "try{localStorage.setItem('sb-theme','${if (light) "light" else "dark"}')}catch(e){}})();"
    private val lookJob = kotlinx.coroutines.MainScope().launch {
        pk.wantuch.spacebook.ui.home.HeaderLook.init(appContext)
        pk.wantuch.spacebook.ui.home.HeaderLook.light.collect { light -> webView?.evaluateJavascript(lookJs(light), null) }
    }
    // parts of the site switched off for now (Papers, Games): the website's own sb-modules.js, fed the app's switches (ui/Features.kt)
    private val modulesJs by lazy { "window.SB_FEATURES=" + Features.js + ";" + appContext.assets.open("sb-modules.js").bufferedReader().use { it.readText() } }

    inner class Host {
        @JavascriptInterface fun onReady(@Suppress("UNUSED_PARAMETER") unused: String) = main.post {
            ready = true
            perf("bridge ready")
            pendingAfterReady.forEach { run(it) }
            pendingAfterReady.clear()
        }

        @JavascriptInterface fun onState(raw: String) {
            val s = runCatching { json.decodeFromString<WebPageState>(raw) }.getOrNull() ?: return
            main.post {
                state = s
                val validContent = s.ready && s.pages > 0 && s.title.isNotBlank() && s.title != "SpaceBook - KPK Portal" && s.title != "Subjects"
                if (loading && validContent) {
                    perf("first state after open (content visible)")
                    loading = false
                }
                if (validContent && openingChapter != null && !loading) shownChapter = openingChapter
            }
        }

        /** the page's speechSynthesis.speak (see reader_bridge.js): [lang] is "en" or "ur" */
        @JavascriptInterface fun speak(id: String, text: String, lang: String, rate: Float) { main.post { speakForPage(id, text, lang, rate) } }

        @JavascriptInterface fun stopSpeech(@Suppress("UNUSED_PARAMETER") unused: String) { main.post { tts?.stop() } }

        /** this install's visitor id (32 hex): the page sends it as X-SB-Visitor, the same id the app's own requests carry, so the free allowance is counted once */
        @JavascriptInterface fun visitorId(): String = endpoint.visitor

        /** the owner's pass as the phone remembers it: the page asks it (js/sb_access.js ownerPass), so web and app agree, also after a restart */
        @JavascriptInterface fun ownerPass(): Boolean = owner.on.value

        /** the page switched the owner's pass on (right key) or off: kept on the phone, the app's own screens follow */
        @JavascriptInterface fun setOwnerPass(on: Boolean) {
            owner.set(on)
            main.post { onAction.invoke("ownerPass", if (on) "1" else "0") }
        }

        /** the page cannot check the key itself (no secure context, e.g. a developer's http address): the phone checks it. Nothing is logged or kept. */
        @JavascriptInterface fun checkOwnerKey(key: String): Boolean = pk.wantuch.spacebook.access.OwnerPass.VERIFIER.matches(key)

        @JavascriptInterface fun onAction(name: String, detail: String) {
            when (name) {
                "meaning" -> runCatching { json.decodeFromString<MeaningDto>(detail).toState() }.getOrNull()?.let { m ->
                    if (!isMathFormula(m.text)) {
                        main.post { meaning = m }
                    }
                }
                "meaningUpdate" -> runCatching { json.decodeFromString<MeaningUpdateDto>(detail) }.getOrNull()?.let { u -> main.post { meaning = meaning?.apply(u) } }
                "chapterInfo" -> main.post { onChapterInfo(detail) }
                "answer" -> main.post { onAnswer(detail == "1") }
                // the open did not find the chapter still drawn (another chapter, the Board centre ...): it is drawn the full way, with the loading screen
                "drawing" -> main.post { shownChapter = null; if (!loadingState && error == null && missing == null) loading = true }
                // a chapter open is still at work (reader_bridge.js, every 5 s): a big chapter on a slow phone takes longer than the 40 s watch,
                // which is not a lost connection (Maths 9 Unit 1, 2026-11-22). The watch starts again, up to [OPEN_LIMIT_MS] from the tap.
                "opening" -> main.post {
                    if (loadingState && error == null && missing == null && android.os.SystemClock.elapsedRealtime() - openT0 < OPEN_LIMIT_MS) {
                        busyBeat++; armLoadWatch()
                    }
                }
                "haptic" -> main.post { webView?.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) }
                "print" -> main.post { printPage() }
                // Paper Studio's Model Paper Library: a downloaded PDF (base64) written into Downloads/SpaceBook (ui/web/PdfSave.saveBytes)
                "savePdf" -> runCatching { JSONObject(detail) }.getOrNull()?.let { o -> val bytes = runCatching { android.util.Base64.decode(o.optString("b64"), android.util.Base64.DEFAULT) }.getOrNull(); if (bytes != null && bytes.isNotEmpty()) main.post { PdfSave.saveBytes(appContext, o.optString("name", "SpaceBook model paper"), bytes) } }
                "saveFile" -> runCatching { json.decodeFromString<SaveFileDto>(detail) }.getOrNull()?.let { f -> main.post { shareFile(f) } }
                // a window over the page (the plans) is open: the loading screen goes
                "pageShown" -> main.post { windowOpening = false; pageOpening = false; loading = false }
                // the page asked for the plans (js/sb_billing.js of the app): the app's own Google Play plans screen opens (ui/plans)
                "openPlans" -> main.post { pk.wantuch.spacebook.billing.PlansRequest.open(detail) }
                "error" -> main.post {
                    if (windowOpening) { windowOpening = false; loading = false; error = detail.ifBlank { "The plans did not open. Check your internet and try again." } }
                    // a section (Ask SpaceBook, Tests Preps ...) did not open: Try again instead of a loading screen that never ends
                    else if (pageOpening) { pageOpening = false; loading = false; error = detail.ifBlank { "This section did not open. Check your internet and try again." } }
                    onAction.invoke(name, detail)
                }
                else -> main.post { onAction.invoke(name, detail) }
            }
        }

        private fun isMathFormula(text: String): Boolean {
            val t = text.trim()
            if (t.isEmpty()) return true
            if (t.contains('=') || t.contains("≈") || t.contains("≠") || t.contains("≤") || t.contains("≥") || t.contains("∑") || t.contains("∫") || t.contains("√") || t.contains("ε") || t.contains("π") || t.contains("Δ") || t.contains("λ") || t.contains("μ") || t.contains("Ω") || t.contains("₀") || t.contains("₁") || t.contains("₂") || t.contains("²") || t.contains("³") || t.contains("^") || t.contains("±") || t.contains("÷") || t.contains("×") || t.contains("∝") || t.contains("∞") || t.contains("•") || t.contains("·")) return true
            if (t.startsWith("\\") || t.contains("\\hat") || t.contains("\\frac") || t.contains("\\vec") || t.contains("\\text") || t.contains("\\sqrt")) return true
            if (t.matches(Regex("^[A-Za-z0-9_+\\-*/^=()\\[\\]{}.,\\s\\\\|]{1,60}$")) && (!t.contains(" ") || t.contains("=") || t.matches(Regex(".*[0-9].*")))) {
                val commonWords = setOf("the", "is", "are", "was", "were", "in", "on", "at", "to", "for", "with", "and", "or", "by", "of", "this", "that", "from", "an", "as", "it")
                val words = t.lowercase().split(Regex("\\s+"))
                if (words.none { it in commonWords }) return true
            }
            return false
        }
    }

    /** the paper maker's Print: the phone's own print dialog (it also saves a PDF), fed by the page's print layout */
    private fun printPage() {
        val wv = webView ?: return
        // a chapter PDF's page view (js/sb_chapter_tools.js) is saved straight to Downloads, shown in the notifications (ui/web/PdfSave.kt)
        wv.evaluateJavascript("document.documentElement.classList.contains('sbdl-viewing')?(document.title||'SpaceBook chapter'):''") { r ->
            val title = runCatching { json.decodeFromString<String>(r ?: "\"\"") }.getOrDefault("")
            if (title.isNotBlank()) PdfSave.save(wv, title) { ok -> runCatching { wv.evaluateJavascript("window.SBPdfSaved&&SBPdfSaved($ok)", null) } } else printDialog(wv)
        }
    }

    private fun printDialog(wv: android.webkit.WebView) {
        runCatching {
            val pm = wv.context.getSystemService(Context.PRINT_SERVICE) as android.print.PrintManager
            val name = "SpaceBook paper"
            pm.print(name, wv.createPrintDocumentAdapter(name), android.print.PrintAttributes.Builder().setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4).build())
        }.onFailure { Toast.makeText(appContext, "Printing is not available on this phone.", Toast.LENGTH_LONG).show() }
    }

    /** a file the page made (the data download): written to the app's cache and offered to the phone's share sheet, so the student can save or send it */
    private fun shareFile(f: SaveFileDto) {
        runCatching {
            val dir = java.io.File(appContext.cacheDir, "exports").apply { mkdirs() }
            val safe = f.name.filter { it.isLetterOrDigit() || it in "-_." }.ifBlank { "spacebook-file" }
            val file = java.io.File(dir, safe).apply { writeText(f.text) }
            val uri = androidx.core.content.FileProvider.getUriForFile(appContext, appContext.packageName + ".files", file)
            val send = Intent(Intent.ACTION_SEND).setType(f.mime.ifBlank { "application/octet-stream" })
                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            appContext.startActivity(Intent.createChooser(send, "Save or send your data").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Toast.makeText(appContext, "Could not save the file.", Toast.LENGTH_LONG).show() }
    }

    // ---- speech for the page (the Animate Solution voice): Android's own text-to-speech, nothing is sent anywhere ----
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var afterTts: (() -> Unit)? = null

    private fun withTts(then: () -> Unit) {
        if (ttsReady && tts != null) { then(); return }
        afterTts = then
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            main.post { val job = afterTts; afterTts = null; job?.invoke() }
        }.also { t ->
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) = spoken(utteranceId, true)
                @Deprecated("deprecated in API") override fun onError(utteranceId: String?) = spoken(utteranceId, false)
                override fun onError(utteranceId: String?, errorCode: Int) = spoken(utteranceId, false)
            })
        }
    }

    private fun spoken(utteranceId: String?, ok: Boolean) {
        val id = utteranceId?.takeIf { it.startsWith("pg:") }?.removePrefix("pg:") ?: return      // only the last part of a long text reports
        pageSpeechDone(id, ok)
    }

    private fun pageSpeechDone(id: String, ok: Boolean) {
        main.post { webView?.evaluateJavascript("window.SBSpeechDone&&SBSpeechDone(${quote(id)},$ok)", null) }
    }

    private fun speakForPage(id: String, text: String, lang: String, rate: Float) = withTts {
        val t = tts
        val locale = Lang.locale(lang)
        if (t == null || !ttsReady) return@withTts pageSpeechDone(id, false)
        if (t.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) {
            Toast.makeText(appContext, "This phone has no ${Lang.name(lang)} voice. Add it in Settings > Text-to-speech.", Toast.LENGTH_LONG).show()
            return@withTts pageSpeechDone(id, false)
        }
        t.language = locale
        t.setSpeechRate(rate.coerceIn(0.5f, 2f))
        val parts = text.trim().chunked(3500)
        if (parts.isEmpty()) return@withTts pageSpeechDone(id, true)
        parts.forEachIndexed { i, part ->
            t.speak(part, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, if (i == parts.lastIndex) "pg:$id" else "pg-part:$id:$i")
        }
    }

    /** Runs [js] now, or as soon as the page's bridge reports ready. */
    fun run(js: String) {
        val wv = webView
        if (wv == null || !ready) { pendingAfterReady.add(js); return }
        wv.evaluateJavascript(js, null)
    }

    private fun quote(s: String) = JSONObject.quote(s)

    fun openChapter(classId: String, subjectId: String, call: String, page: Int, tab: String = "") {
        val instant = shows(classId, subjectId, call)
        openingChapter = chapterKey(classId, subjectId, call)
        if (!instant) shownChapter = null
        loading = !instant; missing = null; meaning = null
        openT0 = android.os.SystemClock.elapsedRealtime(); perf("openChapter" + if (instant) " (already drawn: no loading screen)" else "")
        run("SBApp.open(${quote(classId)},${quote(subjectId)},${quote(call)},$page,${quote(tab)})")
    }

    /** draws the chapter on this (unseen) page and reads its Board line and tabs off it; the answer comes through [onChapterInfo] */
    fun chapterInfo(classId: String, subjectId: String, call: String) {
        openingChapter = chapterKey(classId, subjectId, call)      // the page draws that chapter now
        run("SBApp.chapterInfo&&SBApp.chapterInfo(${quote(classId)},${quote(subjectId)},${quote(call)})")
    }

    /**
     * The book's data files are read and run now, while the student looks at its chapter list, as the website does when a book is tapped
     * (js/sb_prefetch.js + openSubject): the chapter tap that follows only draws the chapter. Nothing on screen changes and no state is reported.
     */
    fun prepareSubject(classId: String, subjectId: String) = run("SBApp.prepareSubject&&SBApp.prepareSubject(${quote(classId)},${quote(subjectId)})")

    /** a section of the site: loading until the page reports it on screen ("pageShown"); after 40 s, or on an "error", Try again */
    private var pageOpening = false
    private var pageOpenSeq = 0
    fun openPage(name: String) {
        loading = true; error = null; pageOpening = true; shownChapter = null; openingChapter = null
        val seq = ++pageOpenSeq
        run("SBApp.openPage(${quote(name)})")
        watchPageOpen(seq)
    }
    private fun watchPageOpen(seq: Int) {
        main.postDelayed({
            if (seq == pageOpenSeq && pageOpening && loading && error == null && missing == null) {
                if (jsDialogOpen) { watchPageOpen(seq); return@postDelayed }   // the page waits for an answer, not for the network
                pageOpening = false; loading = false
                error = "This is taking too long. Check your internet and try again."
            }
        }, 40_000)
    }

    /** a test (PST, CT ...) on its tab: "practice" | "mock" | "mistakes" | "history" | "stats" */
    fun openTestPrep(testId: String, tab: String) { loading = true; run("SBApp.openTestPrep(${quote(testId)},${quote(tab)})") }

    fun openPlan(planId: String) { loading = true; run("SBApp.openPlan(${quote(planId)})") }

    /** the website deletes the plan and reports ("done", text) through [onAction] */
    fun deletePlan(planId: String) { loading = true; run("SBApp.deletePlan(${quote(planId)})") }

    /** the website clears the student's word marks (My Vocabulary) and reports ("done", text) through [onAction] */
    fun resetWords() { loading = true; run("SBApp.resetWords()") }

    /** "tests-preps" | "study-plan" | ..., optionally "tests-preps:<test>:<tab>", "study-plan:<plan id>" or "study-plan-delete:<plan id>" (what Home links to) */
    fun openFeature(spec: String) {
        val p = spec.split(':')
        when {
            p[0] == "tests-preps" && p.size >= 2 && p[1].isNotBlank() -> openTestPrep(p[1], p.getOrElse(2) { "practice" })
            p[0] == "study-plan" && p.size >= 2 && p[1].isNotBlank() -> openPlan(p[1])
            p[0] == "study-plan-delete" && p.size >= 2 && p[1].isNotBlank() -> deletePlan(p[1])
            p[0] == "words-reset" -> resetWords()
            // Tests Preps' Word Bank tab: the website's Word Bank page (js/sb_word_bank.js), reported on screen with "pageShown"
            p[0] == "word-bank" -> openPage("word-bank")
            p[0] == "account" -> { loading = true; run("SBApp.openAccount()") }
            // the website's plans window ("plans" or "plans:<class>:<subject>") and "My plans" (js/sb_billing.js): the same prices, payment and account as the website.
            // The window opens over the page without a book, so nothing else ends the loading screen: the page says when it is open ("pageShown").
            p[0] == "plans" -> openWindow("SBApp.openPlans(${quote(p.getOrElse(1) { "" })}, ${quote(p.getOrElse(2) { "" })})")
            p[0] == "my-plans" -> openWindow("SBApp.openMyPlans()")
            // Grammar Stats on one language (Home's Project Stats links to it): "grammar-stats:en|ur|ps|ar"
            p[0] == "grammar-stats" -> { loading = true; run("SBApp.openGrammar(${quote(p.getOrElse(1) { "en" })})") }
            else -> openPage(p[0])
        }
    }
    /** a window the page opens over itself (the plans): loading until the page reports it open, an error with Try again if it does not open */
    private var windowOpening = false
    private fun openWindow(call: String) {
        loading = true; error = null; windowOpening = true
        run("Promise.resolve($call).then(function (ok) { if (ok) SBHost.onAction('pageShown', ''); })")
        main.postDelayed({
            if (windowOpening && loading && error == null) {
                windowOpening = false; loading = false
                error = "The plans did not open. Check your internet and try again."
            }
        }, 25_000)
    }

    /** the website's arcade over the page on screen; it reports ("gamesClosed") through [onAction] when it closes itself */
    fun openGames() = run("SBApp.openGames()")
    fun gamesBack() = run("SBApp.gamesBack()")
    fun closeGames() = run("SBApp.closeGames()")
    fun go(page: Int) = run("SBApp.go($page)")
    fun next() = run("SBApp.next()")
    fun prev() = run("SBApp.prev()")
    fun setMode(paginate: Boolean) = run("SBApp.setMode({paginate:$paginate})")
    fun clickTab(label: String) = run("SBApp.clickTab(${quote(label)})")
    fun openPart(t: Int, s: Int) = run("SBApp.openPart($t,$s)")
    /** the BISE Board centre of this chapter's book (Classes 9-12), as the strip over a chapter opens it on the website */
    fun openBoard() = run("SBApp.openBoard&&SBApp.openBoard()")
    /** from the Board centre back to the chapter and tab it was opened over */
    fun boardBack() = run("SBApp.boardBack&&SBApp.boardBack()")
    /** [syncOn] is the owner's switch as the server published it: the page follows it (it does not switch sync on by itself) */
    fun signIn(user: UserDto, device: DeviceDto, syncOn: Boolean) =
        run("SBApp.setAuth(${json.encodeToString(UserDto.serializer(), user)},${json.encodeToString(DeviceDto.serializer(), device)},{syncV2:$syncOn})")
    fun signOut() = run("SBApp.clearAuth()")

    fun pageText(callback: (String) -> Unit) {
        val wv = webView ?: return callback("")
        wv.evaluateJavascript("SBApp.pageText()") { raw -> callback(runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")) }
    }

    /** the section's lessons for the Lessons view (reader_bridge.js SBApp.lessons): one per heading, with the page it opens */
    fun lessons(callback: (List<pk.wantuch.spacebook.ui.reader.WebLesson>) -> Unit) {
        val wv = webView ?: return callback(emptyList())
        wv.evaluateJavascript("window.SBApp&&SBApp.lessons?SBApp.lessons():'[]'") { raw ->
            val v = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("[]")
            callback(pk.wantuch.spacebook.ui.reader.WebLesson.parse(v))
        }
    }

    /** the open book for Ask AI as JSON (reader_bridge.js SBApp.readingContext): class, subject, unit, page on screen, page texts; null outside a book */
    fun readingContext(callback: (String?) -> Unit) {
        val wv = webView ?: return callback(null)
        wv.evaluateJavascript("window.SBApp&&SBApp.readingContext?SBApp.readingContext():'null'") { raw ->
            val v = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrNull()
            callback(v?.takeIf { it.startsWith("{") })
        }
    }

    fun selectedText(callback: (String) -> Unit) {
        val wv = webView ?: return callback("")
        wv.evaluateJavascript("SBApp.selectedText()") { raw -> callback(runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")) }
    }

    fun reload() {
        error = null; missing = null; ready = false; loading = true; shownChapter = null
        webView?.loadUrl(entryUrl())
    }

    fun entryUrl(): String = endpoint.absolute("lazy.html")

    @SuppressLint("SetJavaScriptEnabled")
    fun create(context: Context, textZoom: Int): WebView {
        webView?.let { return it }
        val wrapper = android.content.MutableContextWrapper(context)
        ctxWrapper = wrapper
        t0 = android.os.SystemClock.elapsedRealtime()
        val wv = WebView(wrapper)
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        wv.setOnScrollChangeListener { _, _, y, _, oldY -> WebScrollSignal.listener?.invoke(y, y - oldY) }
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            mediaPlaybackRequiresUserGesture = true
            setSupportZoom(false)
            builtInZoomControls = false
            this.textZoom = textZoom
            // Android raises every font under 8px to 8px; Paper Studio shows the A4 paper scaled down (zoom 47%), so its small text was enlarged and the paper header overflowed on the phone
            minimumFontSize = 1
            minimumLogicalFontSize = 1
            userAgentString = userAgentString + " SpaceBookApp/${BuildConfig.VERSION_NAME}"
        }
        wv.overScrollMode = WebView.OVER_SCROLL_NEVER
        wv.addJavascriptInterface(Host(), "SBHost")
        // pages, scripts and books come from the phone's own copy first (SiteStore); only the API and anything new goes to the network
        store.onMissing = { path -> main.post { missing = path; loading = false } }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = store.intercept(request)

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                ready = false; pageProgress = 0; shownChapter = null; perf("page started")
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (!isSite(url)) return
                perf("page finished")
                view.evaluateJavascript(
                    "(function(){if(!document.getElementById('sbapp-css')){var s=document.createElement('style');s.id='sbapp-css';" +
                        "s.textContent=${quote(css)};document.head.appendChild(s);}document.documentElement.classList.add('sbapp');})();",
                    null,
                )
                view.evaluateJavascript(modulesJs, null)
                view.evaluateJavascript(lookJs(pk.wantuch.spacebook.ui.home.HeaderLook.light.value), null)
                view.evaluateJavascript(bridgeJs, null)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                if (isSite(uri.toString())) return false
                // anything that is not the SpaceBook site (a textbook link, a video) opens in the phone's browser
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return true
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, err: WebResourceError) {
                if (request.isForMainFrame) {
                    error = "Could not reach SpaceBook. Check your internet and try again."
                    loading = false
                }
            }
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) { pageProgress = newProgress }
            override fun onPermissionRequest(request: android.webkit.PermissionRequest) = request.deny()
            override fun onJsConfirm(view: WebView, url: String?, message: String?, result: android.webkit.JsResult): Boolean {
                showJsDialog(message.orEmpty(), true, result); return true
            }
            override fun onJsAlert(view: WebView, url: String?, message: String?, result: android.webkit.JsResult): Boolean {
                showJsDialog(message.orEmpty(), false, result); return true
            }
        }
        webView = wv
        wv.loadUrl(entryUrl())
        return wv
    }

    /** Pre-builds the page (called by WebPool while the app is idle) so that opening a book finds it already loaded. */
    fun warmUp(context: Context) {
        val dm = context.resources.displayMetrics
        val wv = create(context, 100)
        wv.measure(android.view.View.MeasureSpec.makeMeasureSpec(dm.widthPixels, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec((dm.heightPixels * 0.8).toInt(), android.view.View.MeasureSpec.EXACTLY))
        wv.layout(0, 0, wv.measuredWidth, wv.measuredHeight)
    }

    /** Hands the (possibly pre-built) WebView to a screen: the screen's context takes over, and it leaves any old parent. */
    fun attach(context: Context, textZoom: Int): WebView {
        val wv = create(context, textZoom)
        ctxWrapper?.baseContext = context
        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        store.onMissing = { path -> main.post { missing = path; loading = false } }
        t0 = android.os.SystemClock.elapsedRealtime(); perf("attached (ready=$ready)")
        // a question the page asked while it was not on screen: shown now that a screen has it
        pendingDialog?.let { d -> pendingDialog = null; main.post { if (!dialogShowing) d() } }
        return wv
    }

    fun reset() {
        loading = true
        error = null
        missing = null
        meaning = null
        tts?.stop()
        store.onMissing = {}
        (webView?.parent as? android.view.ViewGroup)?.removeView(webView)
        ctxWrapper?.baseContext = appContext
    }

    fun destroy() {
        pendingDialog = null; jsDialogOpen = false; dialogShowing = false
        tts?.stop(); tts?.shutdown(); tts = null; ttsReady = false
        store.onMissing = {}
        webView?.apply { stopLoading(); removeJavascriptInterface("SBHost"); destroy() }
        webView = null
        lookJob.cancel()
        ctxWrapper?.baseContext = appContext
        onDestroyed()
    }

    private fun isSite(url: String): Boolean {
        val u = Uri.parse(url)
        return u.host == endpoint.host
    }
}

/**
 * [destroyOnDispose] false for a screen that hands its page back to WebPool when it closes (the reader): the page, with the book it has already
 * run, is then kept for the next chapter instead of being thrown away and built again from lazy.html (seconds on a phone).
 */
@Composable
fun SbWebView(controller: WebController, textZoom: Int, modifier: Modifier = Modifier, destroyOnDispose: Boolean = true) {
    DisposableEffect(controller) { onDispose { if (destroyOnDispose) controller.destroy() } }
    var created by remember { mutableStateOf(false) }
    AndroidView(
        modifier = modifier,
        factory = { ctx -> controller.attach(ctx, textZoom).also { created = true } },
        update = { wv -> if (wv.settings.textZoom != textZoom) wv.settings.textZoom = textZoom },
    )
}

/** the longest a loading screen of the website inside the app may stay before it says so and offers Try again */
private const val LOAD_LIMIT_MS = 40_000L
/** the longest a chapter open that the page says is still at work is waited for, from the tap */
private const val OPEN_LIMIT_MS = 150_000L
