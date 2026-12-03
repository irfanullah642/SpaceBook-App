package pk.wantuch.spacebook.data.play

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pk.wantuch.spacebook.domain.model.Mcq
import pk.wantuch.spacebook.domain.repository.PrepBankSource
import javax.inject.Inject
import javax.inject.Singleton

/** Loads the bundled full MCQ bank (assets/enriched_mcq_bank.json) once, off the main thread, the first time the Prep path needs it. */
@Singleton
class PrepBankSourceImpl @Inject constructor(@ApplicationContext private val context: Context) : PrepBankSource {
    private val lock = Mutex()
    @Volatile private var byId: Map<Int, Mcq>? = null
    @Volatile private var bySubject: Map<String, List<Int>>? = null

    private suspend fun load() {
        if (byId != null) return
        lock.withLock {
            if (byId != null) return
            withContext(Dispatchers.IO) {
                val text = context.assets.open("enriched_mcq_bank.json").bufferedReader().use { it.readText() }
                val items = HashMap<Int, Mcq>(24_000)
                val subjects = LinkedHashMap<String, MutableList<Int>>()
                for ((n, el) in Json.parseToJsonElement(text).jsonArray.withIndex()) {
                    val o = el.jsonObject
                    val id = o["id"]?.jsonPrimitive?.int ?: n
                    val q = o["q"]?.jsonPrimitive?.content.orEmpty()
                    val options = o["options"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
                    if (q.isBlank() || options.size < 2) continue
                    val sid = o["subjectId"]?.jsonPrimitive?.content.orEmpty()
                    val cls = o["cls"]?.jsonPrimitive?.int ?: 0
                    val category = o["category"]?.jsonPrimitive?.content.orEmpty()
                    items[id] = Mcq(
                        id = id, subjectId = sid, subject = category.replaceFirstChar { it.uppercase() }, cls = cls, category = category, q = q, options = options,
                        answer = o["answer"]?.jsonPrimitive?.int ?: 0, explanation = o["explanation"]?.jsonPrimitive?.content.orEmpty(),
                        urdu = o["urdu"]?.jsonPrimitive?.content.orEmpty(), rtl = q.any { it in '\u0600'..'\u06FF' }
                    )
                    subjects.getOrPut(sid) { ArrayList() } += id
                }
                bySubject = subjects.mapValues { (_, v) -> v.sorted() }
                byId = items
            }
        }
    }

    override suspend fun byId(): Map<Int, Mcq> { load(); return byId.orEmpty() }
    override suspend fun idsBySubject(): Map<String, List<Int>> { load(); return bySubject.orEmpty() }
}
