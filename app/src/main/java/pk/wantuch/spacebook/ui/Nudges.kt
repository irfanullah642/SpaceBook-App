package pk.wantuch.spacebook.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.UserDto

/**
 * The same gentle prompts as the website (public/sb-nudges.js):
 *  - a strip asking a signed-in person to verify their email (older accounts may have none confirmed),
 *  - a welcome dialog with the paid plans right after sign-up,
 *  - a "welcome back" dialog when an unpaid person signs in again (at most once in 3 days),
 *  - an occasional plans card while browsing free content (at most 1 a day, 3 a week, 7 days of quiet after it is dismissed).
 * Never for someone with a paid plan, never on the reading, quiz, plans or sign-in screens, and only one dialog per app start.
 */
object Nudges {
    private const val FILE = "sb_nudges"
    private const val DAY = 86_400_000L
    @Volatile private var shownThisStart = false

    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** A new account was just made (AuthViewModel.register): the welcome dialog shows once. */
    fun markNewSignup(c: Context) { p(c).edit().putLong("new_signup_at", System.currentTimeMillis()).apply() }

    private fun welcomeDue(c: Context): Boolean {
        val t = p(c).getLong("new_signup_at", 0L)
        return t > 0L && System.currentTimeMillis() - t < 30 * 60_000L
    }

    private fun comeBackDue(c: Context): Boolean = System.currentTimeMillis() - p(c).getLong("comeback_at", 0L) > 3 * DAY

    private fun softDue(c: Context): Boolean {
        val now = System.currentTimeMillis()
        val sp = p(c)
        if (now - sp.getLong("soft_dismissed_at", 0L) < 7 * DAY) return false
        val shown = sp.getString("soft_shown", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }
        if (shown.any { now - it < DAY }) return false
        return shown.count { now - it < 7 * DAY } < 3
    }

    private fun softShown(c: Context) {
        val now = System.currentTimeMillis()
        val keep = p(c).getString("soft_shown", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }.filter { now - it < 7 * DAY }
        p(c).edit().putString("soft_shown", (keep + now).joinToString(",")).apply()
    }

    private enum class Kind { WELCOME, COMEBACK, SOFT }

    @Composable
    fun Host(app: AppViewModel, user: UserDto?, paid: Boolean, browsing: Boolean, onPlans: () -> Unit) {
        val ctx = LocalContext.current
        var kind by remember { mutableStateOf<Kind?>(null) }
        var verifyOpen by remember { mutableStateOf(false) }
        var stripGone by remember { mutableStateOf(false) }

        // fresh facts (paid plan, email verified) once per sign-in
        LaunchedEffect(user?.id) { if (user != null) app.refreshUser() }

        // one dialog per app start, never over the reading / plans / sign-in screens
        LaunchedEffect(user?.id, paid, browsing) {
            if (user == null || paid || !browsing || shownThisStart || kind != null) return@LaunchedEffect
            if (welcomeDue(ctx)) { delay(900); if (!shownThisStart) { shownThisStart = true; kind = Kind.WELCOME }; return@LaunchedEffect }
            delay(5_000)                                         // wait for the fresh answer above; a paid person is never asked
            if (shownThisStart) return@LaunchedEffect
            if (comeBackDue(ctx)) { shownThisStart = true; kind = Kind.COMEBACK }
            else { delay(40_000); if (!shownThisStart && softDue(ctx)) { shownThisStart = true; kind = Kind.SOFT; softShown(ctx) } }
        }

        // the verify-email strip: a signed-in account whose email is not confirmed, over free content
        if (user != null && !user.emailVerified && browsing && !stripGone && kind == null && !verifyOpen) {
            Popup(alignment = Alignment.BottomCenter, offset = IntOffset(0, -with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.roundToPx() })) {   // dp, not pixels: the same place on every phone
                Row(
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().background(Color(0xFFFFF4D6), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Please verify your email to keep your account safe.", Modifier.weight(1f), color = Color(0xFF5B4300), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Verify", color = Color(0xFF0B2056), fontWeight = FontWeight.ExtraBold, modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { verifyOpen = true }.heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 14.dp))
                    Text("✕", color = Color(0xFF5B4300), modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Dismiss") { stripGone = true }.heightIn(min = 48.dp).widthIn(min = 40.dp).padding(horizontal = 8.dp, vertical = 14.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        if (verifyOpen && user != null) VerifyDialog(app, user, onClose = { verifyOpen = false })

        val first = user?.name?.trim()?.substringBefore(' ').orEmpty()
        when (kind) {
            Kind.WELCOME -> PlanDialog(
                title = if (first.isNotEmpty()) "Welcome, $first!" else "Welcome to SpaceBook!",
                body = "Your account is ready. Chapter 1 of every book is free. A plan opens every chapter, the full Tests Preps bank, Paper Studio and offline downloads. Open Plans to see the prices.",
                yes = "See the plans", no = "Maybe later",
                onYes = { p(ctx).edit().putLong("new_signup_at", 0L).apply(); kind = null; onPlans() },
                onNo = { p(ctx).edit().putLong("new_signup_at", 0L).apply(); kind = null },
            )
            Kind.COMEBACK -> PlanDialog(
                title = "Welcome back${if (first.isNotEmpty()) ", $first" else ""}!",
                body = "You are using the free part of SpaceBook. A plan opens every chapter, the whole Tests Preps bank and offline books, for the full year.",
                yes = "See the plans", no = "Not now",
                onYes = { p(ctx).edit().putLong("comeback_at", System.currentTimeMillis()).apply(); kind = null; onPlans() },
                onNo = { p(ctx).edit().putLong("comeback_at", System.currentTimeMillis()).apply(); kind = null },
            )
            Kind.SOFT -> PlanDialog(
                title = "Want every chapter?",
                body = "You have been reading free chapters. With a plan you can open all chapters, practise the full Tests Preps bank and download books to read offline.",
                yes = "See the plans", no = "No thanks",
                onYes = { kind = null; onPlans() },
                onNo = { p(ctx).edit().putLong("soft_dismissed_at", System.currentTimeMillis()).apply(); kind = null },
            )
            null -> Unit
        }
    }

    @Composable
    private fun PlanDialog(title: String, body: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit) {
        AlertDialog(
            onDismissRequest = onNo,
            title = { Text(title, fontWeight = FontWeight.ExtraBold) },
            text = { Text(body) },
            confirmButton = { Button(onClick = onYes, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF079F51))) { Text(yes, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = onNo) { Text(no) } },
        )
    }

    /** Verify the account's email: a 6-digit code is sent, then typed here. */
    @Composable
    private fun VerifyDialog(app: AppViewModel, user: UserDto, onClose: () -> Unit) {
        val scope = rememberCoroutineScope()
        var email by remember { mutableStateOf(user.email) }
        var sent by remember { mutableStateOf(false) }
        var code by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var msg by remember { mutableStateOf<String?>(null) }
        var bad by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!busy) onClose() },
            title = { Text("Verify your email", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!sent) {
                        Text("We will send a 6-digit code to this email.")
                        OutlinedTextField(email, { email = it.trim() }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    } else {
                        Text("Enter the 6-digit code we emailed to $email.")
                        OutlinedTextField(code, { v -> code = v.filter { it.isDigit() }.take(6) }, Modifier.fillMaxWidth(), label = { Text("Code") }, singleLine = true,
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, letterSpacing = 6.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    }
                    msg?.let { Text(it, color = if (bad) Color(0xFFB3261E) else Color(0xFF0F7A4C), fontSize = 13.sp) }
                }
            },
            confirmButton = {
                Button(enabled = !busy && (if (sent) code.length == 6 else email.contains("@")), onClick = {
                    busy = true; msg = null
                    scope.launch {
                        if (!sent) {
                            when (val r = app.sendEmailVerify(email)) {
                                is ApiResult.Failure -> { bad = true; msg = r.message }
                                is ApiResult.Success -> { sent = true; bad = false; msg = null }
                            }
                        } else {
                            when (val r = app.confirmEmailVerify(email, code)) {
                                is ApiResult.Failure -> { bad = true; msg = r.message }
                                is ApiResult.Success -> onClose()
                            }
                        }
                        busy = false
                    }
                }) { Text(if (sent) "Verify" else "Send code") }
            },
            dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text("Later") } },
        )
    }
}
