package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

/** Sending what happened on this phone to the server and bringing back what changed there. The data layer implements it (data.repo.SyncRepositoryImpl); screens and use-cases depend on this interface only. */
interface SyncRepository {
    suspend fun emit(type: String, payload: JsonObject)
    suspend fun rewardStep(key: String, title: String, total: Int, step: Int)
    suspend fun flush(): Boolean
    suspend fun pull()
    fun pendingCount(userId: Int): Flow<Int>
    fun scheduleSync()
}
