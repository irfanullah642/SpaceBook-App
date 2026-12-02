package pk.wantuch.spacebook.ui.library

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.ui.web.WebController
import pk.wantuch.spacebook.ui.web.WebPool
import javax.inject.Inject
import javax.inject.Singleton

/** js/sb_access.js canRead and the plans window answer "allowed" while __sbPdfOpen is on (only on the unseen PDF page) */
private const val OPEN_FOR_PDF = "(function(){window.__sbPdfOpen=true;var A=window.SBAccess;if(A&&!A.__sbPdfWrap){A.__sbPdfWrap=1;var r=A.canRead;" +
    "A.canRead=function(){return window.__sbPdfOpen?true:r.apply(this,arguments)};if(typeof A.paywall==='function'){var p=A.paywall;" +
    "A.paywall=function(){if(window.__sbPdfOpen)return;return p.apply(this,arguments)}}}})()"

/** what the page says while it makes a PDF (status() in js/sb_chapter_tools.js) */
@Serializable
private data class PdfStatusDto(val text: String = "", val err: Boolean = false, val ok: Boolean = false)

/**
 * Chapter PDFs made in the background (Irfan, 2026-11-29): the book page's "Download PDF" only puts a job here and the window can be closed
 * at once; the student can go on to any screen. Jobs run one after another on a page of their own (the website's own code,
 * js/sb_chapter_tools.js, makes the pages; ui/web/PdfSave.kt writes the file to Downloads/SpaceBook). The page works behind the app's
 * screen (in the window, never seen, it takes no touch), and each job shows its progress in the notifications and in the PDF window.
 */
@Singleton
class PdfJobs @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val pool: WebPool,
    private val prefs: PreferencesRepository,
    private val json: Json,
) {
    data class Job(val id: Int, val key: String, val mode: String, val label: String, val text: String, val busy: Boolean, val ok: Boolean = false, val err: Boolean = false)

    private class Req(val id: Int, val classId: String, val subjectId: String, val call: String, val mode: String, val label: String)

    private val _jobs = MutableStateFlow<List<Job>>(emptyList())
    val jobs: StateFlow<List<Job>> = _jobs
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = Channel<Req>(Channel.UNLIMITED)
    private var seq = 0

    init {
        scope.launch { for (r in queue) runCatching { run(r) }.onFailure { update(r.id, "The PDF could not be made. Please try again.", err = true) } }
    }

    fun key(classId: String, subjectId: String, call: String) = "$classId|$subjectId|$call"

    /** a new job (false when the same PDF is already being made) */
    fun start(classId: String, subjectId: String, call: String, mode: String, label: String): Boolean {
        val k = key(classId, subjectId, call)
        if (_jobs.value.any { it.key == k && it.mode == mode && it.busy }) return false
        val id = ++seq
        _jobs.value = (listOf(Job(id, k, mode, label, "Waiting for the PDF before it…", busy = true)) + _jobs.value).take(12)
        notifyProgress(id, label, "Waiting…")
        queue.trySend(Req(id, classId, subjectId, call, mode, label))
        return true
    }

    private fun update(id: Int, text: String, busy: Boolean = false, ok: Boolean = false, err: Boolean = false) {
        _jobs.value = _jobs.value.map { if (it.id == id) it.copy(text = text, busy = busy, ok = ok, err = err) else it }
        val j = _jobs.value.firstOrNull { it.id == id } ?: return
        if (busy) notifyProgress(id, j.label, text)
        else {
            cancelProgress(id)
            // a saved file has its own notification (PdfSave: tap to open); a failure is said here
            if (err) notifyDone(id, j.label, text)
        }
    }

    private suspend fun run(r: Req) {
        update(r.id, "Opening the chapter…", busy = true)
        val c = pool.take()
        var wv: android.webkit.WebView? = null
        try {
            val a = pool.hostActivity()
            if (a == null) { update(r.id, "Open the app and try again.", err = true); return }
            wv = c.attach(a, 100)
            park(a, wv)
            val done = CompletableDeferred<Unit>()
            c.onAction = { name, detail ->
                if (name == "pdfStatus") {
                    val s = runCatching { json.decodeFromString<PdfStatusDto>(detail) }.getOrNull()
                    if (s != null && s.text.isNotBlank()) {
                        update(r.id, s.text, busy = !s.ok && !s.err, ok = s.ok, err = s.err)
                        if (s.ok || s.err) done.complete(Unit)
                    }
                }
            }
            if (withTimeoutOrNull(30_000) { androidx.compose.runtime.snapshotFlow { c.ready }.first { it } } == null) {
                update(r.id, "The page did not open. Check your internet and try again.", err = true); return
            }
            prefs.state.first().let { s -> if (s.user != null && s.device != null) c.signIn(s.user, s.device, s.syncOn) }
            // the book page already allowed this chapter; the unseen page may not have its sign-in and plans yet
            c.run(OPEN_FOR_PDF)
            c.openChapter(r.classId, r.subjectId, r.call, 0, if (r.mode == "with_slos") "#2" else "#0")
            delay(400)
            if (withTimeoutOrNull(60_000) { androidx.compose.runtime.snapshotFlow { !c.loading }.first { it } } == null || c.error != null) {
                update(r.id, "The chapter did not open. Check your internet and try again.", err = true); return
            }
            delay(1500)
            update(r.id, when (r.mode) { "with_slos" -> "Preparing the Board SLO questions…"; "ex_answers" -> "Preparing the exercise…"; else -> "Preparing the lesson pages…" }, busy = true)
            c.run("window.SBHandleChapterPdf&&SBHandleChapterPdf('${r.mode}',true)")
            if (withTimeoutOrNull(300_000) { done.await() } == null) update(r.id, "The PDF could not be made. Please try again.", err = true)
        } finally {
            c.onAction = { _, _ -> }
            runCatching { c.run("window.__sbPdfOpen=false") }
            wv?.let { unpark(it) }
            pool.recycle(c)
            if (_jobs.value.firstOrNull { it.id == r.id }?.busy == true) update(r.id, "The PDF could not be made. Please try again.", err = true)
        }
    }

    // ---- the page behind the app's screen (as WebPool does for its warm page): Chromium runs it as a page on screen
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun park(a: android.app.Activity, wv: android.webkit.WebView) {
        val host = a.findViewById<android.view.ViewGroup>(android.R.id.content) ?: return
        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        val dm = ctx.resources.displayMetrics
        wv.isFocusable = false; wv.isFocusableInTouchMode = false
        wv.descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
        wv.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        wv.setOnTouchListener { _, _ -> true }
        runCatching { host.addView(wv, 0, android.widget.FrameLayout.LayoutParams(dm.widthPixels, (dm.heightPixels * 0.8).toInt())) }
        wv.onResume(); wv.resumeTimers()
    }

    private fun unpark(wv: android.webkit.WebView) {
        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        wv.setOnTouchListener(null)
        wv.isFocusable = true; wv.isFocusableInTouchMode = true
        wv.descendantFocusability = android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS
        wv.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    // ---- notifications (the "downloads" channel of PdfSave)
    private fun channel() {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("downloads") == null)
            nm.createNotificationChannel(NotificationChannel("downloads", "Downloads", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Chapter PDFs saved to Downloads" })
    }

    private fun notifyProgress(id: Int, label: String, text: String) {
        channel()
        val n = NotificationCompat.Builder(ctx, "downloads")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Making the PDF · $label")
            .setContentText(text)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setProgress(0, 0, true)
            .setContentIntent(launch())
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(9100 + id, n) }
    }

    private fun notifyDone(id: Int, label: String, text: String) {
        channel()
        val n = NotificationCompat.Builder(ctx, "downloads")
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("PDF not made · $label")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(launch())
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(9100 + id, n) }
    }

    private fun cancelProgress(id: Int) { runCatching { NotificationManagerCompat.from(ctx).cancel(9100 + id) } }

    private fun launch(): android.app.PendingIntent? = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
        android.app.PendingIntent.getActivity(ctx, 9099, it.addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
