package pk.wantuch.spacebook.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.SessionRepository
import pk.wantuch.spacebook.domain.usecase.GuestItems
import pk.wantuch.spacebook.domain.usecase.ObserveSavedItems
import pk.wantuch.spacebook.domain.usecase.RemoveBookmark
import pk.wantuch.spacebook.domain.usecase.RemoveNote

/** The Saved use-cases against an in-memory library: no Android, no database, no network. */
class SavedUseCasesTest {

    private class FakeLibrary : LibraryRepository {
        val marks = MutableStateFlow<List<Bookmark>>(emptyList())
        val noteList = MutableStateFlow<List<Note>>(emptyList())
        var guest = 0
        var adoptedBy: Int? = null

        override fun bookmarks(): Flow<List<Bookmark>> = marks
        override fun isBookmarked(subject: String, chapter: Int, tab: String, page: Int): Flow<Boolean> =
            marks.map { l -> l.any { it.subjectId == subject && it.chapterIndex == chapter && it.tab == tab && it.page == page } }
        override suspend fun setBookmark(on: Boolean, b: Bookmark) {
            marks.value = if (on) marks.value + b else marks.value.filterNot { it.subjectId == b.subjectId && it.chapterIndex == b.chapterIndex && it.tab == b.tab && it.page == b.page }
        }
        override fun notes(): Flow<List<Note>> = noteList
        override fun notesFor(subject: String, chapter: Int, tab: String, page: Int): Flow<List<Note>> =
            noteList.map { l -> l.filter { it.subjectId == subject && it.chapterIndex == chapter && it.page == page } }
        override suspend fun saveNote(n: Note): String { noteList.value = noteList.value + n; return n.id }
        override suspend fun deleteNote(id: String) { noteList.value = noteList.value.filterNot { it.id == id } }
        override suspend fun position(subjectId: String): ReadingPosition? = null
        override fun recentPositions(limit: Int): Flow<List<ReadingPosition>> = MutableStateFlow(emptyList())
        override suspend fun savePosition(p: ReadingPosition) {}
        override suspend fun setClass(id: String) {}
        override suspend fun guestCount(): Int = guest
        override suspend fun adoptGuest(userId: Int) { adoptedBy = userId; guest = 0 }
    }

    private class FakeSession(var user: Int?) : SessionRepository {
        override suspend fun currentUserId(): Int? = user
    }

    private fun bookmark(page: Int) = Bookmark("cls9-eng", "cls9", 2, "Lessons", page, "Unit 2", 1L)
    private fun note(id: String) = Note(id, "cls9-eng", "cls9", 2, "Lessons", 3, "Unit 2", "my note", "", false, 1L)

    @Test fun savedItemsAreTheBookmarksAndNotesTogetherAndFollowEveryChange() = runTest {
        val lib = FakeLibrary()
        val observe = ObserveSavedItems(lib)
        assertTrue(observe().first().isEmpty)
        lib.setBookmark(true, bookmark(1))
        lib.saveNote(note("n1"))
        val now = observe().first()
        assertEquals(listOf(bookmark(1)), now.bookmarks)
        assertEquals(listOf(note("n1")), now.notes)
        assertTrue(!now.isEmpty)
    }

    @Test fun removingABookmarkOrANoteTakesOnlyThatOneAway() = runTest {
        val lib = FakeLibrary()
        lib.setBookmark(true, bookmark(1)); lib.setBookmark(true, bookmark(2))
        lib.saveNote(note("n1")); lib.saveNote(note("n2"))
        RemoveBookmark(lib)(bookmark(1))
        RemoveNote(lib)(note("n2"))
        val left = ObserveSavedItems(lib)().first()
        assertEquals(listOf(bookmark(2)), left.bookmarks)
        assertEquals(listOf(note("n1")), left.notes)
    }

    @Test fun guestItemsAreOfferedOnlyToASignedInStudent() = runTest {
        val lib = FakeLibrary().apply { guest = 3 }
        val session = FakeSession(user = null)
        val guest = GuestItems(lib, session)
        assertEquals("nobody signed in: nothing is offered", 0, guest.count())
        session.user = 7
        assertEquals(3, guest.count())
    }

    @Test fun sayingYesMovesGuestItemsToTheSignedInAccount() = runTest {
        val lib = FakeLibrary().apply { guest = 2 }
        val guest = GuestItems(lib, FakeSession(user = 7))
        assertEquals("none are left waiting", 0, guest.adopt())
        assertEquals(7, lib.adoptedBy)
    }

    @Test fun sayingYesWhileSignedOutChangesNothing() = runTest {
        val lib = FakeLibrary().apply { guest = 2 }
        val guest = GuestItems(lib, FakeSession(user = null))
        assertEquals(0, guest.adopt())
        assertEquals("nothing was adopted", null, lib.adoptedBy)
        assertEquals("the guest items stay on the phone", 2, lib.guest)
    }
}
