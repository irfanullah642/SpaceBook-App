package pk.wantuch.spacebook.data.repo

import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.LiveBody
import pk.wantuch.spacebook.data.remote.LiveDto
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.data.remote.toDomain
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.LiveState
import pk.wantuch.spacebook.domain.repository.LiveRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveRepositoryImpl @Inject constructor(private val api: ApiService, private val json: Json) : LiveRepository {
    private suspend fun call(body: LiveBody): ApiResult<LiveDto> = apiCall(json) { api.live(body) }

    private fun <T> ApiResult<LiveDto>.map(f: (LiveDto) -> T): ApiResult<T> = when (this) {
        is ApiResult.Success -> if (value.ok) ApiResult.Success(f(value)) else ApiResult.Failure(value.error ?: "Something went wrong.")
        is ApiResult.Failure -> ApiResult.Failure(message, code, offline)
    }

    override suspend fun duel(classNo: Int) = call(LiveBody("duel", `class` = classNo)).map { it.code }
    override suspend fun createRoom(classNo: Int, questions: Int) = call(LiveBody("room", `class` = classNo, n = questions)).map { it.code }
    override suspend fun join(code: String) = call(LiveBody("join", code = code)).map { it.code }
    override suspend fun start(code: String) = call(LiveBody("start", code = code)).map { it.code }
    override suspend fun state(code: String): ApiResult<LiveState> = call(LiveBody("state", code = code)).map { it.toDomain() }
    override suspend fun cup(classNo: Int): ApiResult<pk.wantuch.spacebook.domain.model.CupInfo> = when (val r = apiCall(json) { api.liveCup(LiveBody("cup", `class` = classNo)) }) {
        is ApiResult.Success -> if (r.value.ok) ApiResult.Success(r.value.toDomain()) else ApiResult.Failure(r.value.error ?: "Something went wrong.")
        is ApiResult.Failure -> r
    }
    override suspend fun playCup(classNo: Int, subject: String?) = call(LiveBody("cupplay", `class` = classNo, subject = subject)).map { it.code }
    override suspend fun cups(classNo: Int): ApiResult<pk.wantuch.spacebook.domain.model.LeagueCups> = when (val r = apiCall(json) { api.liveCups(LiveBody("cups", `class` = classNo)) }) {
        is ApiResult.Success -> if (r.value.ok) ApiResult.Success(r.value.toDomain()) else ApiResult.Failure(r.value.error ?: "Something went wrong.")
        is ApiResult.Failure -> r
    }
    override suspend fun preview(classNo: Int, subject: String): ApiResult<List<pk.wantuch.spacebook.domain.model.PreviewQuestion>> = when (val r = apiCall(json) { api.livePreview(LiveBody("preview", `class` = classNo, subject = subject)) }) {
        is ApiResult.Success -> if (r.value.ok) ApiResult.Success(r.value.questions.map { pk.wantuch.spacebook.domain.model.PreviewQuestion(it.q, it.options, it.answer, it.rtl, it.urdu) }) else ApiResult.Failure(r.value.error ?: "Something went wrong.")
        is ApiResult.Failure -> r
    }
    override suspend fun trophies(): ApiResult<List<pk.wantuch.spacebook.domain.model.Trophy>> = when (val r = apiCall(json) { api.liveTrophies(LiveBody("trophies")) }) {
        is ApiResult.Success -> ApiResult.Success(r.value.trophies.map { pk.wantuch.spacebook.domain.model.Trophy(it.week, it.classNo, it.rank, it.points) })
        is ApiResult.Failure -> r
    }
    override suspend fun answer(code: String, q: Int, choice: Int) = call(LiveBody("answer", code = code, q = q, choice = choice)).map { }
}
