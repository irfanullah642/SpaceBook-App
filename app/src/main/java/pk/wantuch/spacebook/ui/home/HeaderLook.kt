package pk.wantuch.spacebook.ui.home

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The header's sun/moon button (Irfan, 2026-11-24), as on the website (public/sb-header-menu.js): dark navy is the default look,
 * light is the other. Kept in SharedPreferences ("sb_look", key "theme" = "light" | "dark"); the top bars (FbHeader.kt) draw in it
 * and the web pages inside the app get html.sb-light and the website's public/sb-theme-light.css (SbWebView).
 */
object HeaderLook {
    private const val FILE = "sb_look"
    private const val KEY = "theme"
    private val _light = MutableStateFlow(false)
    val light: StateFlow<Boolean> = _light.asStateFlow()
    /** the same as [light], as Compose state: any screen that reads it (ui/theme/SbTone.kt tc()) redraws when it changes */
    var isLight by mutableStateOf(false)
        private set
    private var app: Context? = null

    /** Once at start-up (MainActivity / first top bar): reads the saved choice. */
    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        _light.value = app!!.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "dark") == "light"
        isLight = _light.value
    }

    /** Set once by MainActivity: the sun/moon button changes the app's one theme setting (Settings > Look), it does not keep its own. */
    var onChoose: ((light: Boolean) -> Unit)? = null

    fun toggle() { val choose = onChoose; if (choose != null) choose(!_light.value) else set(!_light.value) }

    /** The theme (ui/theme/Theme.kt) says which look is on: the header, tc() and the web pages follow it. */
    fun sync(light: Boolean) { if (light != _light.value || light != isLight) set(light) }

    fun set(light: Boolean) {
        _light.value = light
        isLight = light
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(KEY, if (light) "light" else "dark")?.apply()
    }
}

/**
 * The header's Back (Irfan, 2026-11-24: Back must go to the page you came from, not a fixed one): the top-bar tabs opened one after
 * another, newest last. The top bar's back button and the phone's back button step back through it; with nothing in it the phone's
 * back does what it did before.
 */
object TabHistory {
    private val stack = ArrayDeque<String>()
    private val _depth = MutableStateFlow(0)
    val depth: StateFlow<Int> = _depth.asStateFlow()

    /** [from] was open when another tab was chosen. */
    fun push(from: String) {
        if (stack.lastOrNull() != from) stack.addLast(from)
        while (stack.size > 30) stack.removeFirst()
        _depth.value = stack.size
    }

    /** The tab to go back to (never the one already open), or null. */
    fun pop(current: String): String? {
        var prev = stack.removeLastOrNull()
        while (prev != null && prev == current) prev = stack.removeLastOrNull()
        _depth.value = stack.size
        return prev
    }
}
