package pk.wantuch.spacebook.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import pk.wantuch.spacebook.domain.model.DownloadProgress
import pk.wantuch.spacebook.data.offline.OfflineRepositoryImpl
import pk.wantuch.spacebook.data.offline.SiteStore
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Downloads books onto the phone (the files listed in offline_map.json for the chosen books), three at a time, each checked against
 * its hash. A plain background job (no foreground service, no notification): the progress shows inside the app. If Android stops
 * it, WorkManager runs it again and the files already on the phone are skipped.
 */
@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val offline: OfflineRepositoryImpl,
    private val store: SiteStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (pk.wantuch.spacebook.expiry.ExpiryGate.forApp(applicationContext).check() is pk.wantuch.spacebook.expiry.LockState.Locked) return Result.success()
        val label = inputData.getString(KEY_LABEL) ?: "books"
        val quiet = inputData.getBoolean(KEY_QUIET, false)
        val classId = inputData.getString(KEY_CLASS).orEmpty()
        val map = offline.map(refresh = true)
        // a class prepared in the background: all its books (the list is fresh, so a changed book is fetched again = kept up to date)
        val ids = if (classId.isNotEmpty()) offline.subjectIdsOfClass(map, classId)
                  else inputData.getString(KEY_SUBJECTS).orEmpty().split(',').filter { it.isNotEmpty() }
        // nobody is watching a quiet download: no progress is reported (the reader's bar belongs to the chapter the learner asked for)
        fun report(p: DownloadProgress) { if (!quiet) offline.report(p) }

        // one chapter of one book ("Download this chapter"), or whole books
        val chapter = inputData.getInt(KEY_CHAPTER, -1)

        val wanted = if (chapter >= 0 && ids.size == 1) offline.chapterItems(map, ids[0], chapter) else offline.items(map, ids)
        val todo = wanted.filter { !store.has(it.path, it.v) }
        val total = todo.sumOf { it.bytes }
        // a whole class only when free space stays to spare (the learner's phone is not filled by a background job)
        if (classId.isNotEmpty() && todo.isNotEmpty() && !pk.wantuch.spacebook.domain.model.ChapterFetch.classPrefetchFits(true, classId, total, applicationContext.filesDir.usableSpace)) return Result.success()
        if (todo.isEmpty()) {
            report(DownloadProgress(label, total, total, finished = true, subjects = ids.joinToString(",")))
            offline.touch()
            return Result.success()
        }

        val done = AtomicLong(0)
        val failed = AtomicInteger(0)
        var lastShown = 0L
        fun publish(force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!force && now - lastShown < 700) return
            lastShown = now
            report(DownloadProgress(label, done.get(), total, failed.get(), subjects = ids.joinToString(",")))
        }
        publish(true)

        coroutineScope {
            val gate = Semaphore(3)
            todo.map { item ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        ensureActive()
                        var ok = false
                        var added = 0L
                        for (attempt in 1..3) {
                            added = 0
                            ok = store.download(item.path, item.v, item.sha256) { n -> added += n; done.addAndGet(n); publish() }
                            if (ok) break
                            done.addAndGet(-added)
                            kotlinx.coroutines.delay(400L * attempt)
                        }
                        if (!ok) failed.incrementAndGet()
                        // a file's size in the map is its true size; keep the bar honest even if the count of bytes differs
                        if (ok && added == 0L) done.addAndGet(item.bytes)
                        publish()
                    }
                }
            }.awaitAll()
        }
        report(DownloadProgress(label, done.get().coerceAtMost(total), total, failed.get(), finished = true, subjects = ids.joinToString(",")))
        offline.touch()
        // a background preparation that missed a file tries again later (WorkManager back-off); a watched download shows its failure
        return if (failed.get() == 0) Result.success() else if (quiet) Result.retry() else Result.failure()
    }

    companion object {
        const val KEY_SUBJECTS = "subjects"
        const val KEY_LABEL = "label"
        const val KEY_CHAPTER = "chapter"
        const val KEY_QUIET = "quiet"
        const val KEY_CLASS = "class"
    }
}
