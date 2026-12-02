package pk.wantuch.spacebook.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.SavedItems
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.SessionRepository
import javax.inject.Inject

/** The Saved screen's list: the bookmarks and the notes together, each already newest-first as the repository gives them. */
class ObserveSavedItems @Inject constructor(private val library: LibraryRepository) {
    operator fun invoke(): Flow<SavedItems> = combine(library.bookmarks(), library.notes()) { b, n -> SavedItems(b, n) }
}

class RemoveBookmark @Inject constructor(private val library: LibraryRepository) {
    suspend operator fun invoke(bookmark: Bookmark) = library.setBookmark(false, bookmark)
}

class RemoveNote @Inject constructor(private val library: LibraryRepository) {
    suspend operator fun invoke(note: Note) = library.deleteNote(note.id)
}

/**
 * Bookmarks, notes and positions made on this phone before anybody signed in. They are offered only to a signed-in student, who may add
 * them to the account ([adopt]); the answer "no" leaves them on the phone.
 */
class GuestItems @Inject constructor(private val library: LibraryRepository, private val session: SessionRepository) {
    suspend fun count(): Int = if (session.currentUserId() != null) library.guestCount() else 0

    /** @return how many are still waiting afterwards (0 when they were adopted, or nobody is signed in) */
    suspend fun adopt(): Int {
        session.currentUserId()?.let { library.adoptGuest(it) }
        return count()
    }
}
