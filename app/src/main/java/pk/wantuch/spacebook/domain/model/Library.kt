package pk.wantuch.spacebook.domain.model

/** A bookmarked page. [tab] is the web page's tab ("Lessons", "Exercises" ...) without its emoji, the same text the website stores. */
data class Bookmark(
    val subjectId: String,
    val classId: String,
    val chapterIndex: Int,
    val tab: String,
    val page: Int,
    val title: String,
    val createdAt: Long,
)

/** A note, or (isHighlight) a highlighted sentence with an optional note. [id] is a uuid, the key the server stores it under. */
data class Note(
    val id: String,
    val subjectId: String,
    val classId: String,
    val chapterIndex: Int,
    val tab: String,
    val page: Int,
    val title: String,
    val text: String,
    val quote: String,
    val isHighlight: Boolean,
    val createdAt: Long,
)

/** Where the student stopped in a book: one per subject. */
data class ReadingPosition(
    val subjectId: String,
    val classId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val page: Int,
    val pageCount: Int,
    val updatedAt: Long,
    val tab: String = "",
)

/** Everything a student saved: what the Saved screen lists. */
data class SavedItems(val bookmarks: List<Bookmark>, val notes: List<Note>) {
    val isEmpty: Boolean get() = bookmarks.isEmpty() && notes.isEmpty()
}

/** The text of a tab as the website stores it: letters, digits, space, _ and - only (emojis go), at most 30 characters. */
fun cleanTab(raw: String): String = raw.filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == ' ' || it == '_' || it == '-' }.trim().take(30)
