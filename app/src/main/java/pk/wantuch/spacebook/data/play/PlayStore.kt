package pk.wantuch.spacebook.data.play

import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.finishQuiz
import pk.wantuch.spacebook.domain.model.openChest
import pk.wantuch.spacebook.domain.model.openLesson
import pk.wantuch.spacebook.domain.model.addFreeze
import pk.wantuch.spacebook.domain.model.withGoal
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.markBadgesSeen
import pk.wantuch.spacebook.domain.model.completeChallenge
import pk.wantuch.spacebook.domain.model.creditChapters
import pk.wantuch.spacebook.domain.model.todayNumber
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playDataStore by preferencesDataStore(name = "play")

/** Keeps [PlayState] on this phone (no account needed, nothing is sent anywhere). */
@Singleton
class PlayStoreImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
    private val tuning: pk.wantuch.spacebook.domain.repository.AppTuningSource,
) : pk.wantuch.spacebook.domain.repository.PlayStore {
    private val key = stringPreferencesKey("state")

    override val state: Flow<PlayState> = context.playDataStore.data.map { p ->
        p[key]?.let { runCatching { json.decodeFromString<PlayState>(it) }.getOrNull() } ?: PlayState()
    }

    override suspend fun update(change: (PlayState) -> PlayState) {
        context.playDataStore.edit { p ->
            val now = p[key]?.let { runCatching { json.decodeFromString<PlayState>(it) }.getOrNull() } ?: PlayState()
            p[key] = json.encodeToString(change(now))
        }
    }

    override suspend fun answer(correct: Boolean, subjectId: String) = update { it.recordAnswer(correct, todayNumber(), tuning.current.answerXpCap, subjectId) }
    override suspend fun markBadgesSeen() = update { it.markBadgesSeen() }
    override suspend fun dailyChallenge(correct: Boolean, subjectId: String) = update { it.completeChallenge(correct, todayNumber(), subjectId, tuning.current.answerXpCap) }
    override suspend fun creditChapters(keys: List<String>): Int {
        var paid = 0
        update { val (s, p) = it.creditChapters(keys, todayNumber()); paid = p; s }
        return paid
    }
    override suspend fun finishQuiz(correct: Int, total: Int) = update { it.finishQuiz(correct, total, todayNumber()) }
    override suspend fun openLesson() = update { it.openLesson(todayNumber()) }
    override suspend fun setGoal(answers: Int) = update { it.withGoal(answers) }
    override suspend fun addFreeze() = update { it.addFreeze() }

    /** @return the XP the chest held (0 when it was already open today) */
    override suspend fun openChest(): Int {
        var reward = 0
        update { val (s, r) = it.openChest(todayNumber()); reward = r; s }
        return reward
    }
}
