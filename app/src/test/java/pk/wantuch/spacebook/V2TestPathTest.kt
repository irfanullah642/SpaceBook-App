package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.NodeState
import pk.wantuch.spacebook.domain.model.RunKind
import pk.wantuch.spacebook.domain.model.TestPath
import pk.wantuch.spacebook.domain.model.TestRun
import pk.wantuch.spacebook.domain.model.resultCheer
import pk.wantuch.spacebook.domain.model.runKindOf

/** The path of a test (PST, CT ...) and the words that close a finished test. */
class V2TestPathTest {
    private fun states(runs: List<TestRun>) = TestPath.of(runs).map { it.state }

    @Test fun modes_saved_by_the_tests_screen_map_to_kinds() {
        assertEquals(RunKind.REAL_PAPER, runKindOf("Real past paper test"))
        assertEquals(RunKind.PAPER_PRACTICE, runKindOf("Past paper practice"))
        assertEquals(RunKind.CLASS_TEST, runKindOf("Class Wise test · Class 8 · English"))
        assertEquals(RunKind.SUBJECT_TEST, runKindOf("Subject Wise test"))
        assertEquals(RunKind.SUBJECT_TEST, runKindOf("Subject, class to class"))
        assertEquals(RunKind.OTHER, runKindOf("Word Bank"))
    }

    @Test fun a_new_learner_starts_at_the_first_step_and_nothing_is_locked() {
        assertEquals(listOf(NodeState.CURRENT, NodeState.OPEN, NodeState.OPEN, NodeState.OPEN), states(emptyList()))
    }

    @Test fun a_step_needs_enough_answers_to_count() {
        assertEquals(NodeState.CURRENT, states(listOf(TestRun(RunKind.CLASS_TEST, 3, 2))).first())
        assertEquals(NodeState.DONE, states(listOf(TestRun(RunKind.SUBJECT_TEST, 8, 2))).first())
    }

    @Test fun the_current_step_moves_on_and_the_last_needs_a_good_score() {
        val learn = TestRun(RunKind.CLASS_TEST, 9, 1)
        val practice = TestRun(RunKind.PAPER_PRACTICE, 6, 4)
        assertEquals(listOf(NodeState.DONE, NodeState.DONE, NodeState.CURRENT, NodeState.OPEN), states(listOf(learn, practice)))
        val weakReal = TestRun(RunKind.REAL_PAPER, 5, 5)
        assertEquals(listOf(NodeState.DONE, NodeState.DONE, NodeState.DONE, NodeState.CURRENT), states(listOf(learn, practice, weakReal)))
        val goodReal = TestRun(RunKind.REAL_PAPER, 8, 2)
        val all = TestPath.of(listOf(learn, practice, weakReal, goodReal))
        assertTrue(all.all { it.state == NodeState.DONE })
        assertEquals(4, TestPath.doneCount(all))
    }

    @Test fun a_finish_reports_the_steps_it_completed() {
        val before = listOf(TestRun(RunKind.CLASS_TEST, 9, 1))
        val after = before + TestRun(RunKind.PAPER_PRACTICE, 7, 3)
        assertEquals(listOf("practice"), TestPath.newlyDone(before, after).map { it.key })
        assertTrue(TestPath.newlyDone(after, after).isEmpty())
        val real = after + TestRun(RunKind.REAL_PAPER, 9, 1)
        assertEquals(listOf("real", "ready"), TestPath.newlyDone(after, real).map { it.key })
    }

    @Test fun the_closing_line_is_kind_to_a_low_score() {
        assertEquals("Outstanding! 90% right.", resultCheer(9, 1))
        assertEquals("Well done! 70% right.", resultCheer(7, 3))
        assertTrue(resultCheer(5, 5).startsWith("Good effort"))
        assertTrue(resultCheer(1, 9).contains("lesson"))
        assertTrue(resultCheer(0, 0).contains("streak"))
    }
}
