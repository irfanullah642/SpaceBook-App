package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pk.wantuch.spacebook.domain.model.LeagueMember
import pk.wantuch.spacebook.domain.model.LeagueMove
import pk.wantuch.spacebook.domain.model.LeagueStanding

class LeagueMoveTest {
    private fun standing(week: Int, vararg order: String, me: String) = LeagueStanding(
        week, "", 0, "Bronze", order.indexOf(me) + 1, order.size, 0, 0, order.mapIndexed { i, n -> LeagueMember(i + 1, n, 100 - i, n == me) },
    )

    @Test fun climbingNamesWhoWasPassed() {
        val m = LeagueMove.between(listOf("A", "B", "Me", "C"), 1, standing(1, "Me", "A", "B", "C", me = "Me"))!!
        assertEquals(2, m.places)
        assertEquals(listOf("A", "B"), m.passed)
        assertEquals(emptyList<String>(), m.passedBy)
    }

    @Test fun fallingNamesWhoPassedMe() {
        val m = LeagueMove.between(listOf("Me", "A", "B"), 1, standing(1, "A", "B", "Me", me = "Me"))!!
        assertEquals(-2, m.places)
        assertEquals(listOf("A", "B"), m.passedBy)
    }

    @Test fun anotherWeekOrNoBaselineGivesNothing() {
        assertNull(LeagueMove.between(listOf("Me"), 1, standing(2, "Me", me = "Me")))
        assertNull(LeagueMove.between(listOf("A"), 1, standing(1, "A", "Me", me = "Me")))
    }

    @Test fun nothingChangedIsNotAMove() {
        assertEquals(false, LeagueMove.between(listOf("A", "Me"), 1, standing(1, "A", "Me", me = "Me"))!!.any)
    }
}
