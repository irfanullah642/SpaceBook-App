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
        val ids = inputData.getString(KEY_SUBJECTS).orEmpty().split(',').filter { it.isNotEmpty() }

        // one chapter of one book ("Download this chapter"), or whole books
        val chapter = inputData.getInt(KEY_CHAPTER, -1)

        val map = offline.map(refresh = true)
        val wanted = if (chapter >= 0 && ids.size == 1) offline.chapterItems(map, ids[0], chapter) else offline.items(map, ids)
        val todo = wanted.filter { !store.has(it.path, it.v) }
        val total = todo.sumOf { it.bytes }
        if (todo.isEmpty()) {
            offline.report(DownloadProgress(label, total, total, finished = true, subjects = ids.joinToString(",")))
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
            offline.report(DownloadProgress(label, done.get(), total, failed.get(), subjects = ids.joinToString(",")))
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
        offline.report(DownloadProgress(label, done.get().coerceAtMost(total), total, failed.get(), finished = true, subjects = ids.joinToString(",")))
        offline.touch()
        return if (failed.get() == 0) Result.success() else Result.failure()
    }

    companion object {
        const val KEY_SUBJECTS = "subjects"
        const val KEY_LABEL = "label"
        const val KEY_CHAPTER = "chapter"
    }
}
