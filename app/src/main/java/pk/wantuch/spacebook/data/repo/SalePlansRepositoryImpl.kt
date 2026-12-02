package pk.wantuch.spacebook.data.repo

import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.SalePlansDto
import pk.wantuch.spacebook.domain.repository.SalePlansRepository
import javax.inject.Inject

/** [SalePlansRepository] on the site's API. */
class SalePlansRepositoryImpl @Inject constructor(private val api: ApiService, private val json: Json) : SalePlansRepository {
    override suspend fun load(): ApiResult<SalePlansDto> = apiCall(json) { api.salePlans() }
}
