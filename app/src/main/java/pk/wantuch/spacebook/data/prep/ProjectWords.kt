package pk.wantuch.spacebook.data.prep

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Distinct words in the book text, per language: en | ur | ps | ar, and all four together. */
@Serializable
data class WordCounts(val en: Int = 0, val ur: Int = 0, val ps: Int = 0, val ar: Int = 0, val all: Int = 0)

@Serializable
data class TopWord(val word: String = "", val count: Long = 0, val lang: String = "")

@Serializable
data class ClassMetric(
    val name: String = "",
    val books: Int = 0,
    val chapters: Int = 0,
    val topics: Int = 0,
    val pages: Int = 0,
    val words: Long = 0,
    val mcq: Int = 0,
    val short: Int = 0,
    val long: Int = 0,
    val num: Int = 0,
    val task: Int = 0,
    val fill: Int = 0,
    val tf: Int = 0,
    val lang: Int = 0,
    val totalQuestions: Int = 0,
)

@Serializable
data class ProjectTotals(
    val books: Int = 228,
    val curriculumBooks: Int = 174,
    val munawarBooks: Int = 42,
    val prePrimaryBooks: Int = 12,
    val chapters: Int = 2629,
    val govChapters: Int = 2161,
    val topics: Int = 11518,
    val govTopics: Int = 10114,
    val pages: Int = 41966,
    val digitalPages: Int = 32757,
    val words: Long = 32870612,
    val mcq: Int = 14606,
    val short: Int = 9026,
    val long: Int = 6937,
    val num: Int = 4913,
    val task: Int = 9617,
    val fill: Int = 4912,
    val tf: Int = 992,
    val lang: Int = 1152,
    val workedExamples: Int = 9582,
    val totalQuestions: Int = 52155,
)

/**
 * "Project Stats": how many distinct words the books hold, for the whole project and for each class.
 * The counts are the website's own (js/word_stats_summary.js, made by tools/word_stats/build_word_stats.js), which the app already
 * carries inside its offline copy of the site, so nothing extra is downloaded or packed.
 */
@Serializable
data class ProjectWords(
    val generated: String = "",
    val project: WordCounts = WordCounts(),
    val classes: Map<String, WordCounts> = emptyMap(),
    val totals: ProjectTotals = ProjectTotals(),
    val metrics: Map<String, ClassMetric> = emptyMap(),
    val top20Overall: List<TopWord> = emptyList(),
    val top20En: List<TopWord> = emptyList(),
    val top20UrduPashto: List<TopWord> = emptyList(),
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

        /** The file is `window.SB_WORD_STATS_SUMMARY = {...};` — the object in the middle is plain JSON. */
        fun parse(script: String): ProjectWords? {
            val from = script.indexOf('{')
            val to = script.lastIndexOf('}')
            if (from < 0 || to <= from) return null
            return runCatching { json.decodeFromString<ProjectWords>(script.substring(from, to + 1)) }.getOrNull()
        }

        fun load(context: Context): ProjectWords? =
            runCatching { context.assets.open("site/js/word_stats_summary.js").bufferedReader().use { it.readText() } }.getOrNull()?.let(::parse)
    }
}
