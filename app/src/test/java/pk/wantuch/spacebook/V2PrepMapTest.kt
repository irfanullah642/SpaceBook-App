package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.LevelStatus
import pk.wantuch.spacebook.domain.model.MapKind
import pk.wantuch.spacebook.domain.model.MapLevel
import pk.wantuch.spacebook.domain.model.NodeState
import pk.wantuch.spacebook.domain.model.PaperLite
import pk.wantuch.spacebook.domain.model.PolicyTest
import pk.wantuch.spacebook.domain.model.PrepBook
import pk.wantuch.spacebook.domain.model.PrepMap
import pk.wantuch.spacebook.domain.model.PrepPlan
import pk.wantuch.spacebook.domain.model.PrepPolicy
import pk.wantuch.spacebook.domain.model.RunKind
import pk.wantuch.spacebook.domain.model.TestRun
import java.io.File

/** The map of a test as the Prep screen draws it: units of round nodes, the level's tail, the Exam room and which node is next. */
class V2PrepMapTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private fun asset(path: String) = File("src/main/assets/$path").readText()
    private val policy: PrepPolicy = json.decodeFromString(asset("prep/policy.json"))
    private val books: List<PrepBook> = json.parseToJsonElement(asset("classtests/index.json")).jsonObject["classes"]!!.jsonObject.flatMap { (c, list) ->
        list.jsonArray.map { b -> val s = b.jsonObject["s"]!!.jsonPrimitive.content; PrepBook(c.toInt(), s, s.removePrefix("cls$c-")) }
    }
    private val ids: Map<String, List<Int>> = books.mapIndexed { i, b -> b.id to (i * 1000 until i * 1000 + 600).toList() }.toMap()
    private val pst: PolicyTest = policy.tests.first { it.key == "pst" }
    private val sets = (1..12).associateWith { PrepPlan.levelSets(pst, it, books, ids) }

    private fun map(
        answered: Map<String, Set<Int>> = emptyMap(), done: Set<String> = emptySet(), papers: Map<Int, PaperLite> = emptyMap(), out: Set<Int> = emptySet(),
    ): List<MapLevel> = PrepMap.build(policy, pst, books, sets, answered, done, papers, out)

    private fun allAnswered() = sets.flatMap { (l, m) -> m.map { (code, set) -> "$l:$code" to set.toSet() } }.toMap()

    @Test fun a_steps_mcqs_are_cut_into_one_to_four_rounds_in_order() {
        assertEquals(0, PrepMap.roundCount(0)); assertEquals(1, PrepMap.roundCount(40)); assertEquals(2, PrepMap.roundCount(80))
        assertEquals(3, PrepMap.roundCount(160)); assertEquals(4, PrepMap.roundCount(200)); assertEquals(4, PrepMap.roundCount(480))
        val set = (1..200).toList()
        val rs = PrepMap.rounds(set)
        assertEquals(listOf(50, 50, 50, 50), rs.map { it.size })
        assertEquals(set, rs.flatten())
        assertEquals(listOf(40, 40), PrepMap.rounds((1..80).toList()).map { it.size })
        assertEquals(listOf(53, 53, 54), PrepMap.rounds((1..160).toList()).map { it.size })
        assertTrue(PrepMap.rounds(emptyList()).isEmpty())
    }

    @Test fun a_level_is_units_of_read_and_practice_nodes_then_words_the_past_paper_and_a_checkpoint() {
        val l5 = map(papers = mapOf(5 to PaperLite("NTS · 2016-11-20", 0, 100)))[4]
        assertEquals("Level 5 · Class 5", l5.title)
        assertEquals(listOf("English · 25%", "Mathematics · 25%", "General Science · 20%", "Social Studies · 10%", "Pedagogy · 10%", "Pakistan Studies · 5%", "Islamic Studies · 5%"), l5.units.map { it.title })
        val english = l5.units.first().nodes
        assertEquals(MapKind.READ, english.first().kind)
        assertEquals("cls5-eng", english.first().book)
        assertEquals(4, english.count { it.kind == MapKind.PRACTICE })
        assertEquals(listOf(MapKind.WORDS, MapKind.PAPER, MapKind.CHECKPOINT), l5.tail.map { it.kind })
        assertEquals("NTS · 2016-11-20", l5.tail[1].hint)
        assertFalse("pedagogy is not class bound: no Read node", l5.units[4].nodes.any { it.kind == MapKind.READ })
    }

    @Test fun a_level_with_no_paper_has_no_paper_node() {
        assertEquals(listOf(MapKind.WORDS, MapKind.CHECKPOINT), map()[0].tail.map { it.kind })
    }

    @Test fun a_new_learner_starts_at_the_first_read_node_of_level_one() {
        val levels = map()
        assertEquals(LevelStatus.CURRENT, levels[0].status)
        assertTrue(levels.drop(1).all { it.status == LevelStatus.FUTURE })
        val first = levels[0].nodes.first()
        assertEquals(NodeState.CURRENT, first.state); assertEquals(MapKind.READ, first.kind)
        assertEquals(1, levels.flatMap { it.nodes }.count { it.state == NodeState.CURRENT })
    }

    @Test fun reading_then_answering_a_round_moves_the_current_node_on() {
        val afterRead = map(done = setOf(PrepMap.readKey(1, "en")))[0].units.first().nodes
        assertEquals(NodeState.DONE, afterRead[0].state); assertEquals(NodeState.CURRENT, afterRead[1].state); assertEquals(NodeState.OPEN, afterRead[2].state)
        val round0 = afterRead[1].set
        val afterRound = map(answered = mapOf("1:en" to round0.toSet()), done = setOf(PrepMap.readKey(1, "en")))[0].units.first().nodes
        assertEquals(NodeState.DONE, afterRound[1].state); assertEquals(NodeState.CURRENT, afterRound[2].state)
        val half = map(answered = mapOf("1:en" to round0.take(round0.size - 1).toSet()), done = setOf(PrepMap.readKey(1, "en")))[0].units.first().nodes
        assertEquals("one MCQ short: the round is not done", NodeState.CURRENT, half[1].state)
    }

    @Test fun a_practice_round_knows_how_much_of_it_is_answered_for_the_ring() {
        val read = setOf(PrepMap.readKey(1, "en"))
        val round0 = map(done = read)[0].units.first().nodes[1].set
        val half = map(answered = mapOf("1:en" to round0.take(round0.size / 2).toSet()), done = read)[0].units.first().nodes[1]
        assertEquals(0.5f, half.progress, 0.03f)
        assertEquals(0f, map(done = read)[0].units.first().nodes[1].progress, 0f)
    }

    @Test fun a_step_with_no_mcqs_at_a_level_is_a_unit_with_no_nodes() {
        val gs = map()[0].units.first { it.title.startsWith("General Science") }
        assertTrue(gs.empty); assertTrue(gs.nodes.isEmpty()); assertTrue(gs.subtitle.contains("No MCQs"))
    }

    @Test fun a_tested_out_level_is_done_and_the_next_level_is_current() {
        val levels = map(out = setOf(1))
        assertEquals(LevelStatus.DONE, levels[0].status); assertEquals("Tested out", levels[0].subtitle)
        assertTrue(levels[0].nodes.all { it.state == NodeState.DONE })
        assertEquals(LevelStatus.CURRENT, levels[1].status)
        assertEquals(100, levels[0].percent)
    }

    @Test fun a_level_is_done_when_every_node_is_and_then_its_checkpoint_needs_no_test() {
        val papers = mapOf(1 to PaperLite("Model 2012", 90, 100))
        val readsAndWords = (1..12).flatMap { l -> pst.steps.map { PrepMap.readKey(l, it.code) } + PrepMap.wordsKey(l) }.toSet()
        val levels = map(answered = allAnswered(), done = readsAndWords, papers = papers)
        assertEquals(LevelStatus.DONE, levels[0].status); assertEquals("Class 1 cleared", levels[0].subtitle)
        assertEquals(NodeState.DONE, levels[0].tail.last().state)
        assertTrue(levels.all { it.status == LevelStatus.DONE || it.level > 1 })
    }

    @Test fun a_past_paper_node_is_done_when_most_of_the_paper_is_answered() {
        val open = map(papers = mapOf(1 to PaperLite("Model 2012", 50, 100)))[0].tail.first { it.kind == MapKind.PAPER }
        val done = map(papers = mapOf(1 to PaperLite("Model 2012", 80, 100)), out = emptySet())[0].tail.first { it.kind == MapKind.PAPER }
        assertFalse(open.state == NodeState.DONE); assertEquals(NodeState.DONE, done.state)
    }

    @Test fun the_exam_room_follows_the_finished_tests_and_is_current_only_when_the_levels_are_done() {
        val none = PrepMap.examRoom(emptyList(), open = false)
        assertEquals(listOf(MapKind.EXAM_PRACTICE, MapKind.EXAM_REAL, MapKind.EXAM_MOCK), none.map { it.kind })
        assertTrue(none.all { it.state == NodeState.OPEN })
        val ready = PrepMap.examRoom(emptyList(), open = true)
        assertEquals(NodeState.CURRENT, ready[0].state); assertEquals(NodeState.OPEN, ready[1].state)
        val runs = listOf(TestRun(RunKind.PAPER_PRACTICE, 7, 3), TestRun(RunKind.REAL_PAPER, 6, 4))
        val some = PrepMap.examRoom(runs, open = true)
        assertEquals(listOf(NodeState.DONE, NodeState.DONE, NodeState.CURRENT), some.map { it.state })
        val mock = PrepMap.examRoom(runs + TestRun(RunKind.REAL_PAPER, 28, 12), open = true)
        assertTrue(mock.all { it.state == NodeState.DONE })
        assertEquals(160, PrepMap.maxXp(10))
    }
}
