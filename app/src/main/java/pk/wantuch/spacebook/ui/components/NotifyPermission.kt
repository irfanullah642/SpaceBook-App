package pk.wantuch.spacebook.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** true when the phone shows this app's notifications (always before Android 13) */
fun canPostNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/**
 * Home asks once, the first time it opens (Android 13+, only when not given yet), so study plan reminders can show their
 * notifications from the start. A "no" is not asked again here (the reminder switches still ask when turned on).
 */
@Composable
fun AskNotificationsOnce() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("sb_permissions", Context.MODE_PRIVATE)
        if (!canPostNotifications(context) && !prefs.getBoolean("notifications_asked", false)) {
            prefs.edit().putBoolean("notifications_asked", true).apply()
            runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
}

/**
 * Asks for the notification permission (Android 13+) and then runs the action, allowed or not: a book download shows its progress
 * notification only with this permission. Nothing is asked when it is already given.
 */
@Composable
fun rememberAskNotificationsThen(): (Context, () -> Unit) -> Unit {
    val pending = remember { arrayOfNulls<() -> Unit>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { pending[0]?.invoke(); pending[0] = null }
    return { context, action ->
        if (canPostNotifications(context)) action()
        else { pending[0] = action; runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }.onFailure { pending[0] = null; action() } }
    }
}
