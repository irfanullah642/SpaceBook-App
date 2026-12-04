package pk.wantuch.spacebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.AppState
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.domain.repository.SiteAddress
import pk.wantuch.spacebook.domain.model.Access
import pk.wantuch.spacebook.domain.model.Entitlements
import pk.wantuch.spacebook.domain.repository.ReminderScheduler
import pk.wantuch.spacebook.domain.repository.AuthRepository
import pk.wantuch.spacebook.domain.repository.CatalogRepository
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.SyncRepository
import javax.inject.Inject

/** App-wide state shared by every screen: who is signed in, settings, the catalog, what the plan allows. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
    private val endpoint: SiteAddress,
    private val catalogRepo: CatalogRepository,
    private val entitlementsRepo: EntitlementsRepository,
    private val sync: SyncRepository,
    private val auth: AuthRepository,
    private val library: LibraryRepository,
    private val reminders: ReminderScheduler,
    private val owner: pk.wantuch.spacebook.access.OwnerPass,
    private val play: pk.wantuch.spacebook.billing.PlayBilling,
    private val api: pk.wantuch.spacebook.data.remote.ApiService,
) : ViewModel() {

    /** the owner's pass (licence key entered in the plans window): everything is open while it is on */
    val ownerPass: StateFlow<Boolean> = owner.on
    fun setOwnerPass(on: Boolean) = owner.set(on)

    val state: StateFlow<AppState> = prefs.state.stateIn(viewModelScope, SharingStarted.Eagerly, AppState())
    val catalog: StateFlow<Catalog?> = catalogRepo.catalog
    val entitlements: StateFlow<Entitlements> =
        entitlementsRepo.current.stateIn(viewModelScope, SharingStarted.Eagerly, Entitlements())

    /** What the paid plans open now, worked out from the saved answer with this phone's clock (an expired plan opens nothing even offline). */
    fun access(): Access =
        pk.wantuch.spacebook.domain.access.AccessRules.fromSubscriptions(entitlements.value, System.currentTimeMillis())

    /** Chapter 1 is free; later chapters need a plan for the class or the subject (api/lib/billing.php, js/sb_access.js). [chapter] is 0-based. */
    fun canRead(subjectId: String, chapter: Int): Boolean {
        val cls = catalog.value?.classOf(subjectId)?.id.orEmpty()
        val e = entitlements.value
        // the server's number for this person (demo user 1, free account 2); signed in on this phone but no fresh answer yet: a free account's 2
        val free = pk.wantuch.spacebook.domain.access.AccessRules.effectiveFreeChapters(state.value.user != null, e.free.chapters)
        return pk.wantuch.spacebook.domain.access.AccessRules.canRead(access(), cls, subjectId, chapter, owner.on.value, free)
    }

    /** the class a subject belongs to, for the purchase window */
    fun classOf(subjectId: String): String = catalog.value?.classOf(subjectId)?.id.orEmpty()

    /** The screen now open, told to the server for the admin dashboard ("What people use"; api/billing.php?action=ping, as js/sb_access.js
     *  does on the website). The same screen again within a minute is not sent twice; failures are ignored (statistics only). */
    private val pinged = HashMap<String, Long>()
    fun trackScreen(route: String?, page: String = "", subjectId: String = "") {
        if (route == null) return
        val module = when (route.substringBefore('/').substringBefore('?')) {
            "home" -> "hub"; "feed" -> "feed"; "library" -> "library"; "practice", "test-prep" -> "testprep"; "plan" -> "studyplan"; "me" -> "me"
            "search" -> "search"; "saved" -> "saved"; "settings" -> "settings"; "quiz" -> "quiz"; "reels" -> "reels"; "offline" -> "offline"
            "subject" -> "library"; "reader" -> "reading"; "plans" -> "plans"; "auth" -> "signin"
            "web" -> page.substringBefore('?').lowercase().replace(Regex("[^a-z0-9_-]"), "-").take(24).ifBlank { "web" }
            else -> return
        }
        val cls = if (subjectId.isNotEmpty()) classOf(subjectId) else ""
        val key = "$module|$cls|$subjectId"
        val now = System.currentTimeMillis()
        if (now - (pinged[key] ?: 0L) < 60_000) return
        pinged[key] = now
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { api.ping(pk.wantuch.spacebook.data.remote.PingBody(module, cls, subjectId)) }
        }
    }

    /** false until the first stored settings are applied to the network layer (nothing is requested before that) */
    var started = false
        private set

    init {
        viewModelScope.launch {
            endpoint.visitor = prefs.ensureInstallId().replace("-", "")      // X-SB-Visitor: the free allowance of a person with no account is counted by it
            applyNetwork(prefs.state.first())
            started = true
            // the bundled catalog shows at once; the site's newer one replaces it when it arrives
            launch { catalogRepo.load() }
            launch { entitlementsRepo.refresh() }
            launch { sync.flush() }
            launch { reminders.refresh() }
            // a Google Play purchase the server has not confirmed yet (bought offline, or the app closed too soon) is sent again
            // ...at start, and again every time someone signs in (a purchase made while signed out, or by a reinstall, is confirmed then)
            launch { prefs.state.map { it.user?.id }.distinctUntilChanged().collect { id -> if (id != null) play.restore() } }
            prefs.state.collect { applyNetwork(it) }
        }
    }

    private var lastBase: String? = null
    private fun applyNetwork(s: AppState) {
        endpoint.token = s.device?.token.orEmpty()
        if (lastBase != s.baseUrlOverride) {
            val first = lastBase == null
            lastBase = s.baseUrlOverride
            endpoint.override(s.baseUrlOverride)
            if (!first) viewModelScope.launch { catalogRepo.refresh(); entitlementsRepo.refresh() }
        }
    }

    private var lastForeground = 0L
    private var lastCatalog = 0L

    /**
     * The app comes back to the front (MainActivity.onResume). The plan, the account and the saved progress are read from the site again,
     * at most once in 20 seconds; the book list at most once in 10 minutes. Without this a plan bought on the website stayed locked in the
     * app until the app was closed completely, because the plan answer was only read when the app started.
     */
    fun onForeground() {
        val now = System.currentTimeMillis()
        if (!started || now - lastForeground < 20_000L) return
        lastForeground = now
        val withCatalog = now - lastCatalog > 600_000L
        if (withCatalog) lastCatalog = now
        viewModelScope.launch {
            launch { entitlementsRepo.refresh() }
            launch { auth.refreshUser() }
            launch { sync.flush(); sync.pull() }
            if (withCatalog) launch { catalogRepo.refresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            launch { catalogRepo.refresh() }
            launch { entitlementsRepo.refresh() }
            launch { sync.flush() }
        }
    }

    fun setClass(id: String) = viewModelScope.launch { library.setClass(id) }       // also saved as the item pref/class, so the website and the other phone know it
    fun setLibTab(tab: Int) = viewModelScope.launch { prefs.setLibTab(tab) }
    fun setTheme(mode: Int) = viewModelScope.launch { prefs.setTheme(mode) }
    fun setFontScale(percent: Int) = viewModelScope.launch { prefs.setFontScale(percent) }

    /** @return false when [raw] is not an address the app may use (https, or http to this PC only) */
    fun setBaseUrl(raw: String): Boolean {
        val ok = raw.isBlank() || endpoint.isUsable(raw)
        if (ok) viewModelScope.launch { prefs.setBaseUrl(raw.trim()) }
        return ok
    }

    fun logout() = viewModelScope.launch { auth.logout() }

    /** Deletes the account on the server and forgets it on this phone; [done] gets null on success, otherwise the reason. */
    fun deleteAccount(password: String?, confirmWord: String?, done: (String?) -> Unit) = viewModelScope.launch {
        when (val r = auth.deleteAccount(password, confirmWord)) {
            is pk.wantuch.spacebook.domain.model.ApiResult.Success -> if (r.value.ok) { refresh(); done(null) } else done(r.value.error ?: "The account could not be deleted.")
            is pk.wantuch.spacebook.domain.model.ApiResult.Failure -> done(if (r.offline) "Cannot reach SpaceBook right now. Check your internet and try again." else r.message)
        }
    }

    /** Study reminders on or off. On: the plans are read and the coming week's reminders scheduled; off: everything scheduled is cancelled. */
    fun setReminders(on: Boolean) = viewModelScope.launch { prefs.setRemindersOn(on); reminders.refresh() }

    /** The plans changed (the Plan tab was used): schedule the reminders again. */
    fun refreshReminders() = viewModelScope.launch { reminders.refresh() }

    /** Asks the server who this phone is signed in as (the name may have been changed in My account); a deleted or blocked account signs out. */
    fun refreshUser() = viewModelScope.launch { auth.refreshUser() }

    suspend fun sendEmailVerify(email: String) = auth.sendEmailVerify(email)
    suspend fun confirmEmailVerify(email: String, code: String) = auth.confirmEmailVerify(email, code)

    fun siteUrl(path: String): String = endpoint.absolute(path)
}
