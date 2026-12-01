package pk.wantuch.spacebook.ui.affiliate

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import pk.wantuch.spacebook.BuildConfig
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.components.SbIcons

/**
 * Affiliate Program (2026-11-25): the website's own pages, live: /affiliate-program (join) and /affiliate (the affiliate's dashboard).
 * The app's sign-in cookie is already in the WebView's cookie store (Network.kt WebViewCookieJar), so the person is signed in here.
 * Every money figure is worked out on the server; this screen only shows the page. Other sites (wa.me ...) open outside the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AffiliateScreen(app: AppViewModel, onBack: () -> Unit) {
    val start = remember { app.siteUrl("affiliate-program") }
    val host = remember { Uri.parse(start).host }
    var web by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val back = { val w = web; if (w != null && w.canGoBack()) w.goBack() else onBack() }
    BackHandler { back() }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Affiliate Program") }, navigationIcon = { IconButton(onClick = back) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF064E3B), titleContentColor = Color.White, navigationIconContentColor = Color.White))
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = settings.userAgentString + " SpaceBookApp/${BuildConfig.VERSION_NAME}"
                    android.webkit.CookieManager.getInstance().setAcceptCookie(true)
                    addJavascriptInterface(PictureSaver(ctx), "SBAndroid")   // the share pictures of the affiliate page are saved to the Gallery (a WebView cannot download a picture it draws itself)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url
                            if ((url.scheme == "https" || url.scheme == "http") && url.host == host) return false
                            val ok = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url)) }.isSuccess
                            if (!ok) Toast.makeText(ctx, if (url.host == "wa.me") "WhatsApp not found on this phone." else "No app can open this link.", Toast.LENGTH_LONG).show()
                            return true
                        }
                        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) { loading = true; failed = false }
                        override fun onPageFinished(view: WebView, url: String?) { loading = false }
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                            if (request.isForMainFrame) failed = true
                        }
                    }
                    loadUrl(start)
                    web = this
                }
            })
            if (loading) LinearProgressIndicator(Modifier.align(Alignment.TopCenter))
            if (failed) Text("Could not open the Affiliate Program. Check your internet and try again.", Modifier.align(Alignment.Center).padding(24.dp))
        }
    }
}

/** Saves a picture the affiliate page drew (PNG, base64) to Pictures/SpaceBook through MediaStore: no storage permission is needed. Only pages of the site itself are loaded in this WebView. */
class PictureSaver(private val ctx: android.content.Context) {
    @android.webkit.JavascriptInterface
    fun savePicture(base64: String, name: String): String = runCatching {
        val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60).ifBlank { "spacebook.png" }
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, safe)
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SpaceBook")
        }
        val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
        ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
        "ok"
    }.getOrDefault("fail")
}
