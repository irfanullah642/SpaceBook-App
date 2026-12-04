package pk.wantuch.spacebook.data.repo

import android.content.Context
import android.webkit.CookieManager
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pk.wantuch.spacebook.domain.model.AppState
import pk.wantuch.spacebook.data.Prefs
import pk.wantuch.spacebook.data.local.OutboxDao
import pk.wantuch.spacebook.data.local.OutboxEvent
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.data.remote.EmptyBody
import pk.wantuch.spacebook.data.remote.Endpoint
import pk.wantuch.spacebook.data.remote.EntitlementsDto
import pk.wantuch.spacebook.data.remote.LoginBody
import pk.wantuch.spacebook.data.remote.RegisterBody
import pk.wantuch.spacebook.data.remote.SyncEventDto
import pk.wantuch.spacebook.data.remote.SyncPushBody
import pk.wantuch.spacebook.data.remote.toDomain
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.work.SyncWorker
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Classes, subjects and chapters. The copy shipped in the APK shows at once; the site's newer copy replaces it. */
@Singleton
class CatalogRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val json: Json,
) : pk.wantuch.spacebook.domain.repository.CatalogRepository {
    private val _catalog = MutableStateFlow<Catalog?>(null)
    override val catalog: StateFlow<Catalog?> = _catalog.asStateFlow()
    private val cacheFile get() = File(context.filesDir, "app_catalog.json")

    override suspend fun load() {
        if (_catalog.value == null) {
            _catalog.value = withContext(Dispatchers.Default) {
                readCache() ?: readAsset()
            }
        }
        refresh()
    }

    override suspend fun refresh(): Boolean {
        val r = apiCall(json) { api.catalog() }
        if (r !is ApiResult.Success || r.value.classes.isEmpty()) return false
        _catalog.value = r.value
        withContext(Dispatchers.IO) { runCatching { cacheFile.writeText(json.encodeToString(r.value)) } }
        return true
    }

    private fun readCache(): Catalog? = runCatching {
        if (cacheFile.exists()) json.decodeFromString<Catalog>(cacheFile.readText()) else null
    }.getOrNull()

    private fun readAsset(): Catalog? = runCatching {
        context.assets.open(ASSET).bufferedReader().use { json.decodeFromString<Catalog>(it.readText()) }
    }.getOrNull()

    companion object {
        const val ASSET = "app_catalog.json"
    }
}

/** Sign-in, registration and sign-out. The device token is the app's only credential. */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val prefs: Prefs,
    private val endpoint: Endpoint,
    private val outbox: OutboxDao,
    private val library: LibraryRepositoryImpl,
    private val json: Json,
) : pk.wantuch.spacebook.domain.repository.AuthRepository {
    override suspend fun login(whatsapp: String, password: String): ApiResult<UserDto> {
        val name = deviceName()
        return finish(apiCall(json) { api.login(LoginBody(whatsapp.trim(), password, deviceName = name)) })
    }

    override suspend fun googleLogin(idToken: String, name: String?, ref: String?): ApiResult<UserDto> {
        val device = deviceName()
        return finish(apiCall(json) { api.socialLogin(pk.wantuch.spacebook.data.remote.SocialLoginBody(accessToken = idToken, name = name, deviceName = device, ref = ref?.takeIf { it.isNotBlank() })) })
    }

    override suspend fun swapDevice(ticket: String, code: String, ref: String): ApiResult<Unit> {
        val name = deviceName()
        val signIn = ticket.isNotBlank()
        val r = apiCall(json) { api.deviceSwapConfirm(pk.wantuch.spacebook.access.SwapConfirmBody(ticket, code, ref, wantDevice = signIn, deviceName = name)) }
        if (r is ApiResult.Failure) return r
        val body = (r as ApiResult.Success).value
        if (!body.ok) return ApiResult.Failure(body.error ?: "That did not work. Try again.")
        if (signIn) {
            val user = body.user
            val device = body.device
            if (user == null || device == null) return ApiResult.Failure("Could not sign in. Please try again.")
            endpoint.token = device.token
            prefs.setSession(user, device)
        }
        return ApiResult.Success(Unit)
    }

    /** Step 1 of a new account: the server emails a 6-digit code to [email]. */
    override suspend fun sendSignupCode(email: String, name: String): ApiResult<pk.wantuch.spacebook.domain.model.SendOtpResponse> {
        deviceName()
        val r = apiCall(json) { api.sendOtp(pk.wantuch.spacebook.data.remote.SendOtpBody("email", email.trim().lowercase(), "signup", name.trim())) }
        if (r is ApiResult.Success && !r.value.ok) return ApiResult.Failure(r.value.error ?: "Could not send the code")
        return r
    }

    /** Forgot password, step 1: a 6-digit code to the account's email (the server answers the same when no account has that email). */
    override suspend fun sendResetCode(email: String): ApiResult<pk.wantuch.spacebook.domain.model.SendOtpResponse> {
        deviceName()
        val r = apiCall(json) { api.sendOtp(pk.wantuch.spacebook.data.remote.SendOtpBody("email", email.trim().lowercase(), "reset")) }
        if (r is ApiResult.Success && !r.value.ok) return ApiResult.Failure(r.value.error ?: "Could not send the code")
        return r
    }

    /** Forgot password, step 2: the code and the new password; on success this phone is signed in. */
    override suspend fun resetPassword(email: String, code: String, password: String): ApiResult<UserDto> {
        val device = deviceName()
        return finish(apiCall(json) { api.resetPassword(pk.wantuch.spacebook.data.remote.ResetPasswordBody(email.trim().lowercase(), code.trim(), password, deviceName = device)) })
    }

    /** Step 2: one general account with name, email (checked with the emailed [code]), WhatsApp number and password. The plan is chosen when buying. */
    override suspend fun register(name: String, email: String, whatsapp: String, password: String, code: String, ref: String): ApiResult<UserDto> {
        val device = deviceName()
        return finish(apiCall(json) { api.register(RegisterBody(name.trim(), email.trim().lowercase(), whatsapp.trim(), password, code.trim(), deviceName = device, ref = ref.trim())) })
    }

    /** A signed-in person confirms (or adds) their email: a 6-digit code goes to it. */
    override suspend fun sendEmailVerify(email: String): ApiResult<pk.wantuch.spacebook.domain.model.SendOtpResponse> =
        apiCall(json) { api.verifyEmailSend(pk.wantuch.spacebook.data.remote.VerifyEmailBody(email = email.trim())) }

    override suspend fun confirmEmailVerify(email: String, code: String): ApiResult<pk.wantuch.spacebook.domain.model.OkResponse> {
        val r = apiCall(json) { api.verifyEmailConfirm(pk.wantuch.spacebook.data.remote.VerifyEmailBody(email = email.trim(), code = code.trim())) }
        if (r is ApiResult.Success) refreshUser()
        return r
    }

    /** Also hands the server this install's visitor id, so what was used of the free allowance before signing in comes with the account. */
    private suspend fun deviceName(): String {
        val id = prefs.ensureInstallId()
        endpoint.visitor = id.replace("-", "")
        return "SpaceBook Android ${id.take(8)}"
    }

    private suspend fun finish(r: ApiResult<pk.wantuch.spacebook.data.remote.AuthResponse>): ApiResult<UserDto> {
        if (r is ApiResult.Failure) return r
        val body = (r as ApiResult.Success).value
        val user = body.user
        val device = body.device
        if (!body.ok || user == null || device == null) return ApiResult.Failure(body.error ?: "Could not sign in")
        endpoint.token = device.token
        prefs.setSession(user, device)
        return ApiResult.Success(user)
    }

    /** Updates the stored name and number from the server. A sign-in that no longer exists (account deleted, device revoked) signs out here too. */
    override suspend fun refreshUser() {
        val state = prefs.state.first()
        val device = state.device ?: return
        when (val r = apiCall(json) { api.me() }) {
            is ApiResult.Failure -> Unit                                   // offline: keep what we have
            is ApiResult.Success -> {
                val u = r.value.user
                if (u == null) logout() else prefs.setSession(u, device)
            }
        }
    }

    /** Ends this phone's access on the server (best effort), then forgets it here. Unsent events stay on the phone. */
    /**
     * Deletes the account on the server (password, or [confirmWord] "DELETE" for an account made with Google / Facebook), then forgets it
     * on this phone: the sign-in, the device token, cookies, the saved items and unsent events of that account.
     */
    override suspend fun deleteAccount(password: String?, confirmWord: String?): ApiResult<pk.wantuch.spacebook.domain.model.OkResponse> {
        val uid = prefs.state.first().user?.id
        val body = if (!password.isNullOrEmpty()) pk.wantuch.spacebook.data.remote.DeleteAccountBody(password = password)
            else pk.wantuch.spacebook.data.remote.DeleteAccountBody(confirm = true, confirmText = confirmWord?.trim()?.uppercase())
        val r = apiCall(json) { api.deleteAccount(body) }
        if (r is ApiResult.Success && r.value.ok) {
            if (uid != null) runCatching { library.forgetUser(uid) }
            clearLocalSession()
        }
        return r
    }

    private suspend fun clearLocalSession() {
        endpoint.token = ""
        prefs.setSession(null, null)
        prefs.setCursor(0)
        prefs.setCoins(0)
        withContext(Dispatchers.Main) {
            runCatching { CookieManager.getInstance().removeAllCookies(null) }
        }
    }

    override suspend fun logout() {
        runCatching { apiCall(json) { api.logout(EmptyBody()) } }
        endpoint.token = ""
        prefs.setSession(null, null)
        prefs.setCursor(0)
        prefs.setCoins(0)
        withContext(Dispatchers.Main) {
            runCatching { CookieManager.getInstance().removeAllCookies(null) }
        }
    }

    /** Study steps, bookmarks, notes and positions saved while nobody was signed in: the student is asked before they join the account. */
    override suspend fun guestEventCount(): Int = outbox.guestCount() + library.guestCount()

    override suspend fun adoptGuestEvents(userId: Int) { outbox.adoptGuest(userId); library.adoptGuest(userId) }

    override suspend fun keepGuestEventsOnDevice() = Unit
}

/** Events the app makes (a game step, a finished test...) are stored first and sent when there is a network. */
@Singleton
class SyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val outbox: OutboxDao,
    private val library: LibraryRepositoryImpl,
    private val prefs: Prefs,
    private val json: Json,
    private val playPull: pk.wantuch.spacebook.data.play.PlayProgressPull,
) : pk.wantuch.spacebook.domain.repository.SyncRepository {
    override suspend fun emit(type: String, payload: JsonObject) {
        val state = prefs.state.first()
        outbox.add(
            OutboxEvent(
                eventId = UUID.randomUUID().toString(),
                type = type,
                payloadJson = json.encodeToString(JsonElement.serializer(), payload),
                clientTs = System.currentTimeMillis(),
                userId = state.user?.id ?: 0,
            ),
        )
        if (state.signedIn) schedule(context)
    }

    /** One reward step, in the shape api/lib/rewards.php accepts: class|subject|u<unit>|count|<hash>|<n>. */
    override suspend fun rewardStep(key: String, title: String, total: Int, step: Int) {
        emit("step", buildJsonObject {
            put("key", key)
            put("title", title.take(120))
            put("total", total)
            put("step", step)
        })
        // the coins system was removed (2026-11-20): the step only records progress, nothing is counted here
    }

    /** @return true when nothing is left to send (or there is nobody to send for). */
    override suspend fun flush(): Boolean {
        val state = prefs.state.first()
        val uid = state.user?.id ?: return true
        if (state.device == null) return true
        library.sendPending()                       // bookmarks, notes and positions not yet queued (only while the owner's sync switch is on)
        while (true) {
            val batch = outbox.pending(uid, BATCH)
            if (batch.isEmpty()) break
            val body = SyncPushBody(batch.map {
                SyncEventDto(it.eventId, it.type, json.parseToJsonElement(it.payloadJson), it.clientTs)
            })
            when (val r = apiCall(json) { api.push(body) }) {
                is ApiResult.Failure -> return false         // offline, 401, 429, 5xx: everything stays queued
                is ApiResult.Success -> {
                    // accepted events are done; rejected ones are permanently invalid and would never succeed
                    outbox.remove(r.value.accepted + r.value.rejected.map { it.eventId })
                    if (r.value.coins > 0) prefs.setCoins(r.value.coins)
                    if (r.value.accepted.isEmpty() && r.value.rejected.isEmpty()) return false
                }
            }
        }
        pull()
        return true
    }

    /** Brings the coin total, the saved items (bookmarks, notes, positions, my class) and the cursor up to date from other devices and the website. */
    override suspend fun pull() {
        val state = prefs.state.first()
        if (!state.signedIn) return
        var cursor = state.syncCursor
        repeat(MAX_PULL_PAGES) {
            val r = apiCall(json) { api.pull(cursor) }
            if (r !is ApiResult.Success || !r.value.ok) return
            library.merge(r.value.items, r.value.itemsDeleted)
            playPull.onPulled(state.user?.id ?: 0, r.value.items)      // the learner's XP and streak from the account (data/play/PlayProgressSync.kt)
            cursor = r.value.cursor
            prefs.setCursor(cursor)
            prefs.setCoins(r.value.coins)
            if (!r.value.more) return
        }
    }

    override fun pendingCount(userId: Int): Flow<Int> = outbox.count(userId)

    /** Run a sync soon (WorkManager, when there is a connection). */
    override fun scheduleSync() = schedule(context)

    companion object {
        const val BATCH = 200
        const val MAX_PULL_PAGES = 50

        fun schedule(context: Context) {
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("sync", ExistingWorkPolicy.KEEP, req)
        }
    }
}

/** What the signed-in (or guest) student may use, from api/v2/entitlements.php. With no answer yet it is the free tier: Chapter 1 and the free allowance. */
@Singleton
class EntitlementsRepositoryImpl @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val api: ApiService,
    private val prefs: Prefs,
    private val json: Json,
) : pk.wantuch.spacebook.domain.repository.EntitlementsRepository {
    /** The saved answer of the server, as the domain's model (the JSON and its extras stay in this layer). */
    override val current: Flow<pk.wantuch.spacebook.domain.model.Entitlements> = prefs.state.map { s ->
        runCatching { json.decodeFromString<EntitlementsDto>(s.entitlementsJson) }.getOrDefault(EntitlementsDto())
    }.distinctUntilChanged().map { it.toDomain() }

    override suspend fun refresh() {
        val r = apiCall(json) { api.entitlements() }
        if (r is ApiResult.Success && r.value.ok) {
            prefs.setEntitlements(json.encodeToString(r.value))
            prefs.setSyncOn(r.value.flags["syncV2"] == true)      // one switch for the website and the app (api/lib/flags.php)
            // this phone is not one of the account's devices (one PC + one mobile): the warning over every screen
            pk.wantuch.spacebook.access.DeviceLimitBus.post(r.value.device)

            // Remote Admin Lock check
            val isRemoteLocked = r.value.app_locked || r.value.flags["app_locked"] == true
            val msg = r.value.lock_message ?: "This APK has been locked by administrator. Please update to continue."
            pk.wantuch.spacebook.expiry.ExpiryGate.forApp(context).setRemoteLock(isRemoteLocked, msg)
        }
    }

}
