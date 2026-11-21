package pk.wantuch.spacebook.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/** A request to open the app's Plans screen, from a web page inside the app (js/sb_billing.js → "openPlans") or a native screen. AppNav opens it. */
object PlansRequest {
    data class Open(val cls: String = "", val subject: String = "", val plan: String = "", val id: Long = System.nanoTime())

    private val _pending = MutableStateFlow<Open?>(null)
    val pending: StateFlow<Open?> = _pending.asStateFlow()

    /** [detail]: the page's JSON ({cls, subject, plan}) or empty */
    fun open(detail: String) {
        val o = runCatching { JSONObject(detail) }.getOrNull()
        _pending.value = Open(o?.optString("cls").orEmpty(), o?.optString("subject").orEmpty(), o?.optString("plan").orEmpty())
    }

    fun handled() { _pending.value = null }
}
