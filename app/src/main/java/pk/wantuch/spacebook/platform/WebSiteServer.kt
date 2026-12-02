package pk.wantuch.spacebook.platform

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * The phone's own copy of the site, served to the WebView: pages, scripts and books come from the phone first, and only what is not there goes to the
 * network. The WebView asks through [intercept]; [onMissing] is told when a book file it needs is on neither the phone nor the network.
 */
interface WebSiteServer {
    var onMissing: (path: String) -> Unit

    fun intercept(request: WebResourceRequest): WebResourceResponse?
}
