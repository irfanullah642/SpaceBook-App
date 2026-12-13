package pk.wantuch.spacebook.ui.sbk

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream

/** The reader page's address: never fetched, the page is given from memory (shouldInterceptRequest). Same host as before, so the reader's saved settings stay. */
private const val HOST = "sbk.spacebook.pk"

/**
 * Opens a SpaceBook SPDF file (Smart PDF: .spdf, starts with "SDF1"; also .sdf, and older .sbk files, "SBK1") tapped in Files, WhatsApp, Downloads or the browser's download list, with no internet.
 * The reader page (assets/sbk_reader.html = SpaceBook-Web tools/sbk/windows-reader/reader.html, fonts inside) decrypts and shows the file
 * in this WebView. The page's Content-Security-Policy allows no network, and the page is loaded from a string: nothing is downloaded.
 * The base address is https only so the page is a "secure context" (Web Crypto needs one); no request goes to it.
 * Kept on the PC only (app code is never pushed to GitHub).
 */
class SbkActivity : ComponentActivity() {
    private var web: WebView? = null
    /** True when the file came from the picker (launcher icon): a wrong file then shows the picker again instead of closing. */
    private var picking = false
    /** the keys the shown page was given: after activating in the browser, the file is shown again with the new key */
    private var loadedVars: String? = null
    // the reader page with the file in it, given to the WebView from memory (1.1.10, 2026-12-12: no more loadDataWithBaseURL, which showed
    // "Webpage not available" / a blank page on some phones; a big file has no size limit, and no request ever goes to the network)
    @Volatile private var pageBytes: ByteArray? = null
    private var current: Uri? = null
    private var speaker: SbkSpeaker? = null
    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) { if (web == null) finish() } else load(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!pk.wantuch.spacebook.security.Integrity.ok(this)) { finishAndRemoveTask(); return }
        if (!pk.wantuch.spacebook.BuildConfig.DEBUG) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        open(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // the launcher icon tapped again while a book is open: keep showing it
        if (intent.data == null && intent.action == Intent.ACTION_MAIN && web != null) return
        setIntent(intent)
        open(intent)
    }

    private fun open(intent: Intent?) {
        intent?.data?.let { if (it.scheme == "spacebook-spdf-app") { activate(it); return } }
        val uri: Uri? = intent?.data ?: (if (android.os.Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent?.getParcelableExtra(Intent.EXTRA_STREAM))
        if (uri == null) { picking = true; pick.launch(arrayOf("*/*")); return }   // started from the "SpaceBook Reader" icon
        picking = false
        load(uri)
    }

    private fun load(uri: Uri) {
        lifecycleScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null || bytes.size < 52 || String(bytes, 0, 4, Charsets.US_ASCII) !in setOf("SDF1", "SBK1")) {
                Toast.makeText(this@SbkActivity, "This is not an SPDF file.", Toast.LENGTH_LONG).show()
                if (picking) pick.launch(arrayOf("*/*")) else if (web == null) finish()
                return@launch
            }
            val vars = SpdfLock.pageVars(this@SbkActivity)
            val page = withContext(Dispatchers.IO) {
                val html = assets.open("sbk_reader.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
                // the account keys and the Activate link (locked files, SpdfLock), then the file itself
                html.replace("/*SBK_EMBED*/", vars + "window.SBK_EMBED='" + Base64.encodeToString(bytes, Base64.NO_WRAP) + "';")
            }
            loadedVars = vars
            current = uri
            SpdfLock.setLast(this@SbkActivity, uri)
            show(page)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun show(page: String) {
        val w = web ?: WebView(this).also { v ->
            v.settings.javaScriptEnabled = true
            v.settings.domStorageEnabled = true            // remembers Urdu / Pashto / Arabic and the "meaning under each line" switch
            v.settings.allowFileAccess = false
            v.settings.allowContentAccess = false
            v.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            v.settings.textZoom = 100
            v.isLongClickable = false
            v.setOnLongClickListener { true }              // no "copy" menu: the reader also blocks copying
            // 🔊 in the reader: the phone's own voices
            v.addJavascriptInterface(SbkSpeaker(this).also { speaker = it }, "SBKHost")
            v.webViewClient = object : WebViewClient() {
                // the page's only link is "Activate" (spacebook.pk): it opens in the phone's browser, never in this window
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                    val u = request.url
                    if (u.scheme == "https" || u.scheme == "http") openInBrowser(u)
                    return true
                }
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                    val u = request.url
                    val page = pageBytes
                    if (page != null && u.host == HOST && u.path == "/index.html")
                        return WebResourceResponse("text/html", "utf-8", 200, "OK", mapOf("Cache-Control" to "no-store"), ByteArrayInputStream(page))
                    return WebResourceResponse("text/plain", "utf-8", 404, "Offline", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                // the page's process died (a big file, little memory): show the file again instead of a blank screen
                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    if (web === view) {
                        web = null
                        view.destroy()
                        val again = current
                        if (again != null && !isFinishing && !isDestroyed) { loadedVars = null; load(again) } else finish()
                    }
                    return true
                }
            }
            setContentView(v)
            web = v
        }
        pageBytes = page.toByteArray(Charsets.UTF_8)
        w.loadUrl("https://" + HOST + "/index.html?t=" + System.nanoTime())
    }

    private fun openInBrowser(u: Uri) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)) }
            .onFailure { Toast.makeText(this, "No browser on this phone can open the link.", Toast.LENGTH_LONG).show() }
    }

    /** spacebook-spdf-app://activate/<payload>: spacebook.pk hands this phone the account's SPDF key after "Activate" */
    private fun activate(link: Uri) {
        when (SpdfLock.acceptLink(this, link)) {
            is SpdfLock.Result.Ok -> Toast.makeText(this, "Activated: your SPDF files open on this phone · ایکٹیویٹ ہو گیا", Toast.LENGTH_LONG).show()
            SpdfLock.Result.OtherDevice -> Toast.makeText(this, "This activation is for another phone", Toast.LENGTH_LONG).show()
            SpdfLock.Result.Bad -> Toast.makeText(this, "This activation link is not valid", Toast.LENGTH_LONG).show()
        }
        // show the file again (now with its key), or the last one opened
        val again = current ?: SpdfLock.last(this)?.takeIf { u -> runCatching { contentResolver.openInputStream(u)!!.close(); true }.getOrDefault(false) }
        if (again != null) { picking = false; loadedVars = null; load(again) } else if (web == null) finish()
    }

    override fun onResume() {
        super.onResume()
        val was = loadedVars
        val now = current
        if (web != null && was != null && now != null && was != SpdfLock.pageVars(this)) load(now)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val w = web
        // the reader's windows (meaning, solution, zoomed diagram, search) close with Back first
        if (w != null) w.evaluateJavascript("(function(){if(window.sbkBack)return window.sbkBack();var s=document.getElementById('sbkSheet');if(s&&!s.hidden){s.hidden=true;return 1}return 0})()") { r ->
            if (r != "1") { @Suppress("DEPRECATION") super.onBackPressed() }
        } else @Suppress("DEPRECATION") super.onBackPressed()
    }

    override fun onDestroy() { speaker?.shutdown(); speaker = null; web?.destroy(); web = null; super.onDestroy() }
}
