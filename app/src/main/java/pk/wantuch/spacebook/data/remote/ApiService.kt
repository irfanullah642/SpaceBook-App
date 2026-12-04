package pk.wantuch.spacebook.data.remote

import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.domain.model.FeedBlockBody
import pk.wantuch.spacebook.domain.model.FeedBlockResponse
import pk.wantuch.spacebook.domain.model.FeedBlocksResponse
import pk.wantuch.spacebook.domain.model.FeedCommentBody
import pk.wantuch.spacebook.domain.model.FeedCommentResponse
import pk.wantuch.spacebook.domain.model.FeedCommentsResponse
import pk.wantuch.spacebook.domain.model.FeedCountResponse
import pk.wantuch.spacebook.domain.model.FeedCreateBody
import pk.wantuch.spacebook.domain.model.FeedIdBody
import pk.wantuch.spacebook.domain.model.FeedLikeBody
import pk.wantuch.spacebook.domain.model.FeedLikeResponse
import pk.wantuch.spacebook.domain.model.FeedListResponse
import pk.wantuch.spacebook.domain.model.FeedPostResponse
import pk.wantuch.spacebook.domain.model.FeedReportBody
import pk.wantuch.spacebook.domain.model.FeedShareBody
import pk.wantuch.spacebook.domain.model.OkResponse
import pk.wantuch.spacebook.domain.model.SalePlansDto
import pk.wantuch.spacebook.domain.model.SendOtpResponse
import pk.wantuch.spacebook.domain.model.SolveBody
import pk.wantuch.spacebook.domain.model.SolveDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

// The PHP API of the website (api/*.php). Relative to the site address; see SiteInterceptor.
interface ApiService {
    /** "How to solve" on Tests Preps: the worked steps of one MCQ (kept on the server per question; see SolveModels.kt) */
    @POST("api/ask.php?action=solve")
    suspend fun solve(@Body body: SolveBody): Response<SolveDto>

    @POST("api/auth.php?action=register")
    suspend fun register(@Body body: RegisterBody): Response<AuthResponse>

    @POST("api/auth.php?action=verify_email_send")
    suspend fun verifyEmailSend(@Body body: VerifyEmailBody): Response<SendOtpResponse>

    @POST("api/auth.php?action=verify_email_confirm")
    suspend fun verifyEmailConfirm(@Body body: VerifyEmailBody): Response<OkResponse>

    @POST("api/auth.php?action=send_otp")
    suspend fun sendOtp(@Body body: SendOtpBody): Response<SendOtpResponse>

    @POST("api/auth.php?action=reset_password")
    suspend fun resetPassword(@Body body: ResetPasswordBody): Response<AuthResponse>

    @POST("api/billing.php?action=ping")
    suspend fun ping(@Body body: PingBody): Response<OkResponse>

    @POST("api/billing.php?action=consume")
    suspend fun consume(@Body body: ConsumeBody): Response<ConsumeResponse>

    @POST("api/auth.php?action=social_login")
    suspend fun socialLogin(@Body body: SocialLoginBody): Response<AuthResponse>

    @POST("api/auth.php?action=login")
    suspend fun login(@Body body: LoginBody): Response<AuthResponse>

    @POST("api/auth.php?action=logout")
    suspend fun logout(@Body body: EmptyBody): Response<OkResponse>

    @GET("api/auth.php?action=me")
    suspend fun me(): Response<AuthResponse>

    // Moving the account to this phone by an email code, and "My devices" (access/DeviceSwap.kt; server: app/Domain/Identity/DeviceSwap.php)
    @POST("api/auth.php?action=device_swap_send")
    suspend fun deviceSwapSend(@Body body: pk.wantuch.spacebook.access.SwapSendBody): Response<pk.wantuch.spacebook.access.SwapReply>

    @POST("api/auth.php?action=device_swap_confirm")
    suspend fun deviceSwapConfirm(@Body body: pk.wantuch.spacebook.access.SwapConfirmBody): Response<pk.wantuch.spacebook.access.SwapReply>

    @POST("api/auth.php?action=device_swap_review")
    suspend fun deviceSwapReview(@Body body: pk.wantuch.spacebook.access.SwapReviewBody): Response<pk.wantuch.spacebook.access.SwapReply>

    @GET("api/auth.php?action=my_devices")
    suspend fun myDevices(): Response<pk.wantuch.spacebook.access.MyDevicesDto>

    @POST("api/auth.php?action=device_remove")
    suspend fun deviceRemove(@Body body: pk.wantuch.spacebook.access.DeviceRemoveBody): Response<pk.wantuch.spacebook.access.SwapReply>

    /** Deletes the signed-in account and everything in it (the device token says who); see app/Domain/Identity/AccountDeletion.php */
    @POST("api/auth.php?action=delete_account")
    suspend fun deleteAccount(@Body body: DeleteAccountBody): Response<OkResponse>

    @GET("api/billing.php?action=plans")
    suspend fun salePlans(): Response<SalePlansDto>

    /** A Google Play purchase: the server checks it with Google and starts the plan (app/Domain/Billing/PlayBilling.php) */
    @POST("api/billing.php?action=play_verify")
    suspend fun playVerify(@Body body: PlayVerifyBody): Response<PlayVerifyResponse>

    @POST("api/v2/sync.php")
    suspend fun push(@Body body: SyncPushBody): Response<SyncPushResponse>

    @GET("api/v2/sync.php")
    suspend fun pull(@Query("since") since: Long): Response<PullResponse>

    /** Tests Preps: how many papers a free account may download in total ({"free": N}, set at /manage/papers) */
    @GET("api/v2/paper-downloads.php")
    suspend fun paperDownloads(): okhttp3.ResponseBody

    /** The numbers the server may tune without a new build (app/Domain/Tuning/AppTuning.php) */
    @GET("api/v2/app-config.php")
    suspend fun appConfig(): Response<pk.wantuch.spacebook.data.config.AppTuningDto>

    /** This week's league group of the signed-in learner (app/Domain/League/League.php) */
    @GET("api/v2/league.php")
    suspend fun league(): Response<LeagueDto>

    /** live duels and class rooms (app/Domain/Live/Live.php) */
    @POST("api/v2/live.php")
    suspend fun live(@Body body: LiveBody): Response<LiveDto>

    @POST("api/v2/live.php")
    suspend fun liveCup(@Body body: LiveBody): Response<CupDto>

    @POST("api/v2/live.php")
    suspend fun liveTrophies(@Body body: LiveBody): Response<TrophiesDto>

    @POST("api/v2/live.php")
    suspend fun liveCups(@Body body: LiveBody): Response<CupsDto>

    @POST("api/v2/live.php")
    suspend fun livePreview(@Body body: LiveBody): Response<PreviewDto>

    @GET("api/v2/entitlements.php")
    suspend fun entitlements(): Response<EntitlementsDto>

    @GET("content/app_catalog.json")
    suspend fun catalog(): Response<Catalog>

    // News Feed (api/feed.php). Signed-in students only; the device token is the credential.
    @GET("api/feed.php?action=list")
    suspend fun feedList(@Query("before") before: Long, @Query("limit") limit: Int, @Query("mine") mine: Int, @Query("kind") kind: String?): Response<FeedListResponse>

    @GET("api/feed.php?action=comments")
    suspend fun feedComments(@Query("post") post: Long, @Query("before") before: Long): Response<FeedCommentsResponse>

    @POST("api/feed.php?action=create")
    suspend fun feedCreate(@Body body: FeedCreateBody): Response<FeedPostResponse>

    @POST("api/feed.php?action=share")
    suspend fun feedShare(@Body body: FeedShareBody): Response<FeedPostResponse>

    @POST("api/feed.php?action=like")
    suspend fun feedLike(@Body body: FeedLikeBody): Response<FeedLikeResponse>

    @POST("api/feed.php?action=comment")
    suspend fun feedComment(@Body body: FeedCommentBody): Response<FeedCommentResponse>

    @POST("api/feed.php?action=delete")
    suspend fun feedDelete(@Body body: FeedIdBody): Response<OkResponse>

    @POST("api/feed.php?action=comment_delete")
    suspend fun feedCommentDelete(@Body body: FeedIdBody): Response<FeedCountResponse>

    @POST("api/feed.php?action=report")
    suspend fun feedReport(@Body body: FeedReportBody): Response<FeedCountResponse>

    @POST("api/feed.php?action=block")
    suspend fun feedBlock(@Body body: FeedBlockBody): Response<FeedBlockResponse>

    @POST("api/feed.php?action=unblock")
    suspend fun feedUnblock(@Body body: FeedIdBody): Response<OkResponse>

    @GET("api/feed.php?action=blocks")
    suspend fun feedBlocks(): Response<FeedBlocksResponse>

    @POST("api/feed.php?action=hide")
    suspend fun feedHide(@Body body: FeedIdBody): Response<OkResponse>

    @POST("api/feed.php?action=unhide")
    suspend fun feedUnhide(@Body body: FeedIdBody): Response<OkResponse>
}
