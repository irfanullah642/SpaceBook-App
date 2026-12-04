package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.LiveState

/** Live duels and class rooms. The data layer implements it (data.repo.LiveRepositoryImpl); screens depend on this interface only. */
interface LiveRepository {
    /** a quick duel for [classNo]; the code of the game, or the reason it failed */
    suspend fun duel(classNo: Int): ApiResult<String>
    suspend fun createRoom(classNo: Int, questions: Int): ApiResult<String>
    suspend fun join(code: String): ApiResult<String>
    suspend fun start(code: String): ApiResult<String>
    suspend fun state(code: String): ApiResult<LiveState>
    suspend fun answer(code: String, q: Int, choice: Int): ApiResult<Unit>
}
