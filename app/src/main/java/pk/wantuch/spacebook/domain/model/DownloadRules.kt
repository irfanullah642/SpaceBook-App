package pk.wantuch.spacebook.domain.model

import pk.wantuch.spacebook.domain.repository.PrivateFile
import pk.wantuch.spacebook.domain.repository.PrivateKind

/** The pure rules of the private Downloads (file names, ids, listing, size text), kept apart from Android so they are unit-tested. */
object DownloadRules {
    /** a title for the list: no path or control characters, one space between words, at most 120 characters, never empty */
    fun cleanTitle(raw: String, fallback: String = "SpaceBook paper"): String {
        val t = raw.trim().removeSuffix(".pdf").removeSuffix(".PDF")
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+"), " ").replace(Regex("\\s+"), " ").trim().take(120).trim()
        return t.ifBlank { fallback }
    }

    /** the same title always gives the same id, so saving a paper again replaces it; the id is also the file name, so it holds only a-z, 0-9 and - */
    fun idOf(title: String, kind: PrivateKind): String {
        val slug = cleanTitle(title).lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(60).ifBlank { "file" }
        val h = cleanTitle(title).lowercase().fold(7L) { a, c -> (a * 31 + c.code) and 0xFFFFFFFFL }
        return "${kind.name.lowercase()}-$slug-${h.toString(16)}"
    }

    /** a file name from an id is only taken from this store's own ids: nothing with a dot, slash or space is ever opened */
    fun validId(id: String) = id.isNotEmpty() && id.length <= 100 && id.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }

    /** newest first */
    fun ordered(files: List<PrivateFile>) = files.sortedByDescending { it.savedAt }

    fun papers(files: List<PrivateFile>) = ordered(files).filter { it.kind == PrivateKind.PAPER }
    fun chapters(files: List<PrivateFile>) = ordered(files).filter { it.kind == PrivateKind.CHAPTER }

    fun totalBytes(files: List<PrivateFile>) = files.sumOf { it.bytes }

    /** "850 KB", "1.2 MB", "18 MB" */
    fun sizeText(b: Long): String = when {
        b >= 1_000_000_000 -> "%.1f GB".format(java.util.Locale.US, b / 1e9)
        b >= 10_000_000 -> "%.0f MB".format(java.util.Locale.US, b / 1e6)
        b >= 1_000_000 -> "%.1f MB".format(java.util.Locale.US, b / 1e6)
        b >= 1_000 -> "%.0f KB".format(java.util.Locale.US, b / 1e3)
        else -> "$b B"
    }
}
