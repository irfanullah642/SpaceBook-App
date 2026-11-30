package pk.wantuch.spacebook.data.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.work.DownloadWorker
import javax.inject.Inject
import javax.inject.Singleton

/** content/offline_map.json (built by tools/build/make_offline.js): every file a book needs, with its hash and size. */
@Serializable
data class OfflineMap(
    val schema: String = "",
    val files: Map<String, OffFile> = emptyMap(),
    val assets: Map<String, OffAsset> = emptyMap(),
    val subjects: Map<String, OffSubject> = emptyMap(),
)

@Serializable
data class OffFile(val v: String = "", val bytes: Long = 0, val sha256: String = "")

@Serializable
data class OffAsset(val bytes: Long = 0)

@Serializable
data class OffSubject(
    val classId: String = "",
    val name: String = "",
    val files: List<String> = emptyList(),
    val assets: List<String> = emptyList(),
    val bytes: Long = 0,
    /** the chapter files of the book (tools/build/split_chapters.cjs): chapters[i] = what chapter i needs on top of [files]; empty = not split */
    val chapters: List<List<String>> = emptyList(),
)

/** One file to have on the phone. */
data class DownloadItem(val path: String, val v: String?, val sha256: String?, val bytes: Long)

/** What a class or a book needs, and how much of it is already here. */
data class OfflineStat(val totalBytes: Long, val doneBytes: Long, val files: Int, val missingFiles: Int) {
    val complete get() = files > 0 && missingFiles == 0
    val fraction get() = if (totalBytes <= 0) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}

data class DownloadProgress(
    val label: String,
    val doneBytes: Long,
    val totalBytes: Long,
    val failed: Int = 0,
    val finished: Boolean = false,
    /** the books this download is for (comma separated ids), so a book card can tell its own progress from another's */
    val subjects: String = "",
)

@Singleton
class OfflineRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: SiteStore,
    private val json: Json,
) {
    @Volatile private var cached: OfflineMap? = null

    private val _progress = MutableStateFlow<DownloadProgress?>(null)
    /** the running (or just finished) download; null when none has run since the app started */
    val progress: StateFlow<DownloadProgress?> = _progress.asStateFlow()
    fun report(p: DownloadProgress?) { _progress.value = p }

    private val _revision = MutableStateFlow(0)
    /** bumps whenever files were added or removed, so screens re-count what is on the phone */
    val revision: StateFlow<Int> = _revision.asStateFlow()
    fun touch() { _revision.value += 1 }

    /** The map of books: the site's current one when it can be reached, else the copy on the phone (shipped in the app at first). */
    suspend fun map(refresh: Boolean = false): OfflineMap = withContext(Dispatchers.IO) {
        if (refresh) store.download("content/offline_map.json", null, quickTimeout = true, force = true)
        cached?.takeIf { !refresh } ?: run {
            // the list that matches the page the reader shows (SiteStore.entryIsBundled)
            val read = { s: java.io.InputStream? -> s?.use { runCatching { json.decodeFromString<OfflineMap>(it.bufferedReader().readText()) }.getOrNull() } }
            val parsed = (if (store.entryIsBundled()) read(store.openBundled("content/offline_map.json")) else null)
                ?: read(store.open("content/offline_map.json", null))
            (parsed ?: OfflineMap()).also { cached = it }
        }
    }

    /** Everything the given books need (their files and pictures), once each, in a stable order. */
    fun items(map: OfflineMap, subjectIds: Collection<String>): List<DownloadItem> {
        val out = LinkedHashMap<String, DownloadItem>()
        for (id in subjectIds) {
            val s = map.subjects[id] ?: continue
            for (src in s.files + s.chapters.flatten()) add(map, out, src)
            for (a in s.assets) out.putIfAbsent(a, DownloadItem(a, null, null, map.assets[a]?.bytes ?: 0))
            addShared(s, out)
        }
        return out.values.toList()
    }

    /**
     * Files every chapter of a book loads that the book list does not name: the BISE board data (js/sb_bise.js and js/sb_page_tabs.js load
     * js/bise_swat_data.js, about 600 KB, over every Class 9-12 chapter). It was never downloaded with the book, the page's short try for it
     * failed on a slow line, and the reader asked to download the book again on every open (2026-11-24). Kept with no version: the page asks
     * for it by its own ?v=, and SiteStore serves the copy on the phone when that exact version is not there.
     */
    private fun addShared(s: OffSubject, out: LinkedHashMap<String, DownloadItem>) {
        if (s.classId in BISE_CLASSES) out.putIfAbsent(BISE_DATA, DownloadItem(BISE_DATA, null, null, BISE_BYTES))
    }

    /**
     * What one chapter needs: the book's own files (the light book files, its chapter list and code) and that chapter's files only.
     * A book that is not split into chapters gives the whole book.
     */
    fun chapterItems(map: OfflineMap, subjectId: String, chapter: Int): List<DownloadItem> {
        val s = map.subjects[subjectId] ?: return emptyList()
        if (s.chapters.isEmpty()) return items(map, listOf(subjectId))
        val out = LinkedHashMap<String, DownloadItem>()
        for (src in s.files + s.chapters.getOrElse(chapter) { emptyList() }) add(map, out, src)
        for (a in s.assets) out.putIfAbsent(a, DownloadItem(a, null, null, map.assets[a]?.bytes ?: 0))
        addShared(s, out)
        return out.values.toList()
    }

    private fun add(map: OfflineMap, out: LinkedHashMap<String, DownloadItem>, src: String) {
        val f = map.files[src] ?: return
        out.putIfAbsent(src, DownloadItem(src, f.v.ifEmpty { null }, f.sha256.ifEmpty { null }, f.bytes))
    }

    /** bytes still to download for one chapter (0 = it can be read now) */
    fun chapterMissingBytes(map: OfflineMap, subjectId: String, chapter: Int): Long =
        chapterItems(map, subjectId, chapter).filter { !store.has(it.path, it.v) }.sumOf { it.bytes }

    fun subjectIdsOfClass(map: OfflineMap, classId: String): List<String> =
        map.subjects.filter { it.value.classId == classId && (it.value.files.isNotEmpty()) }.keys.toList()

    fun allSubjectIds(map: OfflineMap): List<String> = map.subjects.filter { it.value.files.isNotEmpty() }.keys.toList()

    /** [known]: files already checked in this count (path@v -> on the phone), so a file shared by many books is checked once */
    fun stat(map: OfflineMap, subjectIds: Collection<String>, known: MutableMap<String, Boolean>? = null): OfflineStat {
        val items = items(map, subjectIds)
        var total = 0L; var done = 0L; var missing = 0
        for (i in items) {
            total += i.bytes
            val on = if (known == null) store.has(i.path, i.v) else known.getOrPut(i.path + "@" + (i.v ?: "")) { store.has(i.path, i.v) }
            if (on) done += i.bytes else missing++
        }
        return OfflineStat(total, done, items.size, missing)
    }

    /** Removes the books of [subjectIds] from the phone (not the shell, and not files another book still needs). */
    suspend fun remove(map: OfflineMap, subjectIds: Collection<String>) = withContext(Dispatchers.IO) {
        val keep = map.subjects.filterKeys { it !in subjectIds }.keys
        val stillNeeded = items(map, keep).map { it.path }.toHashSet()
        items(map, subjectIds).filter { it.path !in stillNeeded }.forEach { store.delete(it.path, it.v) }
        touch()
    }

    /** Starts (or joins) the background download of [subjectIds]; progress shows in [progress] (inside the app, no notification). */
    fun start(subjectIds: Collection<String>, label: String, chapter: Int = -1) {
        val data = Data.Builder()
            .putString(DownloadWorker.KEY_SUBJECTS, subjectIds.joinToString(","))
            .putString(DownloadWorker.KEY_LABEL, label)
            .putInt(DownloadWorker.KEY_CHAPTER, chapter)
            .build()
        val req = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(data)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        _progress.value = DownloadProgress(label, 0, 0, subjects = subjectIds.joinToString(","))
        WorkManager.getInstance(context).enqueueUniqueWork("offline-download", ExistingWorkPolicy.KEEP, req)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork("offline-download")
        _progress.value = null
    }

    fun usedBytes(): Long = store.usedBytes()

    private companion object {
        const val BISE_DATA = "js/bise_swat_data.js"
        const val BISE_BYTES = 626_796L
        val BISE_CLASSES = setOf("cls9", "cls10", "cls11", "cls12")
    }
}
