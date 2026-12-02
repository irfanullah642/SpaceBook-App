package pk.wantuch.spacebook.ui.affiliate

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * "Earn with SpaceBook" pays real money to people who share the app, so it is for adults only: many learners are children, and a children's
 * app must not invite them to earn money. The first time a person opens it they confirm they are 18 or older; the answer is kept on the phone.
 */
object EarnGate {
    private const val FILE = "sb_permissions"
    private const val KEY = "adult_confirmed"

    fun confirmed(context: Context): Boolean = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun confirm(context: Context) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply() }
}

@Composable
fun EarnGateDialog(onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text("Earn with SpaceBook") },
        text = { Text("This program is for people aged 18 or older. Are you 18 or older?") },
        confirmButton = { TextButton(onClick = onYes) { Text("Yes, I am 18 or older") } },
        dismissButton = { TextButton(onClick = onNo) { Text("No") } },
    )
}
