package pk.wantuch.spacebook.ui.reader

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.repository.OfflineRepository
import pk.wantuch.spacebook.platform.WebSiteServer
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.SiteAddress
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.SyncRepository
import pk.wantuch.spacebook.ui.games.GameKeys
import pk.wantuch.spacebook.ui.games.GamePage
import pk.wantuch.spacebook.ui.games.PageGame
import pk.wantuch.spacebook.ui.web.WebController
import javax.inject.Inject

@HiltViewModel
class ReaderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val endpoint: SiteAddress,
    private val json: Json,
    private val library: LibraryRepository,
    private val sync: SyncRepository,
    private val store: WebSiteServer,
    val offline: OfflineRepository,
    private val play: PlayStore,
    private val ownerPass: pk.wantuch.spacebook.access.OwnerPass,
    private val pool: pk.wantuch.spacebook.ui.web.WebPool,
) : ViewModel() {

    // opening a book counts for today's mission on Home
    init { viewModelScope.launch { kotlinx.coroutines.delay(20_000); play.openLesson() } }   // a lesson counts after 20 s in the book, not at the first tap

    fun newController() = pool.take()
    fun recycleController(c: WebController) = pool.recycle(c)

    /** (bytes of this book's files still missing from the phone, or null when the book list is unknown) */
    suspend fun missingBytes(subjectId: String): Long? {
        val map = offline.map()
        if (map.subjects[subjectId] == null) return null
        val st = offline.stat(map, listOf(subjectId))
        return st.totalBytes - st.doneBytes
    }

    fun downloadBook(subjectId: String, name: String) = offline.start(listOf(subjectId), name)

    /** bytes one chapter still needs (0 = it opens now; null = the book list does not know this book) */
    suspend fun chapterMissingBytes(subjectId: String, chapter: Int): Long? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val map = offline.map()
        if (map.subjects[subjectId] == null) null else offline.chapterMissingBytes(map, subjectId, chapter)
    }

    /** true when the book is split into chapters, so one chapter can be downloaded on its own */
    suspend fun hasChapterFiles(subjectId: String): Boolean = offline.map().subjects[subjectId]?.chapters?.isNotEmpty() == true

    /**
     * true when [src] (a chapter file the page could not read, "content/ch/<book>/<list>-<n>.json?v=...") belongs to [chapter] of the
     * book, or to no chapter the book list knows (a book file that names other chapter files than the list): either way the chapter
     * on screen may be missing text. A file of another chapter (a word list covering the whole book) is false.
     */
    suspend fun isOpenedChapterFile(subjectId: String, chapter: Int, src: String): Boolean {
        val i = src.indexOf("content/ch/")
        if (i < 0) return false
        val path = src.substring(i).substringBefore('?').substringBefore('#')
        val s = offline.map().subjects[subjectId] ?: return true
        return path in s.chapters.getOrElse(chapter) { emptyList() } || s.chapters.none { path in it }
    }

    /** the next chapter, early and quietly (no bar, no blocking): only when domain.model.ChapterFetch.prefetchNext says yes */
    suspend fun prefetchNext(subjectId: String, nextChapter: Int, net: pk.wantuch.spacebook.domain.model.Net, autoOn: Boolean) {
        val has = offline.map().subjects[subjectId]?.chapters?.let { nextChapter in it.indices } == true
        val missing = if (has) chapterMissingBytes(subjectId, nextChapter) else null
        if (pk.wantuch.spacebook.domain.model.ChapterFetch.prefetchNext(missing, net, has, autoOn)) offline.startQuiet(listOf(subjectId), nextChapter)
    }

    fun downloadChapter(subjectId: String, name: String, chapter: Int) = offline.start(listOf(subjectId), name, chapter)

    suspend fun position(subjectId: String): ReadingPosition? = library.position(subjectId)

    fun savePosition(p: ReadingPosition) = viewModelScope.launch { library.savePosition(p) }

    fun isBookmarked(subjectId: String, chapter: Int, tab: String, page: Int): Flow<Boolean> = library.isBookmarked(subjectId, chapter, tab, page)

    fun setBookmark(on: Boolean, b: Bookmark) = viewModelScope.launch { library.setBookmark(on, b) }

    fun notesFor(subjectId: String, chapter: Int, tab: String, page: Int): Flow<List<Note>> = library.notesFor(subjectId, chapter, tab, page)

    /** a note, or (isHighlight) a highlighted sentence: the same items the website keeps, so they follow the account */
    fun saveNote(n: Note) = viewModelScope.launch { library.saveNote(n) }
    fun deleteNote(id: String) = viewModelScope.launch { library.deleteNote(id) }

    /** A game step done on [page]: stored now, sent when there is a network, coins decided by the server. */
    fun gameStep(page: GamePage, game: PageGame, step: Int, total: Int) = viewModelScope.launch {
        sync.rewardStep(GameKeys.rewardKey(page, game.id, total), "${game.title}: ${page.chapterTitle}", total, step)
    }
}
