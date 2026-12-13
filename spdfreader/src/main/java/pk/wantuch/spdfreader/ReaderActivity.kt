package pk.wantuch.spdfreader

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Gravity
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import java.io.ByteArrayInputStream

/**
 * Shows a SpaceBook SPDF file (.spdf; also .sdf and older .sbk files): it must start with "SDF1" or "SBK1". The reader page
 * (assets/spdf_reader.html, fonts inside) decrypts and shows it in a WebView. The file's bytes are put into the page as base64
 * (the page's SBK_EMBED marker) and the page is loaded from a string. The app has no INTERNET permission, the page's
 * Content-Security-Policy allows no network and every request the WebView would make is answered here with nothing.
 * The base address is https only so the page is a "secure context" (Web Crypto needs one); it is Android's reserved local-assets host.
 * 1.2.1 (2026-12-12, "webpage not available" / blank on some phones): the page is no longer handed over as one long string
 * (loadDataWithBaseURL, the whole file as base64 inside it); the WebView asks for BASE + index.html and gets the page from memory here,
 * so a big file has no size limit and a reload shows the file again. If the WebView's page process dies (a big file on a phone with
 * little memory) the file is opened again instead of a blank or error screen.
 */
class ReaderActivity : Activity() {
    private var web: WebView? = null
    private var worker: Thread? = null
    private var speaker: SbkSpeaker? = null
    @Volatile private var loadedVars: String? = null
    @Volatile private var pageBytes: ByteArray? = null
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
        showLoading()
        open(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadedVars = null                                  // onResume does not load it a second time
        open(intent)
    }

    private fun uriOf(intent: Intent?): Uri? = intent?.data ?: if (intent?.action == Intent.ACTION_SEND) {
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
    } else null

    private fun open(intent: Intent?) {
        val uri = uriOf(intent)
        if (uri == null) { fail(R.string.cannot_read); return }
        val remember = intent?.getBooleanExtra(EXTRA_PICKED, false) == true || intent?.getBooleanExtra(EXTRA_FROM_APP, false) != true
        worker?.interrupt()
        worker = Thread {
            var problem = 0
            val page: String? = try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                when {
                    bytes == null -> { problem = R.string.cannot_read; null }
                    bytes.size < 52 || String(bytes, 0, 4, Charsets.US_ASCII) !in MAGIC -> { problem = R.string.not_spdf; null }
                    else -> {
                        val html = assets.open("spdf_reader.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
                        // the account keys and the Activate link (locked files), then the file itself
                        val vars = SpdfLock.pageVars(this)
                        loadedVars = vars
                        html.replace("/*SBK_EMBED*/", vars + "window.SBK_EMBED='" + Base64.encodeToString(bytes, Base64.NO_WRAP) + "';")
                    }
                }
            } catch (e: OutOfMemoryError) { problem = R.string.too_big; null
            } catch (e: Exception) { problem = R.string.cannot_read; null }
            if (page != null && remember) Recents.add(this, uri)
            if (page != null) SpdfLock.setLast(this, uri)
            main.post {
                if (isFinishing || isDestroyed) return@post
                if (page == null) fail(problem) else show(page)
            }
        }.also { it.start() }
    }

    private fun fail(msg: Int) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        if (web == null) finish()
    }

    private fun showLoading() {
        val box = FrameLayout(this).apply { setBackgroundColor(Color.WHITE) }
        box.addView(ProgressBar(this), FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        setContentView(box)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun show(page: String) {
        val w = web ?: WebView(this).also { v ->
            v.settings.javaScriptEnabled = true
            v.settings.domStorageEnabled = true            // remembers Urdu / Pashto / Arabic and the "meaning under each line" switch
            v.settings.allowFileAccess = false
            v.settings.allowContentAccess = false
            v.settings.blockNetworkLoads = true
            v.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            v.settings.setGeolocationEnabled(false)
            v.settings.textZoom = 100
            v.isLongClickable = false
            v.setOnLongClickListener { true }              // no "copy" menu: the reader also blocks copying
            // 🔊 in the reader: the phone's own voices
            v.addJavascriptInterface(SbkSpeaker(this).also { speaker = it }, "SBKHost")
            v.webViewClient = object : WebViewClient() {
                // the page's only link is "Activate" (spacebook.pk): it opens in the phone's browser, never in this window
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val u = request.url
                    if (u.scheme == "https" || u.scheme == "http") openInBrowser(u)
                    return true
                }
                // the reader page itself comes from memory; nothing ever leaves the phone: any other request gets an empty answer
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                    val u = request.url
                    val page = pageBytes
                    if (page != null && u.host == HOST && u.path == PAGE_PATH)
                        return WebResourceResponse("text/html", "utf-8", 200, "OK", mapOf("Cache-Control" to "no-store"), ByteArrayInputStream(page))
                    return WebResourceResponse("text/plain", "utf-8", 404, "Offline", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                // the page's process died (a big file, little memory): open the file again in a new WebView, never a blank screen
                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    if (web === view) {
                        web = null
                        (view.parent as? android.view.ViewGroup)?.removeView(view)
                        view.destroy()
                        if (!isFinishing && !isDestroyed) { showLoading(); loadedVars = null; open(intent) }
                    }
                    return true
                }
            }
            val holder = FrameLayout(this).apply { setBackgroundColor(Color.WHITE) }
            holder.addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            holder.padForSystemBars()
            setContentView(holder)
            web = v
        }
        pageBytes = page.toByteArray(Charsets.UTF_8)
        w.loadUrl(BASE + "index.html?t=" + System.nanoTime())
    }

    private fun openInBrowser(u: Uri) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)) }
            .onFailure { Toast.makeText(this, R.string.no_browser, Toast.LENGTH_LONG).show() }
    }

    /** Back from the browser after activating: show the file again with the new key. */
    override fun onResume() {
        super.onResume()
        val was = loadedVars
        if (web != null && was != null && was != SpdfLock.pageVars(this)) open(intent)
    }

    /** Back closes the reader's windows first (meaning, solution, zoomed diagram, search), then the reader. */
    private fun back() {
        val w = web
        if (w == null) { finish(); return }
        w.evaluateJavascript("(function(){if(window.sbkBack)return window.sbkBack();var s=document.getElementById('sbkSheet');if(s&&!s.hidden){s.hidden=true;return 1}return 0})()") { r ->
            if (r != "1") finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { back() }

    override fun onDestroy() {
        worker?.interrupt()
        speaker?.shutdown(); speaker = null
        web?.let { (it.parent as? android.view.ViewGroup)?.removeView(it); it.destroy() }
        web = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FROM_APP = "pk.wantuch.spdfreader.FROM_APP"
        const val EXTRA_PICKED = "pk.wantuch.spdfreader.PICKED"
        private val MAGIC = setOf("SDF1", "SBK1")
        private const val HOST = "appassets.androidplatform.net"
        private const val PAGE_PATH = "/spdf/index.html"
        private const val BASE = "https://$HOST/spdf/"
    }
}
