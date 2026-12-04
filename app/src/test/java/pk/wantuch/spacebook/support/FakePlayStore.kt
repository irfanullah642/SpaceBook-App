package pk.wantuch.spacebook.support

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.addFreeze
import pk.wantuch.spacebook.domain.model.finishQuiz
import pk.wantuch.spacebook.domain.model.openChest
import pk.wantuch.spacebook.domain.model.openLesson
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.markBadgesSeen
import pk.wantuch.spacebook.domain.model.creditChapters
import pk.wantuch.spacebook.domain.model.completeChallenge
import pk.wantuch.spacebook.domain.model.withGoal
import pk.wantuch.spacebook.domain.repository.PlayStore

/** The play state in memory, for tests of screens and view models that report answers; [day] is the day number the rules use. */
class FakePlayStore(var day: Int = 20_000) : PlayStore {
    private val flow = MutableStateFlow(PlayState())
    override val state: Flow<PlayState> = flow
    val current: PlayState get() = flow.value
    override suspend fun update(change: (PlayState) -> PlayState) { flow.value = change(flow.value) }
    override suspend fun answer(correct: Boolean, subjectId: String) = update { it.recordAnswer(correct, day, subjectId = subjectId) }
    override suspend fun markBadgesSeen() = update { it.markBadgesSeen() }
    override suspend fun creditChapters(keys: List<String>): Int { var r = 0; update { val (s, x) = it.creditChapters(keys, day); r = x; s }; return r }
    override suspend fun dailyChallenge(correct: Boolean, subjectId: String) = update { it.completeChallenge(correct, day, subjectId) }
    override suspend fun finishQuiz(correct: Int, total: Int) = update { it.finishQuiz(correct, total, day) }
    override suspend fun openLesson() = update { it.openLesson(day) }
    override suspend fun openChest(): Int { var r = 0; update { val (s, x) = it.openChest(day); r = x; s }; return r }
    override suspend fun setGoal(answers: Int) = update { it.withGoal(answers) }
    override suspend fun addFreeze() = update { it.addFreeze() }
}
