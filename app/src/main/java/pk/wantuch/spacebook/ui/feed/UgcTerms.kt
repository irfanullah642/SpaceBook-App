package pk.wantuch.spacebook.ui.feed

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * Google Play asks an app with user content (posts, comments) to make people accept the rules before they post, and to let them report and
 * block. Reporting and blocking are in the comment menus; this is the acceptance, asked once before the first post or comment and kept on
 * the phone.
 */
object UgcTerms {
    private const val FILE = "sb_permissions"
    private const val KEY = "ugc_terms_accepted"

    fun accepted(context: Context): Boolean = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun accept(context: Context) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply() }
}

@Composable
fun UgcTermsDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Before you post") },
        text = {
            Text(
                "Be kind. No bad words, hate, or private details about anyone. Posts and comments can be reported and removed, and people who break these " +
                    "rules can be blocked. By continuing you agree to the SpaceBook Terms of Service.",
            )
        },
        confirmButton = { TextButton(onClick = onAccept) { Text("I agree") } },
        dismissButton = { TextButton(onClick = onDecline) { Text("Not now") } },
    )
}
