package pk.wantuch.spacebook.ui.web

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.webkit.WebView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File

/**
 * A chapter PDF of the book page (the website's Only Book / Book with Answers / Board SLO based, js/sb_chapter_tools.js): the page view is
 * written straight into a PDF in the phone's Downloads folder (no print dialog), and the download shows in the notifications: "Saving…"
 * while it is made, then the file's name; a tap opens it.
 */
object PdfSave {
    private const val CHANNEL = "downloads"

    /** [onDone] runs on the main thread once the file is saved (true) or could not be (false) */
    fun save(wv: WebView, title: String, onDone: (Boolean) -> Unit = {}) {
        val ctx = wv.context.applicationContext
        val name = title.replace(Regex("[\\\\/:*?\"<>|]+"), " ").replace(Regex("\\s+"), " ").trim().take(120).ifBlank { "SpaceBook chapter" } + ".pdf"
        val id = (System.currentTimeMillis() % 100000).toInt() + 7000
        notify(ctx, id, name, "Saving the PDF…", null, ongoing = true)
        Toast.makeText(ctx, "Downloading $name", Toast.LENGTH_SHORT).show()
        val tmp = File(File(ctx.cacheDir, "exports").apply { mkdirs() }, "chapter-${id}.pdf")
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
                if (!ok || tmp.length() == 0L) { Handler(Looper.getMainLooper()).post { failed(ctx, id, name); onDone(false) }; return@write }
                Thread {
                    val uri = runCatching { publish(ctx, tmp, name) }.getOrNull()
                    Handler(Looper.getMainLooper()).post {
                        if (uri == null) { failed(ctx, id, name); onDone(false) }
                        else {
                            val open = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                            notify(ctx, id, name, "Download complete · tap to open", pi, ongoing = false)
                            Toast.makeText(ctx, "Saved in Downloads: $name", Toast.LENGTH_LONG).show()
                            onDone(true)
                        }
                    }
                }.start()
            }
        }.onFailure { runCatching { fd.close() }; failed(ctx, id, name); onDone(false) }
    }

    /** a PDF the page already has (a model paper from the library): straight into Downloads/SpaceBook, with the same notification */
    fun saveBytes(ctx0: Context, title: String, bytes: ByteArray) {
        val ctx = ctx0.applicationContext
        val name = title.removeSuffix(".pdf").replace(Regex("[\\/:*?\"<>|]+"), " ").replace(Regex("\\s+"), " ").trim().take(120).ifBlank { "SpaceBook model paper" } + ".pdf"
        val id = (System.currentTimeMillis() % 100000).toInt() + 7000
        notify(ctx, id, name, "Saving the PDF…", null, ongoing = true)
        Thread {
            val uri = runCatching {
                val tmp = File(File(ctx.cacheDir, "exports").apply { mkdirs() }, "model-$id.pdf")
                tmp.writeBytes(bytes)
                publish(ctx, tmp, name)
            }.getOrNull()
            Handler(Looper.getMainLooper()).post {
                if (uri == null) failed(ctx, id, name)
                else {
                    val open = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    notify(ctx, id, name, "Download complete · tap to open", pi, ongoing = false)
                    Toast.makeText(ctx, "Saved in Downloads: $name", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    /** copies the made file into the phone's Downloads (Android 10+: MediaStore; older: the app's own files, opened through FileProvider) */
    private fun publish(ctx: Context, tmp: File, name: String): Uri {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val cr = ctx.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SpaceBook")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("no Downloads")
                cr.openOutputStream(uri)!!.use { out -> tmp.inputStream().use { it.copyTo(out) } }
                cr.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                return uri
            }
            val keep = File(File(ctx.cacheDir, "exports"), name)
            tmp.copyTo(keep, overwrite = true)
            return androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", keep)
        } finally {
            tmp.delete()
        }
    }

    private fun failed(ctx: Context, id: Int, name: String) {
        notify(ctx, id, name, "The PDF could not be saved. Please try again.", null, ongoing = false)
        Toast.makeText(ctx, "The PDF could not be saved. Please try again.", Toast.LENGTH_LONG).show()
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String, tap: PendingIntent?, ongoing: Boolean) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Chapter PDFs saved to Downloads" })
        }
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
