package pk.wantuch.spacebook.ui.legal

import pk.wantuch.spacebook.ui.components.SbIcons
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.key
import android.view.ContextThemeWrapper

/**
 * The Privacy Policy: the same page as the website's /privacy (public/privacy.html), bundled in assets/site so it opens offline.
 * Links inside the page that leave it open in the phone's browser; the in-page contents links stay in the page.
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit) = LegalPageScreen("Privacy Policy", "privacy.html", onBack)

/**
 * Terms of Service: the same page as the website's /terms (public/terms.html), bundled in assets/site so it opens offline.
 */
@Composable
fun TermsScreen(onBack: () -> Unit) = LegalPageScreen("Terms of Service", "terms.html", onBack)

/**
 * Contact Us: the same page as the website's /contact (public/contact.html), bundled in assets/site.
 * Its "Email us" button and message form are mailto: links, which open the phone's email app.
 */
@Composable
fun ContactScreen(onBack: () -> Unit) = LegalPageScreen("Contact Us", "contact.html", onBack)

/**
 * About SpaceBook: the same page as the website's /about (public/about.html), bundled in assets/site.
 * Its "Contact Us page" link opens the bundled contact.html inside the same screen.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) = LegalPageScreen("About", "about.html", onBack)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalPageScreen(title: String, asset: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onClick = onBack) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        // the page follows the app's own Light / Dark setting, not the phone's: the WebView's theme sets prefers-color-scheme
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val bg = MaterialTheme.colorScheme.background.toArgb()
        key(dark) { AndroidView(
            modifier = Modifier.fillMaxSize().padding(pad),
            factory = { base ->
                val ctx = ContextThemeWrapper(base, if (dark) android.R.style.Theme_Material_NoActionBar else android.R.style.Theme_Material_Light_NoActionBar)
                WebView(ctx).apply {
                    setBackgroundColor(bg)
                    if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.ALGORITHMIC_DARKENING)) {
                        androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false) // the page has its own dark colours
                    }
                    settings.javaScriptEnabled = true // only the page's own small script (hides the website's "Back" link, builds the email)
                    settings.allowFileAccess = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url
                            if (url.scheme == "file") return false
                            if (url.scheme == "mailto") {
                                // the email app, with the address, subject and message the page put in the link
                                val ok = runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, url)) }.isSuccess
                                if (!ok) Toast.makeText(ctx, "No email app found. Our email is info@spacebook.pk", Toast.LENGTH_LONG).show()
                                return true
                            }
                            // https links (the WhatsApp button's wa.me link opens WhatsApp when it is installed, else the browser)
                            val ok = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url.toString()))) }.isSuccess
                            if (!ok && url.host == "wa.me") Toast.makeText(ctx, "WhatsApp not found. Our WhatsApp number is 03430155606", Toast.LENGTH_LONG).show()
                            return true
                        }
                    }
                    loadUrl("file:///android_asset/site/$asset")
                }
            },
        ) }
    }
}
