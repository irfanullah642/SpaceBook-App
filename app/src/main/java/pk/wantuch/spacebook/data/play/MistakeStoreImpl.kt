package pk.wantuch.spacebook.data.play

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.model.MistakeBook
import pk.wantuch.spacebook.domain.repository.MistakeStore
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the [MistakeBook] on this phone as one small JSON text (at most [MistakeBook.MAX_ITEMS] questions). */
@Singleton
class MistakeStoreImpl @Inject constructor(@ApplicationContext context: Context, private val json: Json) : MistakeStore {
    private val sp = context.getSharedPreferences("sb_mistakes", Context.MODE_PRIVATE)
    private val lock = Mutex()

    override suspend fun book(): MistakeBook = lock.withLock { read() }
    override suspend fun wrong(id: Int, subjectId: String, today: Int) = lock.withLock { write(read().wrong(id, subjectId, today)) }
    override suspend fun right(id: Int, today: Int) = lock.withLock { write(read().right(id, today)) }

    private fun read(): MistakeBook =
        sp.getString("book", null)?.let { runCatching { json.decodeFromString(MistakeBook.serializer(), it) }.getOrNull() } ?: MistakeBook()

    private fun write(book: MistakeBook) {
        sp.edit().putString("book", json.encodeToString(MistakeBook.serializer(), book)).apply()
    }
}
