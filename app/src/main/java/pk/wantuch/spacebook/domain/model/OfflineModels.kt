package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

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
