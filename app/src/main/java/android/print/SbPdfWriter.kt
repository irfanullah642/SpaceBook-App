package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor

/**
 * Writes a WebView's print document (its print layout) straight into a PDF file, with no print dialog: the chapter PDF downloads of the
 * book page (ui/web/PdfSave.kt). It sits in android.print because the two result callbacks can only be made from this package.
 */
object SbPdfWriter {
    fun write(adapter: PrintDocumentAdapter, attrs: PrintAttributes, out: ParcelFileDescriptor, done: (Boolean) -> Unit) {
        adapter.onStart()
        val finish = { ok: Boolean -> runCatching { adapter.onFinish() }; done(ok) }
        adapter.onLayout(null, attrs, CancellationSignal(), object : PrintDocumentAdapter.LayoutResultCallback() {
            override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                adapter.onWrite(arrayOf(PageRange.ALL_PAGES), out, CancellationSignal(), object : PrintDocumentAdapter.WriteResultCallback() {
                    override fun onWriteFinished(pages: Array<out PageRange>?) = finish(true)
                    override fun onWriteFailed(error: CharSequence?) = finish(false)
                    override fun onWriteCancelled() = finish(false)
                })
            }
            override fun onLayoutFailed(error: CharSequence?) = finish(false)
            override fun onLayoutCancelled() = finish(false)
        }, null)
    }
}
