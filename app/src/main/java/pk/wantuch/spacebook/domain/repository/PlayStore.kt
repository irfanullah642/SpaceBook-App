package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.Flow
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.finishQuiz
import pk.wantuch.spacebook.domain.model.openChest
import pk.wantuch.spacebook.domain.model.openLesson

/** The quiz / reels game state (XP, streaks, badges, chests). The data layer implements it (data.play.PlayStoreImpl); screens and use-cases depend on this interface only. */
interface PlayStore {
    val state: Flow<PlayState>
    suspend fun update(change: (PlayState) -> PlayState)
    suspend fun answer(correct: Boolean)
    suspend fun finishQuiz(correct: Int, total: Int)
    suspend fun openLesson()
    suspend fun openChest(): Int
    /** the learner's daily goal in answers (5, 10 or 20) */
    suspend fun setGoal(answers: Int)
    suspend fun addFreeze()
}
