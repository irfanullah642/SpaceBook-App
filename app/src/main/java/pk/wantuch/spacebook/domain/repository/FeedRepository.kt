package pk.wantuch.spacebook.domain.repository

import kotlinx.serialization.json.JsonObject
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.FeedBlockResponse
import pk.wantuch.spacebook.domain.model.FeedBlocksResponse
import pk.wantuch.spacebook.domain.model.FeedCommentResponse
import pk.wantuch.spacebook.domain.model.FeedCommentsResponse
import pk.wantuch.spacebook.domain.model.FeedCountResponse
import pk.wantuch.spacebook.domain.model.FeedFilter
import pk.wantuch.spacebook.domain.model.FeedLikeResponse
import pk.wantuch.spacebook.domain.model.FeedListResponse
import pk.wantuch.spacebook.domain.model.FeedPostDto
import pk.wantuch.spacebook.domain.model.FeedPostResponse
import pk.wantuch.spacebook.domain.model.OkResponse

/** The News Feed: posts, comments, likes, reports, blocks, and the page kept for offline reading. The data layer implements it (data.repo.FeedRepositoryImpl); screens and use-cases depend on this interface only. */
interface FeedRepository {
    suspend fun list(before: Long, filter: FeedFilter, limit: Int = 20): ApiResult<FeedListResponse>
    suspend fun comments(post: Long, before: Long = 0): ApiResult<FeedCommentsResponse>
    suspend fun create(kind: String, body: String, card: JsonObject?): ApiResult<FeedPostResponse>
    suspend fun share(id: Long, body: String): ApiResult<FeedPostResponse>
    suspend fun like(type: String, id: Long, on: Boolean): ApiResult<FeedLikeResponse>
    suspend fun comment(post: Long, body: String, parent: Long): ApiResult<FeedCommentResponse>
    suspend fun delete(id: Long): ApiResult<OkResponse>
    suspend fun deleteComment(id: Long): ApiResult<FeedCountResponse>
    suspend fun report(type: String, id: Long, reason: String, note: String = ""): ApiResult<FeedCountResponse>
    suspend fun block(type: String, id: Long): ApiResult<FeedBlockResponse>
    suspend fun unblock(blockId: Long): ApiResult<OkResponse>
    suspend fun blocks(): ApiResult<FeedBlocksResponse>
    suspend fun hide(id: Long, on: Boolean = true): ApiResult<OkResponse>
    suspend fun readCache(uid: Int): List<FeedPostDto>
    suspend fun writeCache(uid: Int, posts: List<FeedPostDto>)
    suspend fun clearCache()

    companion object {
        const val PAGE = 20
    }
}
