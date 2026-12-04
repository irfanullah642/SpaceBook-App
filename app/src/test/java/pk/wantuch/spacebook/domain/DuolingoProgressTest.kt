package pk.wantuch.spacebook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.Badge
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.SubjectStat
import pk.wantuch.spacebook.domain.model.completeChallenge
import pk.wantuch.spacebook.domain.model.creditChapters
import pk.wantuch.spacebook.domain.model.crownsOf
import pk.wantuch.spacebook.domain.model.markBadgesSeen
import pk.wantuch.spacebook.domain.model.mergeWith
import pk.wantuch.spacebook.domain.model.recordAnswer

class DuolingoProgressTest {
    private val d = 20000

    @Test fun crownsGrowWithCorrectAnswers() {
        assertEquals(0, crownsOf(SubjectStat(5, 5)))
        assertEquals(1, crownsOf(SubjectStat(10, 10)))
        assertEquals(5, crownsOf(SubjectStat(200, 200)))
    }

    @Test fun lowAccuracyCapsCrowns() {
        assertTrue(crownsOf(SubjectStat(400, 210)) <= 2)
    }

    @Test fun answersFillSubjectStatsAndDayLog() {
        val s = PlayState().recordAnswer(true, d, subjectId = "math").recordAnswer(false, d, subjectId = "math")
        assertEquals(SubjectStat(2, 1), s.subjectStats["math"])
        assertEquals(2, s.days.single { it.day == d }.answered)
    }

    @Test fun chapterXpIsCappedPerDayButAllAreRemembered() {
        val keys = (1..10).map { "s:$it" }
        val (s, paid) = PlayState().creditChapters(keys, d)
        assertEquals(3 * pk.wantuch.spacebook.domain.model.XP_CHAPTER, paid)
        assertEquals(10, s.readChapters.size)
        assertEquals(0, s.creditChapters(keys, d).second)
    }

    @Test fun challengeCountsOncePerDay() {
        val a = PlayState().completeChallenge(true, d, "x")
        val b = a.completeChallenge(true, d, "x")
        assertEquals(a, b)
        assertTrue(a.challengeDone(d))
    }

    @Test fun badgesSeenClearsNewBadges() {
        val s = PlayState().recordAnswer(true, d)
        assertTrue(Badge.FirstAnswer in s.newBadges)
        assertTrue(s.markBadgesSeen().newBadges.isEmpty())
    }

    @Test fun mergeKeepsTheLargerCounts() {
        val a = PlayState().recordAnswer(true, d, subjectId = "m")
        val b = a.recordAnswer(true, d, subjectId = "m").recordAnswer(true, d + 1, subjectId = "e")
        val m = a.mergeWith(b)
        assertEquals(2, m.subjectStats["m"]?.answered)
        assertEquals(1, m.subjectStats["e"]?.answered)
        assertEquals(2, m.days.size)
    }
}
