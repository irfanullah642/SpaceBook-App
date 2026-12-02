package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.LeagueStanding

/** The weekly league. The data layer implements it (data.repo.LeagueRepositoryImpl); screens depend on this interface only. */
interface LeagueRepository {
    /** this week's group of the signed-in learner, or null when it could not be read (offline, signed out, the server said no) */
    suspend fun standing(): LeagueStanding?
}
