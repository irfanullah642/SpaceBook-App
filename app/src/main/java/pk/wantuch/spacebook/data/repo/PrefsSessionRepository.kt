package pk.wantuch.spacebook.data.repo

import kotlinx.coroutines.flow.first
import pk.wantuch.spacebook.data.Prefs
import pk.wantuch.spacebook.domain.repository.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

/** [SessionRepository] on the app's saved state (Prefs): who is signed in on this phone. */
@Singleton
class PrefsSessionRepository @Inject constructor(private val prefs: Prefs) : SessionRepository {
    override suspend fun currentUserId(): Int? = prefs.state.first().user?.id
}
