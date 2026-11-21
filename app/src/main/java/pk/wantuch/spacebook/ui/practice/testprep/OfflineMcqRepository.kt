package pk.wantuch.spacebook.ui.practice.testprep

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.random.Random

/** Tests no longer offered on Tests Preps: the generic Lecturer / Subject Specialist, Lecturer Arabic, PMS Tehsildar and Junior Clerk. */
val REMOVED_TRACKS = setOf("lecturer", "lecturer-arabic", "pms-tehsildar", "junior-clerk")

@Serializable
data class TestTrack(
    val id: String,
    val title: String,
    val fullName: String,
    val scale: String = "",
    val emoji: String = "📝",
    val color: String = "#0284c7"
)

data class McqItem(
    val id: Int,
    val subjectId: String,
    val subject: String = "",
    val cls: Int = 1,
    val chapter: Int = 1,
    val topic: String = "General",
    val page: Int = 1,
    val category: String = "General",
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String = "",
    val urdu: String = "",
    val isRtl: Boolean = false,
    val isSlo: Boolean = false,
    val qType: String = "exercise",
    val cognitiveLevel: String = "Conceptual"
)

data class SyllabusSection(
    val name: String,
    val id: String,
    val weight: Int,
    val cats: List<String>
)

val TRACK_SYLLABUS_SECTIONS: Map<String, List<SyllabusSection>> = mapOf(
    "pst" to listOf(
        SyllabusSection("English", "english", 25, listOf("eng")),
        SyllabusSection("General Science", "science", 25, listOf("sci", "phys", "chem", "bio")),
        SyllabusSection("Mathematics", "maths", 20, listOf("math")),
        SyllabusSection("Urdu", "urdu", 10, listOf("urdu")),
        SyllabusSection("Islamiyat", "islamiat", 10, listOf("isl", "nazira")),
        SyllabusSection("Social Studies", "social", 10, listOf("sst", "sstum", "geo", "gk"))
    ),
    "ct" to listOf(
        SyllabusSection("General Science", "science", 25, listOf("sci", "phys", "chem", "bio")),
        SyllabusSection("Mathematics", "maths", 25, listOf("math")),
        SyllabusSection("English", "english", 20, listOf("eng")),
        SyllabusSection("Social Studies & Pak Study", "social", 15, listOf("sst", "sstum", "geo", "gk", "pakstudies")),
        SyllabusSection("Islamiyat", "islamiat", 15, listOf("isl", "nazira"))
    ),
    "sst-bio" to listOf(
        SyllabusSection("Biology", "biology", 40, listOf("bio", "sci")),
        SyllabusSection("Chemistry", "chemistry", 40, listOf("chem", "sci")),
        SyllabusSection("General Science", "science", 12, listOf("sci")),
        SyllabusSection("English", "english", 8, listOf("eng"))
    ),
    "sst-math" to listOf(
        SyllabusSection("Mathematics & Statistics", "maths", 40, listOf("math")),
        SyllabusSection("Physics", "physics", 40, listOf("phys", "sci")),
        SyllabusSection("General Science", "science", 12, listOf("sci")),
        SyllabusSection("English", "english", 8, listOf("eng"))
    ),
    "sst-gen" to listOf(
        SyllabusSection("English", "english", 35, listOf("eng")),
        SyllabusSection("Pakistan Studies", "pakstudies", 25, listOf("sst", "pakstudies")),
        SyllabusSection("History & Geography", "social", 20, listOf("sst", "sstum", "geo", "gk")),
        SyllabusSection("Islamiyat", "islamiat", 10, listOf("isl", "nazira")),
        SyllabusSection("Urdu", "urdu", 10, listOf("urdu"))
    ),
    "pet" to listOf(
        SyllabusSection("Health & Physical Education", "hpe", 50, listOf("sci")),
        SyllabusSection("Human Body & Science", "science", 25, listOf("sci", "bio")),
        SyllabusSection("English", "english", 25, listOf("eng"))
    ),
    "dm" to listOf(
        SyllabusSection("Drawing & Art", "drawing", 40, listOf("drawing")),
        SyllabusSection("Mathematics & Geometry", "maths", 20, listOf("math")),
        SyllabusSection("English", "english", 20, listOf("eng")),
        SyllabusSection("General Science", "science", 20, listOf("sci"))
    ),
    "tt" to listOf(
        SyllabusSection("Quran (Mutalia / Nazira)", "quran", 35, listOf("nazira", "isl")),
        SyllabusSection("Islamiyat", "islamiat", 35, listOf("isl")),
        SyllabusSection("Urdu", "urdu", 15, listOf("urdu")),
        SyllabusSection("Arabic", "arabic", 15, listOf("arabic"))
    ),
    "at" to listOf(
        SyllabusSection("Arabic", "arabic", 40, listOf("arabic")),
        SyllabusSection("Quran (Mutalia / Nazira)", "quran", 40, listOf("nazira", "isl")),
        SyllabusSection("Islamiyat", "islamiat", 20, listOf("isl"))
    ),
    "lecturer" to listOf(
        SyllabusSection("Subject Mastery", "science", 80, listOf("sci", "phys", "chem", "bio", "math", "comp")),
        SyllabusSection("English & Pedagogy", "english", 20, listOf("eng"))
    )
)

class OfflineMcqRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private var cachedBank: List<McqItem>? = null
    private var cachedTracks: List<TestTrack>? = null
    private var cachedCatalog: List<CatalogClass>? = null

    suspend fun loadCatalog(): List<CatalogClass> = withContext(Dispatchers.IO) {
        if (cachedCatalog != null) return@withContext cachedCatalog!!
        try {
            val content = context.assets.open("app_catalog.json").bufferedReader().use { it.readText() }
            val cat = json.decodeFromString<AppCatalogDto>(content)
            cachedCatalog = cat.classes
            cat.classes
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun loadTracks(): List<TestTrack> = withContext(Dispatchers.IO) {
        if (cachedTracks != null) return@withContext cachedTracks!!
        try {
            val content = context.assets.open("prep_tests.json").bufferedReader().use { it.readText() }
            // tracks taken off Tests Preps (as on the website, sb-tests-preps.js REMOVED)
            val list = json.decodeFromString<List<TestTrack>>(content).filter { it.id !in REMOVED_TRACKS }
            cachedTracks = list
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun loadAllQuestions(): List<McqItem> = withContext(Dispatchers.IO) {
        if (cachedBank != null) return@withContext cachedBank!!
        try {
            val filename = try {
                context.assets.open("enriched_mcq_bank.json").close()
                "enriched_mcq_bank.json"
            } catch (_: Exception) {
                "mcq_bank.json"
            }
            val text = context.assets.open(filename).bufferedReader().use { it.readText() }
            val array = Json.parseToJsonElement(text).jsonArray
            val items = array.mapIndexed { idx, el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.int ?: idx
                val q = obj["q"]?.jsonPrimitive?.content ?: ""
                val options = obj["options"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
                val answer = obj["answer"]?.jsonPrimitive?.int ?: 0
                val explanation = obj["explanation"]?.jsonPrimitive?.content ?: ""
                val urdu = obj["urdu"]?.jsonPrimitive?.content ?: ""
                val subjectId = obj["subjectId"]?.jsonPrimitive?.content ?: ""
                val cls = obj["cls"]?.jsonPrimitive?.int ?: 9
                val chapter = obj["chapter"]?.jsonPrimitive?.int ?: 1
                val topic = obj["topic"]?.jsonPrimitive?.content ?: "Exercises"
                val page = obj["page"]?.jsonPrimitive?.int ?: 10
                val category = obj["category"]?.jsonPrimitive?.content ?: "General"
                val isSlo = obj["isSlo"]?.jsonPrimitive?.content?.toBooleanStrictOrNull()
                    ?: (obj["type"]?.jsonPrimitive?.content == "slo")
                val qType = obj["type"]?.jsonPrimitive?.content ?: if (isSlo) "slo" else "exercise"
                val cognitiveLevel = obj["cognitiveLevel"]?.jsonPrimitive?.content
                    ?: if (isSlo) "Conceptual Understanding" else "Exercise Application"

                McqItem(
                    id = id,
                    subjectId = subjectId,
                    subject = category.replaceFirstChar { it.uppercase() },
                    cls = cls,
                    chapter = chapter,
                    topic = topic,
                    page = page,
                    category = category,
                    question = q,
                    options = options,
                    answer = answer,
                    explanation = explanation,
                    urdu = urdu,
                    isRtl = urdu.isNotEmpty() && q.isEmpty(),
                    isSlo = isSlo,
                    qType = qType,
                    cognitiveLevel = cognitiveLevel
                )
            }
            cachedBank = items
            items
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun checkCatMatch(c: String, s: String): Boolean {
        return when {
            s == "english" || s == "eng" -> c == "eng"
            s == "science" || s == "general science" || s == "sci" -> c == "sci" || c == "phys" || c == "chem" || c == "bio"
            s == "math" || s == "maths" || s == "mathematics" -> c == "math"
            s == "physics" || s == "phys" -> c == "sci" || c == "phys"
            s == "chemistry" || s == "chem" -> c == "sci" || c == "chem"
            s == "biology" || s == "bio" -> c == "sci" || c == "bio"
            s == "urdu" -> c == "urdu"
            s == "pashto" -> c == "pashto"
            s == "islamiyat" || s == "islamiat" || s == "isl" -> c == "isl" || c == "nazira"
            s == "quran" || s == "nazira" -> c == "nazira" || c == "isl"
            s == "arabic" -> c == "arabic"
            s == "social studies" || s == "social" || s == "pakistan studies" || s == "pakstudies" || s == "history" -> {
                c == "sst" || c == "sstum" || c == "geo" || c == "gk"
            }
            s == "computer" || s == "computer science" || s == "comp" -> c == "comp"
            s == "drawing" || s == "art" -> c == "drawing"
            s == "hpe" -> c == "sci" || c == "bio"
            s == "general knowledge" || s == "gk" -> c == "gk" || c == "sst"
            else -> c == s || c.contains(s) || s.contains(c)
        }
    }

    private fun matchesSubject(item: McqItem, subjectName: String): Boolean {
        val s = subjectName.trim().lowercase()
        val c = item.category.trim().lowercase()
        val sid = item.subjectId.trim().lowercase()

        return checkCatMatch(c, s) || sid.contains(s)
    }

    private fun isLanguageSubject(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("eng") || n.contains("urdu") || n.contains("pashto") || n.contains("arabic") || n.contains("arabi") || n.contains("english")
    }

    private fun isGrammarOrVocabQuestion(item: McqItem): Boolean {
        val topic = item.topic.lowercase()
        val cat = item.category.lowercase()
        val qText = item.question.lowercase()
        val urduText = item.urdu

        val vocabIndicators = listOf(
            "meaning of word", "meaning of words", "word meaning", "word meanings",
            "vocabulary", "words-opposites", "words-similars", "words-use",
            "opposites", "antonym", "synonym", "grammar", "grammatical",
            "part of speech", "parts of speech", "tenses", "preposition", "punctuation",
            "الفاظ معنی", "الفاظ متضاد", "الفاظ مترادف", "الفاظ استعمال", "واحد جمع", "مذکر مونث", "قواعد"
        )
        if (vocabIndicators.any { topic.contains(it) || cat.contains(it) }) return true

        if (qText.contains("meaning of") ||
            qText.contains("what is the meaning") ||
            qText.contains("means in urdu") ||
            qText.contains("means in english") ||
            qText.contains("which part of speech") ||
            qText.contains("is an example of noun") ||
            qText.contains("is an example of verb") ||
            qText.contains("synonym of") ||
            qText.contains("antonym of") ||
            qText.contains("opposite of") ||
            urduText.contains("کا اردو میں کیا معنی") ||
            urduText.contains("کا معنی کیا ہے") ||
            urduText.contains("کا مطلب کیا ہے") ||
            urduText.contains("کا متضاد کیا ہے") ||
            urduText.contains("کا مترادف کیا ہے")
        ) return true

        return false
    }

    suspend fun getQuestionsForTrack(
        trackId: String,
        count: Int = 30,
        selectedSubjects: List<String> = emptyList(),
        difficulty: String = "easy_hard",
        includeStory: Boolean = true
    ): List<McqItem> = withContext(Dispatchers.IO) {
        val all = loadAllQuestions()
        if (all.isEmpty()) return@withContext emptyList()

        // 1. Determine track syllabus sections in strict syllabus percentage order
        var sections = TRACK_SYLLABUS_SECTIONS[trackId] ?: TRACK_SYLLABUS_SECTIONS["pst"]!!
        if (selectedSubjects.isNotEmpty()) {
            val filtered = sections.filter { sec ->
                selectedSubjects.any { sub -> checkCatMatch(sec.id, sub) || sec.cats.any { c -> checkCatMatch(c, sub) } }
            }
            if (filtered.isNotEmpty()) {
                sections = filtered
            } else {
                sections = selectedSubjects.map { sub ->
                    SyllabusSection(sub.replaceFirstChar { it.uppercase() }, sub, 10, listOf(sub))
                }
            }
        }

        val targetCount = if (count >= 1000) minOf(4000, all.size) else count
        val isUnlimited = (count >= 1000)

        // 2. Calculate quotas for each subject based on defined syllabus percentage
        val totalWeight = sections.sumOf { it.weight }.coerceAtLeast(1)
        val quotas = mutableListOf<Int>()
        var sumQuota = 0

        sections.forEach { sec ->
            val qCount = if (isUnlimited) 99999 else Math.round(targetCount.toDouble() * (sec.weight.toDouble() / totalWeight.toDouble())).toInt().coerceAtLeast(1)
            quotas.add(qCount)
            sumQuota += qCount
        }

        if (!isUnlimited) {
            var diffQuota = targetCount - sumQuota
            while (diffQuota != 0) {
                if (diffQuota > 0) {
                    quotas[0]++
                    diffQuota--
                } else {
                    val maxIdx = quotas.indexOf(quotas.maxOrNull() ?: quotas[0])
                    if (quotas[maxIdx] > 1) {
                        quotas[maxIdx]--
                        diffQuota++
                    } else break
                }
            }
        }

        val storyKeywords = listOf("طوطا", "طوطے", "بانو", "چڑیا", "سبق", "کہانی", "نظم", "شاعر", "کردار", "carrot", "tortoise", "hare", "story", "lesson")
        val finalQueue = mutableListOf<McqItem>()

        // 3. Build queue subject-by-subject strictly in the defined syllabus % sequence:
        // (e.g. 25% English comes first, then 25% General Science, then 20% Mathematics, then Urdu, etc.)
        sections.forEachIndexed { sIdx, sec ->
            val quota = quotas[sIdx]
            if (quota <= 0) return@forEachIndexed

            var secQuestions = all.filter { item ->
                sec.cats.any { c -> checkCatMatch(item.category.lowercase(), c) } || matchesSubject(item, sec.id)
            }

            // Strict Rule: Non-language subjects (Science, Math, Social Studies, Islamiat, etc.) MUST NOT have word meanings or grammar questions!
            val isLang = isLanguageSubject(sec.id) || sec.cats.any { isLanguageSubject(it) }
            if (!isLang) {
                secQuestions = secQuestions.filter { !isGrammarOrVocabQuestion(it) }
            }

            if (!includeStory) {
                val noStory = secQuestions.filter { item ->
                    val text = (item.question + " " + item.urdu + " " + item.topic).lowercase()
                    storyKeywords.none { kw -> text.contains(kw) }
                }
                if (noStory.isNotEmpty()) secQuestions = noStory
            }

            if (secQuestions.isEmpty()) return@forEachIndexed

            // 4. Split into Exercise-based and SLO conceptual questions
            val exercisePool = secQuestions.filter { !it.isSlo && it.qType != "slo" }.toMutableList()
            val sloPool = secQuestions.filter { it.isSlo || it.qType == "slo" }.toMutableList()

            val comparator = when (difficulty) {
                "hard_easy" -> compareByDescending<McqItem> { it.cls }.thenByDescending { it.chapter }.thenBy { it.id }
                "random" -> null
                else -> compareBy<McqItem>({ it.cls }, { it.chapter }, { it.id })
            }

            if (comparator != null) {
                exercisePool.sortWith(comparator)
                sloPool.sortWith(comparator)
            } else {
                exercisePool.shuffle()
                sloPool.shuffle()
            }

            // 5. Alternating selection: some time Exercise, some time SLO
            // Ensuring all exercise categories/chapters are covered
            val sectionPicked = mutableListOf<McqItem>()
            var preferExercise = Random.nextBoolean()

            while (sectionPicked.size < quota && (exercisePool.isNotEmpty() || sloPool.isNotEmpty())) {
                val chosen = if (exercisePool.isNotEmpty() && sloPool.isNotEmpty()) {
                    val item = if (preferExercise) exercisePool.removeAt(0) else sloPool.removeAt(0)
                    preferExercise = if (Random.nextFloat() < 0.5f) !preferExercise else preferExercise
                    item
                } else if (exercisePool.isNotEmpty()) {
                    exercisePool.removeAt(0)
                } else {
                    sloPool.removeAt(0)
                }
                sectionPicked.add(chosen)
            }

            finalQueue.addAll(sectionPicked)
        }

        if (finalQueue.isNotEmpty()) finalQueue else all.take(targetCount)
    }
}
