package pk.wantuch.spacebook.ui.jobs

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import pk.wantuch.spacebook.BuildConfig
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.home.HeaderLook

/**
 * Jobs tab (2026-11-28; the website's Home > Jobs): the same feed as the website (public/sb-jobs.js on the page /jobs/app, no site header or footer),
 * with the category chips, filters, search, Saved and the job details. "Open full page" shows the job's own page (/jobs/<name>) in this view.
 * The ads are added in the admin's /manage/jobs; links to other sites (Apply, official ad) open outside the app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun JobsScreen(app: AppViewModel, onBack: () -> Unit, onPractise: () -> Unit = {}, jobsVm: JobsViewModel = androidx.hilt.navigation.compose.hiltViewModel()) {
    val readiness by jobsVm.readiness.collectAsState()
    val light by HeaderLook.light.collectAsState()
    val start = remember { app.siteUrl("jobs/app") + if (HeaderLook.light.value) "?theme=light" else "" }
    val host = remember { Uri.parse(start).host }
    var web by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    BackHandler { val w = web; if (w != null && w.canGoBack()) w.goBack() else onBack() }
    // the header's sun / moon button changes the page at once, without loading it again
    LaunchedEffect(light) { web?.evaluateJavascript("document.documentElement.classList.toggle('sb-light',$light)", null) }
    Box(Modifier.fillMaxSize()) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true      // the Saved jobs are kept here (localStorage)
                settings.userAgentString = settings.userAgentString + " SpaceBookApp/${BuildConfig.VERSION_NAME}"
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
        if (failed) Text("Jobs could not be loaded. Check your internet and try again.", Modifier.align(Alignment.Center).padding(24.dp))
        readiness?.let { r -> pk.wantuch.spacebook.ui.home.ReadinessBanner(r, onPractise, Modifier.align(Alignment.BottomCenter).padding(12.dp)) }
    }
}
