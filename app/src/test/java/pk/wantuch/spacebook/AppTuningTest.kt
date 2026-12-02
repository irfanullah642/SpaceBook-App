package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.data.config.AppTuningDto
import pk.wantuch.spacebook.domain.model.ANSWER_XP_CAP
import pk.wantuch.spacebook.domain.model.AppTuning
import pk.wantuch.spacebook.domain.model.GOAL_CHOICES
import pk.wantuch.spacebook.domain.model.GOAL_REGULAR
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.UpdateInfo
import pk.wantuch.spacebook.domain.model.XP_CORRECT
import pk.wantuch.spacebook.domain.model.recordAnswer

/** The numbers the server may tune: what the app does with a good answer, a bad one, and none at all. */
class AppTuningTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

    @Test fun without_an_answer_the_apps_own_numbers_are_used() {
        val t = AppTuning()
        assertEquals(ANSWER_XP_CAP, t.answerXpCap)
        assertEquals(GOAL_REGULAR, t.defaultGoal)
        assertEquals(GOAL_CHOICES, t.goalChoices)
        assertEquals(1, t.maxRemindersPerDay)
        assertFalse(t.feature("league"))
        assertTrue(t.feature("league", default = true))
        assertEquals(UpdateInfo.State.UP_TO_DATE, t.update.stateFor(7))
    }

    @Test fun every_number_is_clamped_like_the_server_does() {
        val t = AppTuning.of(answerXpCap = 99_999, defaultGoal = 7, goalChoices = listOf(20, 3, 5, 5), maxRemindersPerDay = -4,
            features = mapOf("league" to true, "bad name!" to true, "9lives" to false, "readiness" to false), latestCode = -5, minCode = 12)
        assertEquals(500, t.answerXpCap)
        assertEquals(listOf(5, 20), t.goalChoices)
        assertEquals(5, t.defaultGoal)                     // 7 is not a choice: the first choice
        assertEquals(0, t.maxRemindersPerDay)
        assertEquals(mapOf("league" to true, "readiness" to false), t.features)
        assertEquals(UpdateInfo(0, 12), t.update)
        assertEquals(20, AppTuning.of(1, null, null, 9, null, null, null).answerXpCap)   // too small a cap is raised
        assertEquals(3, AppTuning.of(null, null, null, 9, null, null, null).maxRemindersPerDay)
        assertEquals(GOAL_CHOICES, AppTuning.of(null, null, listOf(1, 2, 3), null, null, null, null).goalChoices)   // no real choice: all of them
    }

    @Test fun the_update_state_follows_the_two_version_codes() {
        val u = UpdateInfo(latestCode = 10, minCode = 8)
        assertEquals(UpdateInfo.State.REQUIRED, u.stateFor(7))
        assertEquals(UpdateInfo.State.AVAILABLE, u.stateFor(8))
        assertEquals(UpdateInfo.State.AVAILABLE, u.stateFor(9))
        assertEquals(UpdateInfo.State.UP_TO_DATE, u.stateFor(10))
        assertEquals(UpdateInfo.State.UP_TO_DATE, u.stateFor(11))
        assertEquals(UpdateInfo.State.UP_TO_DATE, UpdateInfo(0, 0).stateFor(1))          // not set: nothing to say
    }

    @Test fun the_servers_answer_is_read_with_features_as_an_object() {
        val raw = """{"ok":true,"answerXpCap":60,"defaultGoal":5,"goalChoices":[5,10],"maxRemindersPerDay":2,
            "features":{"league":true,"readiness":false},"update":{"latestCode":12,"minCode":9},"extra":"ignored"}"""
        val t = json.decodeFromString(AppTuningDto.serializer(), raw).toDomain()
        assertEquals(60, t.answerXpCap)
        assertEquals(5, t.defaultGoal)
        assertEquals(listOf(5, 10), t.goalChoices)
        assertEquals(2, t.maxRemindersPerDay)
        assertTrue(t.feature("league"))
        assertFalse(t.feature("readiness", default = true))
        assertEquals(UpdateInfo(12, 9), t.update)
    }

    @Test fun an_empty_features_list_from_php_or_a_missing_one_does_not_break_the_reading() {
        val asList = json.decodeFromString(AppTuningDto.serializer(), """{"ok":true,"features":[]}""").toDomain()
        val missing = json.decodeFromString(AppTuningDto.serializer(), """{"ok":true}""").toDomain()
        assertTrue(asList.features.isEmpty())
        assertEquals(AppTuning(), missing)
    }

    @Test fun a_non_boolean_feature_is_ignored_and_a_failed_answer_is_not_ok() {
        val t = json.decodeFromString(AppTuningDto.serializer(), """{"ok":true,"features":{"league":"yes","wordOfDay":true}}""").toDomain()
        assertEquals(mapOf("wordOfDay" to true), t.features)
        assertFalse(json.decodeFromString(AppTuningDto.serializer(), """{"error":"x"}""").ok)
    }

    @Test fun the_xp_cap_of_the_server_decides_how_many_answers_pay() {
        val d = 20_000
        val capped = (1..30).fold(PlayState()) { s, _ -> s.recordAnswer(true, d, xpCap = 20) }
        assertEquals(20 * XP_CORRECT, capped.xp)
        assertEquals(30, capped.answeredAt(d))
        val normal = (1..30).fold(PlayState()) { s, _ -> s.recordAnswer(true, d) }
        assertEquals(30 * XP_CORRECT, normal.xp)                                         // the built-in cap (100) is not reached
    }
}
