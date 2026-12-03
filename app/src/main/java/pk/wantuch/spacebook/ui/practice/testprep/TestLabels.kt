package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/**
 * A class / subject test paper's "Download": the HTML is made into a PDF on an unseen WebView and kept in the app's private store (PaperDownload.save
 * -> ui/web/PdfSave.kt). There is no print dialog any more: Android's has a "Save as PDF" that writes into the phone's public Downloads.
 */
internal fun saveHtmlPaper(context: android.content.Context, fileName: String, html: String) {
    PaperDownload.save(context, fileName, html) { }
}

internal fun hms(s: Int) = "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)

internal fun optTab(o: String) = when (o) { "CLASS" -> Tab.CLASS; "SUBJECT", "RANGE" -> Tab.SUBJECT; "WORDS" -> Tab.WORDS; else -> Tab.PAST }

internal fun modeName(t: Tab, side: String) = if (t == Tab.PAST) (if (side == "prac") "Past paper practice" else "Real past paper test") else tabName(t)

internal fun optName(o: String) = when (o) { "REAL" -> "Real past paper test"; "PRAC" -> "Past paper practice"; "RANGE" -> "Subject, class to class"; else -> tabName(optTab(o)) }

internal fun tabName(t: Tab) = when (t) { Tab.PAST -> "Past Paper test"; Tab.CLASS -> "Class Wise test"; Tab.SUBJECT -> "Subject Wise test"; Tab.WORDS -> "Word Bank" }

internal fun optIcon(o: String) = when (o) { "REAL" -> "📄"; "PRAC" -> "🧠"; "RANGE" -> "🧩"; else -> tabIcon(optTab(o)) }

internal fun tabIcon(t: Tab) = when (t) { Tab.PAST -> "📄"; Tab.CLASS -> "🎓"; Tab.SUBJECT -> "📚"; Tab.WORDS -> "🔤" }

internal fun defMin(o: String) = when (o) { "REAL" -> 90; "PRAC" -> 30; "CLASS" -> 30; "SUBJECT" -> 30; "RANGE" -> 30; else -> 0 }
