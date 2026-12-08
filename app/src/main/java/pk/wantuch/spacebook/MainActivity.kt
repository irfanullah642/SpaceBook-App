package pk.wantuch.spacebook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import pk.wantuch.spacebook.expiry.ExpiryGate
import pk.wantuch.spacebook.expiry.LockState
import pk.wantuch.spacebook.ui.AppNav
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.lock.LockScreen
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val app: AppViewModel by viewModels()
    private val report: pk.wantuch.spacebook.ui.report.ReportViewModel by viewModels()
    private lateinit var gate: ExpiryGate
    private var lock: LockState by mutableStateOf(LockState.Open)
    /** a notification asked for a screen ("plan"): AppNav goes there once and clears it */
    private var openRequest: String? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // a release build that is not the owner's (wrong certificate, debugger attached) does not start
        if (!pk.wantuch.spacebook.security.Integrity.ok(this)) { finishAndRemoveTask(); return }
        // no screenshots, screen recordings or app-switcher thumbnails of the books in a release build
        if (!pk.wantuch.spacebook.BuildConfig.DEBUG) window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        gate = ExpiryGate.forApp(this)
        lock = gate.check()
        if (pk.wantuch.spacebook.ui.Features.WEB_SHELL) { shellCreate(); return }
        lifecycleScope.launch {
            app.entitlements.collect {
                lock = gate.check()
            }
        }
        openRequest = intent?.getStringExtra(EXTRA_OPEN)
        pk.wantuch.spacebook.ui.home.HeaderLook.init(this) // the header's light / dark look, for the whole app (ui/theme/SbTone.kt)
        pk.wantuch.spacebook.ui.home.HeaderLook.onChoose = { light -> app.setTheme(if (light) 1 else 2) }
        setContent {
            val state by app.state.collectAsStateWithLifecycle()
            val lightLook = pk.wantuch.spacebook.ui.home.HeaderLook.isLight
            SpaceBookTheme(themeMode = state.themeMode, fontScalePercent = state.fontScale) {
                pk.wantuch.spacebook.ui.theme.SbSystemBars()
                Surface(Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                    val isLocked = lock !is LockState.Open && lock !is LockState.Counting
                    if (isLocked) {
                        LockScreen(state = lock) { code ->
                            gate.tryUnlock(code).also { lock = gate.check() }
                        }
                    } else {
                        // the Report button floats over every screen of the unlocked app (ui/report); not over the lock screen
                        val nav = androidx.navigation.compose.rememberNavController()
                        pk.wantuch.spacebook.ui.report.ReportHost(app, nav, report) {
                            AppNav(app, nav, openRequest = openRequest, onOpenHandled = { openRequest = null })
                        }
                        pk.wantuch.spacebook.access.DeviceLimitHost() // a third device: the warning over every screen
                    }
                }
            }
        }
    }

    /** the app as the live website (ui/shell/WebShell.kt); the expiry lock still comes first */
    private var shellOpen: String? by mutableStateOf(null)
    private fun shellCreate() {
        val start = pk.wantuch.spacebook.ui.shell.shellStartUrl(intent)
        setContent {
            val isLocked = lock !is LockState.Open && lock !is LockState.Counting
            if (isLocked) SpaceBookTheme(0, 100) { LockScreen(state = lock) { code -> gate.tryUnlock(code).also { lock = gate.check() } } }
            else pk.wantuch.spacebook.ui.shell.WebShellScreen(start, shellOpen, onOpenHandled = { shellOpen = null })
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRequest = intent.getStringExtra(EXTRA_OPEN)
        if (pk.wantuch.spacebook.ui.Features.WEB_SHELL && intent.data != null) shellOpen = pk.wantuch.spacebook.ui.shell.shellStartUrl(intent)
    }

    companion object { const val EXTRA_OPEN = "open" }

    /** a phone left open for days must lock when the date passes, not only at the next cold start */
    override fun onResume() {
        super.onResume()
        lock = gate.check()
        if (pk.wantuch.spacebook.ui.Features.WEB_SHELL) return
        app.onForeground()   // a plan bought on the website (or approved later) and other changes on the site show without closing the app
    }
}
