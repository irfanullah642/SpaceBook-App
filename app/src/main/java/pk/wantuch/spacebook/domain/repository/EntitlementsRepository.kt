package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.Flow
import pk.wantuch.spacebook.domain.model.Entitlements

/** What the student may use (plans, free allowance). With no answer yet it is the free tier: Chapter 1 and the free allowance. */
interface EntitlementsRepository {
    /** The last answer kept on this phone, again with every new one. */
    val current: Flow<Entitlements>

    /** Ask the server again (a failed call keeps the last answer). */
    suspend fun refresh()
}
