package pk.wantuch.spacebook.access

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.ConsumeBody
import pk.wantuch.spacebook.domain.model.Entitlements
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.domain.access.AccessRules
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The free Test Preparation MCQs (metric prep_q), as on the website (public/sb-mcq-limit.js): a demo user (no account) may answer 10,
 * a free account 50, the Test Preparation plan or the owner's pass has no limit. The numbers come from the server (entitlements free.prep_q);
 * every new question is counted ON THE SERVER (api/billing.php?action=consume), which refuses once the limit is reached.
 * [allow] answers at once from the last known numbers, so a tap never waits for the network; offline taps are counted here.
 */
@Singleton
class FreeQuestions @Inject constructor(
    @ApplicationContext context: Context,
    private val api: ApiService,
    private val json: Json,
    entitlements: EntitlementsRepository,
    private val owner: OwnerPass,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ent = entitlements.current.stateIn(scope, SharingStarted.Eagerly, Entitlements())
    private val prefs = context.getSharedPreferences("sb_free_q", Context.MODE_PRIVATE)
    private val pending = HashSet<String>(prefs.getStringSet("pending", emptySet()).orEmpty())   // counted here, the server has not heard of them yet (offline): kept over a restart
    private val inFlight = HashSet<String>()
    private fun savePending() { prefs.edit().putStringSet("pending", HashSet(pending)).apply() }
    private val counted = HashSet<String>(pending)      // questions counted since the app started
    private var extra = pending.size                    // counted here but not yet in the server's last answer
    private var refused = false                   // the server said the allowance is used up
    private var lastSignedIn: Boolean? = null
    private var lastUsed = -1

    val isDemo: Boolean get() = !ent.value.signedIn
    val limit: Int get() = ent.value.free.prepQ.limit

    @Synchronized
    fun allow(key: String): Boolean {
        val e = ent.value
        if (e.signedIn != lastSignedIn) { lastSignedIn = e.signedIn; counted.clear(); extra = 0; refused = false }   // signed in or out: new numbers
        if (e.free.prepQ.used != lastUsed) { lastUsed = e.free.prepQ.used; extra = pending.size }   // a fresh server answer already includes what was counted
        if (owner.on.value || AccessRules.unlimited(AccessRules.fromSubscriptions(e, System.currentTimeMillis()), "prep_q")) return true
        sendPending()   // what was answered offline goes to the server now that there may be a connection
        if (key in counted) return true
        val used = e.free.prepQ.used + extra
        if (refused || used >= e.free.prepQ.limit) return false
        counted += key; extra++; pending += key; savePending()
        sendPending()
        return true
    }

    /** tell the server about every counted question it has not acknowledged; a failed call stays in the list for the next time */
    @Synchronized
    private fun sendPending() {
        for (key in pending.toList()) {
            if (!inFlight.add(key)) continue
            scope.launch {
                val r = apiCall(json) { api.consume(ConsumeBody("prep_q", key.take(80))) }
                synchronized(this@FreeQuestions) {
                    inFlight.remove(key)
                    if (r is ApiResult.Success && r.value.ok) {
                        pending.remove(key); savePending()
                        if (!r.value.allowed && r.value.reason == "limit") refused = true
                    }
                }
            }
        }
    }

    /** a new sign-in or a fresh server answer: start counting from the server's numbers again */
    @Synchronized
    fun reset() { counted.clear(); pending.clear(); savePending(); extra = 0; refused = false }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Access { fun freeQuestions(): FreeQuestions }

    companion object {
        fun of(context: Context): FreeQuestions = EntryPointAccessors.fromApplication(context.applicationContext, Access::class.java).freeQuestions()

        /** what to tell the student when the free MCQs are used up */
        fun message(f: FreeQuestions): String =
            if (f.isDemo) "You have used your ${f.limit} free demo MCQs. Create a free account (Me › Sign in) to practise up to 50, or choose a plan for unlimited practice."
            else "You have used your ${f.limit} free test MCQs. Choose the Test Preparation plan for unlimited practice."
    }
}
