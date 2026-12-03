package pk.wantuch.spacebook.data.play

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import java.io.File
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
 *
 * Reading the 42,000 rows took about 15 s on the test phone the first time the Prep tab opened. The Prep path needs only the ids of each
 * book's MCQs, so those are kept in a small file ([IdCache]) after the first full read: from then on the path is drawn from that file in a
 * moment and the questions themselves are read later, when a round needs them (or in the background).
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
    override suspend fun idsBySubject(): Map<String, List<Int>> {
        bySubject?.let { return it }
        val cached = withContext(Dispatchers.IO) { IdCache.read(cacheFile()) }
        if (cached != null) { bySubject = cached; return cached }
        load()
        val full = bySubject.orEmpty()
        if (full.isNotEmpty()) withContext(Dispatchers.IO) { IdCache.write(cacheFile(), full) }
        return full
    }

    /** one file per install of the app (its update time), so a new build or new bank files never meet an old list; older ones are removed */
    private fun cacheFile(): File {
        val stamp = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        val name = "prep_ids_$stamp.txt"
        runCatching { context.cacheDir.listFiles { f -> f.name.startsWith("prep_ids_") && f.name != name }?.forEach { it.delete() } }
        return File(context.cacheDir, name)
    }
}

/** the ids of each book's MCQs as text: one line per book, "book<TAB>id,id,id" (pure, tested in PrepIdCacheTest) */
internal object IdCache {
    fun encode(map: Map<String, List<Int>>): String = buildString {
        for ((k, v) in map) { append(k).append('\t'); v.forEachIndexed { i, id -> if (i > 0) append(','); append(id) }; append('\n') }
        append("#end\n")      // a file cut short (app killed while writing) is not trusted
    }

    fun decode(text: String): Map<String, List<Int>>? {
        if (!text.endsWith("#end\n")) return null
        val out = LinkedHashMap<String, List<Int>>()
        for (line in text.lineSequence()) {
            if (line.isEmpty() || line == "#end") continue
            val tab = line.indexOf('\t')
            if (tab <= 0) return null
            val ids = ArrayList<Int>()
            for (p in line.substring(tab + 1).split(',')) { if (p.isEmpty()) continue; ids += p.toIntOrNull() ?: return null }
            out[line.substring(0, tab)] = ids
        }
        return out.takeIf { it.isNotEmpty() }
    }

    fun read(file: File): Map<String, List<Int>>? = runCatching { if (file.isFile) decode(file.readText()) else null }.getOrNull()

    fun write(file: File, map: Map<String, List<Int>>) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(encode(map))
            if (!tmp.renameTo(file)) tmp.delete()
        }
    }
}
