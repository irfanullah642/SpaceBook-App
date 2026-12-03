package pk.wantuch.spacebook.data.play

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeToSequence
import pk.wantuch.spacebook.domain.model.Mcq
import pk.wantuch.spacebook.domain.repository.PrepBankSource
import javax.inject.Inject
import javax.inject.Singleton

/** One row of a bank file (the same shape in both): the fields the Prep path needs. */
@Serializable
private data class BankRow(
    val id: Int = -1,
    val q: String = "",
    val options: List<String> = emptyList(),
    val answer: Int = 0,
    val explanation: String = "",
    val urdu: String = "",
    val subjectId: String = "",
    val cls: Int = 0,
    val category: String = "",
)

/**
 * Loads the bundled full MCQ bank once, off the main thread, the first time the Prep path needs it: assets/enriched_mcq_bank.json plus
 * assets/prep/extra_bank.json (the class-test books and questions the main bank lacks, built by tools/build_prep_extra_bank.js).
 * The files are read row by row, so the whole text and a JSON tree never sit in memory together (the test phone has 2 GB).
 */
@Singleton
class PrepBankSourceImpl @Inject constructor(@ApplicationContext private val context: Context) : PrepBankSource {
    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
    @Volatile private var byId: Map<Int, Mcq>? = null
    @Volatile private var bySubject: Map<String, List<Int>>? = null

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun load() {
        if (byId != null) return
        lock.withLock {
            if (byId != null) return
            withContext(Dispatchers.IO) {
                val items = HashMap<Int, Mcq>(48_000)
                val subjects = LinkedHashMap<String, MutableList<Int>>()
                for (file in listOf("enriched_mcq_bank.json", "prep/extra_bank.json")) {
                    val stream = runCatching { context.assets.open(file) }.getOrNull() ?: continue
                    stream.buffered().use { input ->
                        for ((n, r) in json.decodeToSequence<BankRow>(input).withIndex()) {
                            if (r.q.isBlank() || r.options.size < 2) continue
                            val id = if (r.id >= 0) r.id else n
                            items[id] = Mcq(
                                id = id, subjectId = r.subjectId, subject = (r.category.ifBlank { r.subjectId.substringAfter('-') }).replaceFirstChar { it.uppercase() }, cls = r.cls, category = r.category,
                                q = r.q, options = r.options, answer = r.answer, explanation = r.explanation, urdu = r.urdu,
                                rtl = r.q.any { it in '؀'..'ۿ' },
                            )
                            subjects.getOrPut(r.subjectId) { ArrayList() } += id
                        }
                    }
                }
                bySubject = subjects.mapValues { (_, v) -> v.sorted() }
                byId = items
            }
        }
    }

    override suspend fun byId(): Map<Int, Mcq> { load(); return byId.orEmpty() }
    override suspend fun idsBySubject(): Map<String, List<Int>> { load(); return bySubject.orEmpty() }
}
