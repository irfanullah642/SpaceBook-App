package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.PolicyTest
import pk.wantuch.spacebook.domain.model.PrepBook
import pk.wantuch.spacebook.domain.model.PrepPlan
import pk.wantuch.spacebook.domain.model.PrepPolicy
import pk.wantuch.spacebook.domain.model.StepProgress
import java.io.File
import kotlin.random.Random

/** The Prep plan of a test: the website's levels system as the app uses it (assets/prep/policy.json), and the rules that work on it. */
class V2PrepPlanTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private fun asset(path: String) = File("src/main/assets/$path").readText()
    private val policy: PrepPolicy = json.decodeFromString(asset("prep/policy.json"))

    /** every book of the app (assets/classtests/index.json) */
    private val books: List<PrepBook> = json.parseToJsonElement(asset("classtests/index.json")).jsonObject["classes"]!!.jsonObject.flatMap { (c, list) ->
        list.jsonArray.map { b -> val s = b.jsonObject["s"]!!.jsonPrimitive.content; PrepBook(c.toInt(), s, s.removePrefix("cls$c-")) }
    }

    /** ids for every book, one block of 600 per book, so a step's pool is large enough and all ids are different */
    private val idsBySubject: Map<String, List<Int>> = books.mapIndexed { i, b -> b.id to (i * 1000 until i * 1000 + 600).toList() }.toMap()

    private fun test(key: String): PolicyTest = policy.tests.first { it.key == key }
    private fun sets(key: String, level: Int) = PrepPlan.levelSets(test(key), level, books, idsBySubject)

    @Test fun the_policy_holds_the_twelve_tests_of_the_website_and_twelve_levels() {
        assertEquals(12, policy.levels)
        assertEquals(setOf("pst", "ct", "dm", "pet", "tt", "at", "qari", "ct-it", "sst-bio", "sst-math", "sst-gen", "sst-it"), policy.tests.map { it.key }.toSet())
        for (t in policy.tests) assertEquals("${t.key}: weights add up to 100", 100, t.steps.sumOf { it.weight })
    }

    @Test fun a_steps_required_mcqs_follow_its_weight_and_pst_splits_gk_into_pakistan_studies_and_islamiyat() {
        for (t in policy.tests) for (s in t.steps) assertEquals("${t.key} ${s.code}", s.weight * 200 / 25, s.quota)
        val pst = test("pst")
        assertEquals(listOf("en", "ma", "gs", "ss", "pe", "ps", "is"), pst.steps.map { it.code })
        assertEquals(listOf(200, 200, 160, 80, 80, 40, 40), pst.steps.map { it.quota })
        assertEquals(listOf("gk"), test("ct").steps.map { it.code }.filter { it == "gk" })
    }

    @Test fun every_book_key_a_step_draws_on_exists_in_the_books() {
        val known = books.map { it.key }.toSet()
        for (t in policy.tests) for (s in t.steps) for ((i, keys) in s.keys.withIndex()) for (k in keys) assertTrue("${t.key} ${s.code} level ${i + 1}: unknown key $k", k in known)
    }

    @Test fun every_level_of_every_test_has_a_past_paper_that_the_app_has() {
        val idx = json.parseToJsonElement(asset("pastpapers/index.json")).jsonObject["folders"]!!.jsonObject
        val have = idx.values.flatMap { f -> f.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content } }.toSet()
        for (t in policy.tests) for (l in 1..12) {
            val id = PrepPlan.paperId(t, l)
            assertNotNull("${t.key} level $l has no paper", id)
            assertTrue("${t.key} level $l: $id is not in the app", id in have)
        }
    }

    @Test fun level_n_draws_on_the_class_n_books_and_a_step_is_never_larger_than_its_quota() {
        val s = sets("pst", 5)
        assertTrue(s.getValue("en").size == 200 && s.getValue("ma").size == 200)
        for (step in test("pst").steps) assertTrue(s.getValue(step.code).size <= step.quota)
        val classOfId = books.flatMapIndexed { i, b -> (i * 1000 until i * 1000 + 600).map { it to b.cls } }.toMap()
        for (id in s.getValue("en")) assertEquals(5, classOfId[id])
    }

    @Test fun an_mcq_is_in_one_step_only_and_the_sets_are_the_same_every_time() {
        val s = sets("pst", 5)
        val all = s.values.flatten()
        assertEquals(all.size, all.toSet().size)
        assertEquals(s, sets("pst", 5))
        assertFalse(sets("pst", 5) == sets("pst", 6))
    }

    @Test fun a_step_with_no_books_at_a_level_is_empty_and_is_left_out_of_the_level_percent() {
        val s = sets("pst", 1)                      // Class 1 has no science, social studies or Pakistan Studies book
        assertTrue(s.getValue("gs").isEmpty() && s.getValue("ss").isEmpty() && s.getValue("ps").isEmpty())
        assertTrue(s.getValue("en").isNotEmpty())
        val t = test("pst")
        val answered = mapOf("en" to s.getValue("en").toSet())
        val pct = PrepPlan.levelPercent(t, s, answered, testedOut = false)
        assertTrue("only steps with MCQs count", pct in 1..99)
        assertEquals(100, PrepPlan.levelPercent(t, s, emptyMap(), testedOut = true))
    }

    @Test fun pedagogy_gives_each_level_its_own_slice_of_one_pool() {
        val a = sets("pst", 1).getValue("pe"); val b = sets("pst", 2).getValue("pe")
        assertEquals(80, a.size); assertEquals(80, b.size)
        assertTrue(a.intersect(b.toSet()).isEmpty())
    }

    @Test fun the_level_percent_counts_each_step_by_its_weight() {
        val t = test("pst"); val s = sets("pst", 5)
        val englishOnly = mapOf("en" to s.getValue("en").toSet())
        val p = PrepPlan.levelPercent(t, s, englishOnly, false)
        val weightOfStepsWithMcqs = t.steps.filter { s.getValue(it.code).isNotEmpty() }.sumOf { it.weight }
        assertEquals(25 * 100 / weightOfStepsWithMcqs, p)
        val everything = s.mapValues { it.value.toSet() }
        assertEquals(100, PrepPlan.levelPercent(t, s, everything, false))
        assertEquals(0, PrepPlan.levelPercent(t, s, emptyMap(), false))
    }

    @Test fun a_session_is_the_next_ten_not_answered_and_a_revision_once_all_are_done() {
        val set = (1..25).toList()
        assertEquals((1..10).toList(), PrepPlan.nextSession(set, emptySet()).ids)
        assertEquals((6..15).toList(), PrepPlan.nextSession(set, (1..5).toSet()).ids)
        assertEquals((21..25).toList(), PrepPlan.nextSession(set, (1..20).toSet()).ids)
        val done = PrepPlan.nextSession(set, set.toSet(), random = Random(1))
        assertTrue(done.revision); assertEquals(10, done.ids.size); assertTrue(done.ids.all { it in set })
        assertFalse(PrepPlan.nextSession(set, emptySet()).revision)
    }

    @Test fun test_out_takes_one_mcq_from_each_step_in_turn() {
        val s = sets("pst", 5)
        val ids = PrepPlan.testOutIds(test("pst"), s)
        assertEquals(15, ids.size); assertEquals(15, ids.toSet().size)
        val firstRound = test("pst").steps.mapNotNull { s.getValue(it.code).firstOrNull() }
        assertEquals(firstRound, ids.take(firstRound.size))
    }

    @Test fun restudy_masters_an_mcq_after_two_right_answers_in_a_row() {
        var m = PrepPlan.restudyWrong(emptyMap(), 7)
        assertEquals(mapOf(7 to 0), m)
        m = PrepPlan.restudyRight(m, 7); assertEquals(mapOf(7 to 1), m)
        m = PrepPlan.restudyWrong(m, 7); assertEquals(mapOf(7 to 0), m)             // a wrong answer starts again
        m = PrepPlan.restudyRight(PrepPlan.restudyRight(m, 7), 7); assertTrue(m.isEmpty())
        assertEquals(mapOf(1 to 0), PrepPlan.restudyRight(mapOf(1 to 0), 99))       // an MCQ that is not in Restudy is not added
    }

    @Test fun level_one_is_free_for_everybody_and_so_is_step_one_of_level_two() {
        assertTrue(PrepPlan.isFree(policy, 1, 1)); assertTrue(PrepPlan.isFree(policy, 1, 5))
        assertTrue(PrepPlan.isFree(policy, 2, 1)); assertFalse(PrepPlan.isFree(policy, 2, 2)); assertFalse(PrepPlan.isFree(policy, 7, 1))
    }

    @Test fun the_current_level_is_the_first_one_not_finished() {
        assertEquals(1, PrepPlan.currentLevel(listOf(0, 0, 0)))
        assertEquals(3, PrepPlan.currentLevel(listOf(100, 100, 40, 0)))
        assertEquals(12, PrepPlan.currentLevel(List(12) { 100 }))
        assertEquals(40, PrepPlan.testPercent(listOf(100, 100, 0, 0, 0)))
    }

    @Test fun vocabulary_papers_and_progress_follow_the_websites_numbers() {
        assertEquals(769, PrepPlan.vocabWords(policy, 1)); assertEquals(9231, PrepPlan.vocabWords(policy, 12))
        assertTrue(PrepPlan.paperDone(80, 100)); assertFalse(PrepPlan.paperDone(79, 100)); assertFalse(PrepPlan.paperDone(0, 0))
        assertEquals(50, StepProgress(200, 100).percent); assertTrue(StepProgress(40, 40).complete); assertFalse(StepProgress(0, 0).complete)
        assertEquals("Level 3 · Class 3", PrepPlan.levelTitle(3))
    }

    /** the MCQ ids of every book, from the two bank files the Prep path reads (the main bank and the extra one) */
    private val realIds: Map<String, List<Int>> by lazy {
        val out = LinkedHashMap<String, MutableList<Int>>()
        for (f in listOf("enriched_mcq_bank.json", "prep/extra_bank.json")) {
            for (row in json.parseToJsonElement(asset(f)).jsonArray) {
                val o = row.jsonObject
                out.getOrPut(o["subjectId"]!!.jsonPrimitive.content) { ArrayList() } += o["id"]!!.jsonPrimitive.content.toInt()
            }
        }
        out
    }

    @Test fun every_book_of_every_class_has_mcqs_on_the_phone() {
        val empty = books.filter { realIds[it.id].orEmpty().isEmpty() }.map { it.id }
        assertTrue("books with no MCQs: $empty", empty.isEmpty())
    }

    @Test fun english_mathematics_islamiyat_and_pedagogy_have_mcqs_at_every_level_and_every_step_has_them_from_class_4_to_10() {
        val pst = test("pst")
        for (level in 1..12) {
            val s = PrepPlan.levelSets(pst, level, books, realIds)
            for (code in listOf("en", "ma", "is", "pe")) assertTrue("level $level $code", s.getValue(code).isNotEmpty())
            assertEquals("pedagogy level $level", 80, s.getValue("pe").size)
        }
        for (level in 4..10) {
            val s = PrepPlan.levelSets(pst, level, books, realIds)
            for (step in pst.steps) assertTrue("level $level ${step.code}", s.getValue(step.code).isNotEmpty())
        }
    }
}
