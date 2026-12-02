package pk.wantuch.spacebook

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.data.play.PlayProgressPull
import pk.wantuch.spacebook.data.play.PlayProgressPush
import pk.wantuch.spacebook.data.play.PlayProgressPush.Account
import pk.wantuch.spacebook.data.remote.ItemDto
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.SyncRepository
import pk.wantuch.spacebook.support.FakePlayStore
import java.lang.reflect.Proxy

/** The learner's progress and the sync: what is sent, what is taken in, and what is left alone. */
class PlayProgressSyncTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false; encodeDefaults = true }

    private class Recorder : SyncRepository {
        val sent = mutableListOf<Pair<String, JsonObject>>()
        override suspend fun emit(type: String, payload: JsonObject) { sent += type to payload }
        override suspend fun rewardStep(key: String, title: String, total: Int, step: Int) = Unit
        override suspend fun flush() = true
        override suspend fun pull() = Unit
        override fun pendingCount(userId: Int): Flow<Int> = throw UnsupportedOperationException()
        override fun scheduleSync() = Unit
    }

    /** push() never reads the preferences: a stand-in that fails if it is touched */
    private val noPrefs = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PreferencesRepository::class.java)) { _, m, _ -> error("prefs touched: ${m.name}") } as PreferencesRepository

    private fun pusher(play: FakePlayStore, rec: Recorder) = PlayProgressPush(play, noPrefs, rec, json)
    private val signedIn = Account(uid = 7, device = true, syncOn = true)
    private val state = PlayState(xp = 120, streak = 3, bestStreak = 3, lastActiveDay = 20_000, totalAnswered = 40, totalCorrect = 30, owner = 7)

    @Test fun the_payload_is_exactly_what_the_server_accepts() {
        val v = pusher(FakePlayStore(), Recorder()).payload(state)
        // the field list of the server's check (app/Domain/Sync/Items.php, kind "play"); the phone-only owner is not among them
        val server = setOf("xp", "streak", "bestStreak", "lastActiveDay", "countDay", "answeredToday", "correctToday", "lessonDay", "chestDay", "bonusDay",
            "totalAnswered", "totalCorrect", "quizzes", "chests", "freezes", "freezesUsed", "dailyGoal")
        assertEquals(server, v.keys)
        assertEquals(120, v.getValue("xp").jsonPrimitive.int)
    }

    @Test fun a_signed_in_phone_with_its_own_progress_sends_one_item_put() = runBlocking {
        val rec = Recorder()
        pusher(FakePlayStore(), rec).push(state, signedIn)
        assertEquals(1, rec.sent.size)
        val (type, p) = rec.sent.single()
        assertEquals("item.put", type)
        assertEquals("play", p.getValue("kind").jsonPrimitive.content)
        assertEquals("state", p.getValue("key").jsonPrimitive.content)
        assertTrue(p.getValue("at").jsonPrimitive.content.toLong() > 0)
        assertEquals(30, p.getValue("value").jsonObject.getValue("totalCorrect").jsonPrimitive.int)
    }

    @Test fun the_same_progress_is_not_sent_twice_but_a_change_is() = runBlocking {
        val rec = Recorder()
        val push = pusher(FakePlayStore(), rec)
        push.push(state, signedIn)
        push.push(state, signedIn)
        assertEquals(1, rec.sent.size)
        push.push(state.copy(xp = 130), signedIn)
        assertEquals(2, rec.sent.size)
    }

    @Test fun nothing_is_sent_without_an_account_a_device_or_the_owners_switch() = runBlocking {
        val rec = Recorder()
        val push = pusher(FakePlayStore(), rec)
        push.push(state, Account(uid = null, device = false, syncOn = true))
        push.push(state, Account(uid = 7, device = false, syncOn = true))
        push.push(state, Account(uid = 7, device = true, syncOn = false))
        assertTrue(rec.sent.isEmpty())
    }

    @Test fun a_guests_progress_is_given_to_the_account_first_and_sent_on_the_next_round() = runBlocking {
        val rec = Recorder()
        val play = FakePlayStore().also { it.update { _ -> state.copy(owner = 0) } }
        val push = pusher(play, rec)
        push.push(play.current, signedIn)
        assertTrue(rec.sent.isEmpty())
        assertEquals(7, play.current.owner)
        push.push(play.current, signedIn)
        assertEquals(1, rec.sent.size)
    }

    @Test fun progress_of_another_account_is_not_sent_under_this_one() = runBlocking {
        val rec = Recorder()
        pusher(FakePlayStore(), rec).push(state.copy(owner = 3), signedIn)
        assertTrue(rec.sent.isEmpty())
    }

    private fun item(kind: String, key: String, at: Long, value: JsonObject) = ItemDto(kind, key, value, at)
    private fun remoteJson(xp: Int, goal: Int = 20) = buildJsonObject {
        put("xp", xp); put("streak", 6); put("bestStreak", 6); put("lastActiveDay", 20_005); put("totalAnswered", 200); put("totalCorrect", 150); put("dailyGoal", goal)
    }

    @Test fun pulling_merges_the_accounts_progress_into_the_phone() = runBlocking {
        val play = FakePlayStore().also { it.update { _ -> state.copy(owner = 0) } }
        PlayProgressPull(play, json).onPulled(7, listOf(item("play", "state", 5, remoteJson(xp = 500))))
        val s = play.current
        assertEquals(500, s.xp)
        assertEquals(7, s.owner)
        assertEquals(6, s.streak)
        assertEquals(20, s.dailyGoal)
    }

    @Test fun pulling_ignores_other_kinds_bad_values_and_a_missing_account() = runBlocking {
        val play = FakePlayStore().also { it.update { _ -> state } }
        val pull = PlayProgressPull(play, json)
        pull.onPulled(7, listOf(item("bm", "state", 5, remoteJson(900)), item("play", "other", 5, remoteJson(900))))
        pull.onPulled(7, listOf(item("play", "state", 5, buildJsonObject { put("xp", JsonPrimitive("many")) })))
        pull.onPulled(0, listOf(item("play", "state", 5, remoteJson(900))))
        assertEquals(state, play.current)
    }

    @Test fun the_newest_copy_is_taken_when_a_pull_holds_two() = runBlocking {
        val play = FakePlayStore()
        PlayProgressPull(play, json).onPulled(7, listOf(item("play", "state", 10, remoteJson(xp = 100)), item("play", "state", 99, remoteJson(xp = 700)), item("play", "state", 50, remoteJson(xp = 300))))
        assertEquals(700, play.current.xp)
    }
}
