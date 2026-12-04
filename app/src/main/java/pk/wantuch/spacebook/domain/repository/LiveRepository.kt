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
    suspend fun cup(classNo: Int): ApiResult<pk.wantuch.spacebook.domain.model.CupInfo>
    /** this week's cup of the class: the code of the learner's run (the same run again if it was started) */
    suspend fun playCup(classNo: Int, subject: String? = null): ApiResult<String>
    /** the League screen of a class: level, what the plan gives, the class cup and the subject cups */
    suspend fun cups(classNo: Int): ApiResult<pk.wantuch.spacebook.domain.model.LeagueCups>
    /** three questions of a subject cup that the plan does not open yet */
    suspend fun preview(classNo: Int, subject: String): ApiResult<List<pk.wantuch.spacebook.domain.model.PreviewQuestion>>
    suspend fun trophies(): ApiResult<List<pk.wantuch.spacebook.domain.model.Trophy>>
    suspend fun answer(code: String, q: Int, choice: Int): ApiResult<Unit>
}
