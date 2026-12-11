package pk.wantuch.spacebook.ui.sbk

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.WindowManager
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

/**
 * Opens a SpaceBook SDF file (Smart Document Format: .sdf, starts with "SDF1"; older files are .sbk, "SBK1") tapped in Files, WhatsApp, Downloads or the browser's download list, with no internet.
 * The reader page (assets/sbk_reader.html = SpaceBook-Web tools/sbk/windows-reader/reader.html, fonts inside) decrypts and shows the file
 * in this WebView. The page's Content-Security-Policy allows no network, and the page is loaded from a string: nothing is downloaded.
 * The base address is https only so the page is a "secure context" (Web Crypto needs one); no request goes to it.
 * Kept on the PC only (app code is never pushed to GitHub).
 */
class SbkActivity : ComponentActivity() {
    private var web: WebView? = null
    /** True when the file came from the picker (launcher icon): a wrong file then shows the picker again instead of closing. */
    private var picking = false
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
                Toast.makeText(this@SbkActivity, "This is not a SpaceBook SDF file.", Toast.LENGTH_LONG).show()
                if (picking) pick.launch(arrayOf("*/*")) else if (web == null) finish()
                return@launch
            }
            val page = withContext(Dispatchers.IO) {
                val html = assets.open("sbk_reader.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
                html.replace("/*SBK_EMBED*/", "window.SBK_EMBED='" + Base64.encodeToString(bytes, Base64.NO_WRAP) + "';")
            }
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
            v.webViewClient = object : WebViewClient() {
                // the page links nowhere; anything else stays out of this window
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest) = true
            }
            setContentView(v)
            web = v
        }
        w.loadDataWithBaseURL("https://sbk.spacebook.pk/", page, "text/html", "utf-8", null)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val w = web
        // the reader's meaning sheet closes with Back first
        if (w != null) w.evaluateJavascript("(function(){var s=document.getElementById('sbkSheet');if(s&&!s.hidden){s.hidden=true;return 1}return 0})()") { r ->
            if (r != "1") { @Suppress("DEPRECATION") super.onBackPressed() }
        } else @Suppress("DEPRECATION") super.onBackPressed()
    }

    override fun onDestroy() { web?.destroy(); web = null; super.onDestroy() }
}
