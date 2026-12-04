package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.data.remote.CupsDto
import pk.wantuch.spacebook.data.remote.LiveDto
import pk.wantuch.spacebook.data.remote.toDomain
import pk.wantuch.spacebook.domain.model.LivePhase

/** What the phone makes of the server's live answer (app/Domain/Live/Live.php): the phase, the players, and no answer before the reveal. */
class LiveModelsTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test fun aQuestionPhaseHasNoAnswer() {
        val s = json.decodeFromString<LiveDto>(
            """{"ok":true,"code":"ABCD","kind":"duel","status":"question","host":true,"nQ":5,"qMs":12000,"index":2,"remainingMs":8000,"serverNow":1,
            "players":[{"nickname":"StarFalcon42","bot":false,"score":120,"right":1,"answered":true,"me":true,"rank":1},{"nickname":"Practice bot","bot":true,"score":0,"right":0,"answered":false,"me":false,"rank":2}],
            "question":{"q":"Q?","options":["a","b","c","d"],"rtl":false,"urdu":"","subject":"Physics"},"myChoice":null}""",
        ).toDomain()
        assertEquals(LivePhase.QUESTION, s.phase)
        assertNull(s.answer)
        assertEquals("StarFalcon42", s.me?.nickname)
        assertTrue(s.rival!!.bot)
        assertTrue(s.isDuel)
        assertEquals(4, s.question!!.options.size)
    }

    @Test fun unknownPhaseFallsBackToWaiting() {
        assertEquals(LivePhase.WAITING, LivePhase.of("something-new"))
        assertEquals(LivePhase.REVEAL, LivePhase.of("reveal"))
    }

    @Test fun leagueCupsShowLevelPerksAndLockedSubjects() {
        val c = json.decodeFromString<CupsDto>(
            """{"ok":true,"class":9,"level":{"name":"Board","questions":15,"seconds":12,"speedBonus":150},"perks":{"detail":false,"subjectCups":false,"tips":false,"prep":false,"plan":"free"},
            "class_cup":{"ok":true,"class":9,"participants":3,"top":[],"played":false,"code":"","myRank":0,"myPoints":0},
            "subjects":[{"id":"cls9-bio","name":"Biology","questions":296,"open":false,"played":false,"participants":0}]}""",
        ).toDomain()
        assertEquals(15, c.level.questions)
        assertTrue(!c.perks.paid)
        assertEquals("Free", c.perks.planLabel)
        assertTrue(!c.subjects[0].open)
        assertEquals(3, c.classCup.participants)
    }
}
