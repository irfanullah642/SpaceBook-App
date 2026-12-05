package pk.wantuch.spacebook.platform

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pk.wantuch.spacebook.domain.model.Net

/** The phone's connection as the fetch rules see it (domain.model.ChapterFetch). */
object NetKind {
    fun current(context: Context): Net {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return Net.WIFI
        val n = cm.activeNetwork ?: return Net.OFFLINE
        val caps = cm.getNetworkCapabilities(n) ?: return Net.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return Net.OFFLINE
        return if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) Net.WIFI else Net.MOBILE
    }
}

/**
 * The learner's choice "Get my class books ready on Wi-Fi" (on by default; Settings and the last onboarding page switch it).
 * [enabled] lets the app start or cancel the background preparation the moment it changes.
 */
object AutoPrepare {
    private const val FILE = "sb_offline_auto"
    private const val KEY = "class_books"
    private val flow = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = flow.asStateFlow()

    private fun prefs(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun init(c: Context) { flow.value = prefs(c).getBoolean(KEY, true) }
    fun isOn(c: Context): Boolean = prefs(c).getBoolean(KEY, true)
    fun set(c: Context, on: Boolean) { prefs(c).edit().putBoolean(KEY, on).apply(); flow.value = on }
}
