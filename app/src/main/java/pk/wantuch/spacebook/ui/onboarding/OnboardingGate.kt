package pk.wantuch.spacebook.ui.onboarding

import android.content.Context

/** Whether the first-run tour was already seen on this phone (kept in SharedPreferences "sb_onboarding"). It shows once, never again. */
object OnboardingGate {
    private const val FILE = "sb_onboarding"
    private const val KEY = "seen"

    fun pending(context: Context): Boolean = !context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun done(context: Context) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply() }
}
