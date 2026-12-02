package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.Flow
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.ReadingPosition

/**
 * What the app needs from the student's library: bookmarks, notes and highlights, where they stopped reading, and "my class".
 * The screens and use-cases depend only on this interface; how it is stored (Room), sent (the sync outbox) and merged with the server is
 * the data layer's business (data/repo/LibraryRepositoryImpl).
 */
interface LibraryRepository {
    // ---- bookmarks
    fun bookmarks(): Flow<List<Bookmark>>
    fun isBookmarked(subject: String, chapter: Int, tab: String, page: Int): Flow<Boolean>
    suspend fun setBookmark(on: Boolean, b: Bookmark)

    // ---- notes and highlights
    fun notes(): Flow<List<Note>>
    fun notesFor(subject: String, chapter: Int, tab: String, page: Int): Flow<List<Note>>

    /** @return the id of the saved note */
    suspend fun saveNote(n: Note): String
    suspend fun deleteNote(id: String)

    // ---- where the student stopped
    suspend fun position(subjectId: String): ReadingPosition?
    fun recentPositions(limit: Int): Flow<List<ReadingPosition>>
    suspend fun savePosition(p: ReadingPosition)

    // ---- "my class"
    suspend fun setClass(id: String)

    // ---- what was saved while nobody was signed in
    suspend fun guestCount(): Int

    /** The student said yes: what was saved while signed out becomes the account's. */
    suspend fun adoptGuest(userId: Int)
}
