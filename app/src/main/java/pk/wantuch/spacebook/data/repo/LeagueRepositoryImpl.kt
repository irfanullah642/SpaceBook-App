package pk.wantuch.spacebook.data.repo

import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.data.remote.toDomain
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.LeagueStanding
import pk.wantuch.spacebook.domain.repository.LeagueRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeagueRepositoryImpl @Inject constructor(private val api: ApiService, private val json: Json) : LeagueRepository {
    override suspend fun standing(): LeagueStanding? {
        val r = apiCall(json) { api.league() }
        return (r as? ApiResult.Success)?.value?.takeIf { it.ok }?.toDomain()
    }
}
