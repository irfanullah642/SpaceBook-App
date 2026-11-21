package pk.wantuch.spacebook.ui.report

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import pk.wantuch.spacebook.data.remote.Endpoint
import pk.wantuch.spacebook.expiry.ExpiryGate
import pk.wantuch.spacebook.expiry.LockState
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** What happened to a report the student sent. */
enum class ReportOutcome { SENT, QUEUED, RATE_LIMITED, REJECTED }

/**
 * The Report button's upload (server: api/v2/reports.php, stored with the feedback reports, shown in manage.php).
 * A report is two files in filesDir/reports (the flattened JPEG and a small JSON); it is deleted once the server has answered ok.
 * Offline, it stays there and [ReportWorker] sends it when the phone is online. At most [MAX_PER_HOUR] reports an hour.
 */
@Singleton
class ReportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {
    private val dir: File get() = File(context.filesDir, "reports").also { it.mkdirs() }
    private val limits = context.getSharedPreferences("report_limits", Context.MODE_PRIVATE)

    private enum class Post { DELIVERED, RETRY, REJECTED }

    /** true when the student may send one more now (5 an hour on this phone) */
    @Synchronized
    fun allowed(now: Long = System.currentTimeMillis()): Boolean = recent(now).size < MAX_PER_HOUR

    private fun recent(now: Long): List<Long> =
        (limits.getString("sent", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.filter { now - it < HOUR_MS && it <= now }

    suspend fun submit(jpeg: ByteArray, category: String, message: String, context: Map<String, String>): ReportOutcome = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        synchronized(this@ReportRepository) {
            val r = recent(now)
            if (r.size >= MAX_PER_HOUR) return@withContext ReportOutcome.RATE_LIMITED
            limits.edit().putString("sent", (r + now).joinToString(",")).apply()
        }
        val id = UUID.randomUUID().toString()
        val meta = JSONObject().put("category", category).put("message", message.take(2000)).put("context", JSONObject(context as Map<*, *>))
        File(dir, "$id.jpg").writeBytes(jpeg)
        File(dir, "$id.json").writeText(meta.toString())
        when (post(id)) {
            Post.DELIVERED -> ReportOutcome.SENT
            Post.REJECTED -> ReportOutcome.REJECTED
            Post.RETRY -> { schedule(); ReportOutcome.QUEUED }
        }
    }

    /** sends everything waiting; false when something must be tried again later */
    suspend fun flush(): Boolean = withContext(Dispatchers.IO) {
        var allDone = true
        dir.listFiles { f -> f.extension == "json" }?.forEach { f ->
            if (post(f.nameWithoutExtension) == Post.RETRY) allDone = false
        }
        allDone
    }

    private fun post(id: String): Post {
        val json = File(dir, "$id.json"); val jpg = File(dir, "$id.jpg")
        if (!json.exists()) { jpg.delete(); return Post.REJECTED }
        val meta = runCatching { JSONObject(json.readText()) }.getOrNull() ?: run { json.delete(); jpg.delete(); return Post.REJECTED }
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("client_id", id)
            .addFormDataPart("category", meta.optString("category", "problem"))
            .addFormDataPart("message", meta.optString("message", ""))
            .addFormDataPart("context", meta.optJSONObject("context")?.toString() ?: "{}")
            .addFormDataPart("platform", "app")
        if (jpg.exists()) body.addFormDataPart("image", "screen.jpg", jpg.asRequestBody("image/jpeg".toMediaType()))
        val url = Endpoint.DEFAULT.resolve("api/v2/reports.php") ?: return Post.REJECTED
        return try {
            client.newCall(Request.Builder().url(url).post(body.build()).build()).execute().use { r ->
                when {
                    r.isSuccessful -> Post.DELIVERED
                    r.code == 429 || r.code >= 500 -> Post.RETRY
                    else -> Post.REJECTED
                }
            }.also { if (it != Post.RETRY) { json.delete(); jpg.delete() } }
        } catch (e: IOException) {
            Post.RETRY
        }
    }

    fun schedule() {
        val req = OneTimeWorkRequestBuilder<ReportWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("report-send", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }

    companion object {
        const val MAX_PER_HOUR = 5
        private const val HOUR_MS = 3_600_000L
    }
}

/** Sends reports that were saved while the phone was offline. */
@HiltWorker
class ReportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repo: ReportRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (ExpiryGate.forApp(applicationContext).check() is LockState.Locked) Result.success()
        else if (repo.flush()) Result.success() else if (runAttemptCount < 8) Result.retry() else Result.failure()
}
