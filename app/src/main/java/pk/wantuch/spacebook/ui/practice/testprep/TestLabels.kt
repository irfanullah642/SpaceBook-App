package pk.wantuch.spacebook.ui.practice.testprep

import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/** Android's print dialog for a page of HTML (Save as PDF works there); the WebView is kept until the print job has its document */
internal var printView: WebView? = null

internal fun printHtml(context: android.content.Context, job: String, html: String) {
    val wv = WebView(context)
    printView = wv
    wv.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val pm = context.getSystemService(android.content.Context.PRINT_SERVICE) as? PrintManager ?: return
            pm.print(job, view.createPrintDocumentAdapter(job), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
        }
    }
    wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

internal fun hms(s: Int) = "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)

internal fun optTab(o: String) = when (o) { "CLASS" -> Tab.CLASS; "SUBJECT", "RANGE" -> Tab.SUBJECT; "WORDS" -> Tab.WORDS; else -> Tab.PAST }

internal fun modeName(t: Tab, side: String) = if (t == Tab.PAST) (if (side == "prac") "Past paper practice" else "Real past paper test") else tabName(t)

internal fun optName(o: String) = when (o) { "REAL" -> "Real past paper test"; "PRAC" -> "Past paper practice"; "RANGE" -> "Subject, class to class"; else -> tabName(optTab(o)) }

internal fun tabName(t: Tab) = when (t) { Tab.PAST -> "Past Paper test"; Tab.CLASS -> "Class Wise test"; Tab.SUBJECT -> "Subject Wise test"; Tab.WORDS -> "Word Bank" }

internal fun optIcon(o: String) = when (o) { "REAL" -> "📄"; "PRAC" -> "🧠"; "RANGE" -> "🧩"; else -> tabIcon(optTab(o)) }

internal fun tabIcon(t: Tab) = when (t) { Tab.PAST -> "📄"; Tab.CLASS -> "🎓"; Tab.SUBJECT -> "📚"; Tab.WORDS -> "🔤" }

internal fun defMin(o: String) = when (o) { "REAL" -> 90; "PRAC" -> 30; "CLASS" -> 30; "SUBJECT" -> 30; "RANGE" -> 30; else -> 0 }
