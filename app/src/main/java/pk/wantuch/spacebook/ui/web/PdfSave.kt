package pk.wantuch.spacebook.ui.web

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import pk.wantuch.spacebook.domain.model.DownloadRules
import pk.wantuch.spacebook.domain.repository.PrivateDownloads
import pk.wantuch.spacebook.domain.repository.PrivateKind
import java.io.File

/**
 * Every PDF the app makes (a chapter PDF, a past paper, a Paper Studio / model paper, a class or subject test paper) is saved here and
 * ONLY here: into the app's private, encrypted store (domain PrivateFileStore, data/downloads). Nothing is written to the phone's Downloads,
 * Files or Gallery, no notification can open the file in another app, and nothing is shared. The learner finds the files again under
 * Menu > Downloads, where they open in the app's own viewer. (Before 2026-12 these went to Downloads/SpaceBook through MediaStore.)
 */
object PdfSave {
    private const val CHANNEL = "downloads"
    private const val DONE = "Saved inside SpaceBook · Menu > Downloads"

    /** the page view is written into a PDF made in the app's cache (no print dialog), then moved into the private store; [onDone] runs on the main thread */
    fun save(wv: WebView, title: String, kind: PrivateKind = PrivateKind.PAPER, onDone: (Boolean) -> Unit = {}) {
        val ctx = wv.context.applicationContext
        val name = DownloadRules.cleanTitle(title, "SpaceBook paper")
        val id = (System.currentTimeMillis() % 100000).toInt() + 7000
        notify(ctx, id, name, "Saving the PDF…", ongoing = true)
        Toast.makeText(ctx, "Saving $name", Toast.LENGTH_SHORT).show()
        val tmp = File(File(ctx.cacheDir, "private-make").apply { mkdirs() }, "make-${id}.pdf")
        val fd = runCatching { ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE) }.getOrNull()
        if (fd == null) { failed(ctx, id, name); onDone(false); return }
        val attrs = android.print.PrintAttributes.Builder()
            .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
            .setResolution(android.print.PrintAttributes.Resolution("pdf", "pdf", 300, 300))
            .setMinMargins(android.print.PrintAttributes.Margins.NO_MARGINS)
            .build()
        val adapter = wv.createPrintDocumentAdapter(name)
        runCatching {
            android.print.SbPdfWriter.write(adapter, attrs, fd) { ok ->
                runCatching { fd.close() }
                if (!ok || tmp.length() == 0L) { tmp.delete(); Handler(Looper.getMainLooper()).post { failed(ctx, id, name); onDone(false) }; return@write }
                Thread {
                    val saved = runCatching { PrivateDownloads.store?.save(name, kind, tmp) != null }.getOrDefault(false)
                    tmp.delete()
                    Handler(Looper.getMainLooper()).post { if (saved) done(ctx, id, name, onDone) else { failed(ctx, id, name); onDone(false) } }
                }.start()
            }
        }.onFailure { runCatching { fd.close() }; tmp.delete(); failed(ctx, id, name); onDone(false) }
    }

    /** a PDF the page already has (a model paper from the library): straight into the private store */
    fun saveBytes(ctx0: Context, title: String, bytes: ByteArray, kind: PrivateKind = PrivateKind.PAPER) {
        val ctx = ctx0.applicationContext
        val name = DownloadRules.cleanTitle(title, "SpaceBook model paper")
        val id = (System.currentTimeMillis() % 100000).toInt() + 7000
        notify(ctx, id, name, "Saving the PDF…", ongoing = true)
        Thread {
            val saved = runCatching { PrivateDownloads.store?.save(name, kind, bytes) != null }.getOrDefault(false)
            Handler(Looper.getMainLooper()).post { if (saved) done(ctx, id, name) {} else failed(ctx, id, name) }
        }.start()
    }

    private fun done(ctx: Context, id: Int, name: String, onDone: (Boolean) -> Unit) {
        notify(ctx, id, name, DONE, ongoing = false)
        Toast.makeText(ctx, "Saved: $name. Find it in Menu > Downloads.", Toast.LENGTH_LONG).show()
        onDone(true)
    }

    private fun failed(ctx: Context, id: Int, name: String) {
        notify(ctx, id, name, "The PDF could not be saved. Please try again.", ongoing = false)
        Toast.makeText(ctx, "The PDF could not be saved. Please try again.", Toast.LENGTH_LONG).show()
    }

    /** the notification only opens SpaceBook itself (never the file in another app) */
    private fun notify(ctx: Context, id: Int, title: String, text: String, ongoing: Boolean) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Papers and chapter PDFs saved inside SpaceBook" })
        }
        val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
        val tap = open?.let { PendingIntent.getActivity(ctx, id, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(if (ongoing) android.R.drawable.stat_sys_download else android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setOnlyAlertOnce(true)
            .apply { if (ongoing) setProgress(0, 0, true); if (tap != null) setContentIntent(tap) }
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(id, n) }      // no notification permission: the toast still says it
    }
}
