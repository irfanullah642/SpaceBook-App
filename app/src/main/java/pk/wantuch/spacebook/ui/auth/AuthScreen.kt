package pk.wantuch.spacebook.ui.auth

import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.theme.tl
import androidx.compose.foundation.background
import pk.wantuch.spacebook.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.domain.repository.AuthRepository
import pk.wantuch.spacebook.domain.repository.SyncRepository
import pk.wantuch.spacebook.ui.theme.Sb
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class AuthUi(
    val busy: Boolean = false,
    val error: String? = null,
    val signedIn: UserDto? = null,
    val guestEvents: Int = 0,
    /** a new account waiting for the emailed code: where it was sent, and (developer's server only) the code itself */
    val codeSentTo: String? = null,
    val devCode: String? = null,
    /** forgot password: where the reset code was sent */
    val resetSentTo: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val sync: SyncRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _ui = MutableStateFlow(AuthUi())
    val ui: StateFlow<AuthUi> = _ui.asStateFlow()

    /** [id]: the email or the WhatsApp number of the account */
    fun login(id: String, password: String) = run { auth.login(id, password) }

    /** Sign in with Google: [idToken] from Credential Manager; the server confirms it with Google. */
    fun googleLogin(idToken: String, name: String?, ref: String? = null) = run { auth.googleLogin(idToken, name, ref) }
    fun fail(message: String) { _ui.value = _ui.value.copy(error = message, busy = false) }

    /** Create account, step 1: check the details here, then the server emails a 6-digit code. */
    fun sendCode(name: String, email: String, whatsapp: String, password: String, confirm: String) {
        val problem = when {
            name.trim().length < 2 -> "Please enter your name"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Please enter a valid email address"
            whatsapp.filter { it.isDigit() }.length < 10 -> "Please enter your WhatsApp number (e.g. 03XX XXXXXXX)"
            password.length < 6 -> "Password must be at least 6 characters"
            password != confirm -> "The two passwords do not match"
            else -> null
        }
        if (problem != null) { _ui.value = _ui.value.copy(error = problem); return }
        if (_ui.value.busy) return
        _ui.value = _ui.value.copy(busy = true, error = null)
        viewModelScope.launch {
            when (val r = auth.sendSignupCode(email, name)) {
                is ApiResult.Failure -> _ui.value = _ui.value.copy(busy = false, error = r.message)
                is ApiResult.Success -> _ui.value = _ui.value.copy(busy = false, codeSentTo = r.value.masked ?: email.trim(), devCode = r.value.debugOtp)
            }
        }
    }

    /** Create account, step 2: the code from the email. */
    fun register(name: String, email: String, whatsapp: String, password: String, code: String, ref: String = "") = run {
        auth.register(name, email, whatsapp, password, code, ref).also {
            if (it is ApiResult.Success) pk.wantuch.spacebook.ui.Nudges.markNewSignup(context)   // the welcome plans dialog shows once
        }
    }

    /** Forgot password, step 1: the code goes to the account's email. */
    fun sendReset(email: String) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { _ui.value = _ui.value.copy(error = "Please enter the email of your account"); return }
        if (_ui.value.busy) return
        _ui.value = _ui.value.copy(busy = true, error = null)
        viewModelScope.launch {
            when (val r = auth.sendResetCode(email)) {
                is ApiResult.Failure -> _ui.value = _ui.value.copy(busy = false, error = r.message)
                is ApiResult.Success -> _ui.value = _ui.value.copy(busy = false, resetSentTo = r.value.masked ?: email.trim(), devCode = r.value.debugOtp)
            }
        }
    }

    /** Forgot password, step 2: code + new password, then signed in. */
    fun resetPassword(email: String, code: String, password: String, confirm: String) {
        when {
            code.length != 6 -> { _ui.value = _ui.value.copy(error = "Enter the 6-digit code from the email"); return }
            password.length < 6 -> { _ui.value = _ui.value.copy(error = "Password must be at least 6 characters"); return }
            password != confirm -> { _ui.value = _ui.value.copy(error = "The two passwords do not match"); return }
        }
        run { auth.resetPassword(email, code, password) }
    }

    fun leaveReset() { _ui.value = _ui.value.copy(resetSentTo = null, devCode = null, error = null) }

    /** back from the code to the details (to change the email or the number) */
    fun editDetails() { _ui.value = _ui.value.copy(codeSentTo = null, devCode = null, error = null) }

    private fun run(call: suspend () -> ApiResult<UserDto>) {
        if (_ui.value.busy) return
        val keep = _ui.value
        _ui.value = keep.copy(busy = true, error = null)
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Failure -> _ui.value = keep.copy(busy = false, error = r.message)
                is ApiResult.Success -> {
                    val guest = auth.guestEventCount()
                    _ui.value = AuthUi(signedIn = r.value, guestEvents = guest)
                    if (guest == 0) sync.scheduleSync()
                }
            }
        }
    }

    /** The student chose whether this phone's progress from before signing in joins the account. */
    fun resolveGuest(add: Boolean, userId: Int) = viewModelScope.launch {
        if (add) { auth.adoptGuestEvents(userId); sync.scheduleSync() }
        _ui.value = _ui.value.copy(guestEvents = 0)
    }

    fun clearError() { _ui.value = _ui.value.copy(error = null) }
}

/**
 * Sign in, the same three choices as the website's window (public/sb-signin.js): Login (email or WhatsApp number + password),
 * Create account (name, email, WhatsApp number, password; the email is checked with a 6-digit code) and Demo user (no account:
 * Chapter 1 of every book and 10 test MCQs; a free account gets Chapters 1 and 2 and 50 MCQs).
 */

@Composable
fun AuthScreen(onDone: () -> Unit, onBack: () -> Unit, vm: AuthViewModel = hiltViewModel(), startTab: Int = 0) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(startTab) }
    var ident by rememberSaveable { mutableStateOf("") }
    var whatsapp by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    var refCode by rememberSaveable { mutableStateOf(pk.wantuch.spacebook.referral.InstallRef.code(appCtx)) }
    var show by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var forgot by rememberSaveable { mutableStateOf(false) }

    val user = ui.signedIn
    if (user != null && ui.guestEvents > 0) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Add your progress?") },
            text = { Text("This phone has ${ui.guestEvents} saved ${if (ui.guestEvents == 1) "thing" else "things"} (study steps, bookmarks or notes) from before you signed in. Add them to your account?") },
            confirmButton = { TextButton(onClick = { vm.resolveGuest(true, user.id) }) { Text("Yes, add") } },
            dismissButton = { TextButton(onClick = { vm.resolveGuest(false, user.id) }) { Text("No, keep separate") } },
        )
    }
    androidx.compose.runtime.LaunchedEffect(user, ui.guestEvents) { if (user != null && ui.guestEvents == 0) onDone() }

    val navy = ti(0xFF0B2056)
    val green = Color(0xFF079F51)
    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF0785FF), unfocusedBorderColor = ti(0xFFCFE0F5),
        focusedContainerColor = ti(0xFFFFFFFF), unfocusedContainerColor = ti(0xFFFFFFFF),
        focusedTextColor = navy, unfocusedTextColor = navy, cursorColor = Color(0xFF0785FF),
        focusedLabelColor = Color(0xFF0785FF), unfocusedLabelColor = tl(0xFF4A5B7A, 0xFFB4C8E8), focusedPlaceholderColor = tl(0xFF7A8AA6, 0xFF93A8C9), unfocusedPlaceholderColor = tl(0xFF7A8AA6, 0xFF93A8C9),
    )
    val pwField: @Composable (String, String, (String) -> Unit) -> Unit = { label, value, set ->
        OutlinedTextField(
            value, set, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text(label) }, singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Lock, null) },
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton(onClick = { show = !show }) { Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide password" else "Show password") } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        )
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
        // the old picture is gone (Irfan, 2026-12): Spaco says hello instead, in the words of the tab that is open
        pk.wantuch.spacebook.ui.mascot.MascotCorner(
            if (tab == 1) pk.wantuch.spacebook.domain.mascot.MascotScreen.SIGNUP else pk.wantuch.spacebook.domain.mascot.MascotScreen.LOGIN,
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), size = 72.dp,
        )
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides navy) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 20.dp).fillMaxWidth()
                .background(ti(0xFFFFFFFF), RoundedCornerShape(24.dp)).padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Welcome to SpaceBook", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = navy, textAlign = TextAlign.Center)
            TabRow(selectedTabIndex = tab.coerceAtMost(1), containerColor = ti(0xFFEEF3FB), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))) {
                listOf("Login", "Create account").forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i; forgot = false; vm.clearError() }, text = { Text(t, fontWeight = FontWeight.SemiBold, maxLines = 1) })
                }
            }
            when {
                tab == 0 && forgot && ui.resetSentTo == null -> {
                    Text("Enter the email of your account. We will email you a 6-digit code to set a new password.", textAlign = TextAlign.Center)
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text("Email") }, singleLine = true,
                        placeholder = { Text("you@example.com") }, leadingIcon = { Icon(Icons.Rounded.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done))
                    ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.sendReset(email) }, enabled = !ui.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1554E0)),
                    ) {
                        if (ui.busy) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Send reset code", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    TextButton(onClick = { forgot = false; vm.clearError() }) { Text("Back to Login") }
                }
                tab == 0 && forgot -> {
                    Text("If ${ui.resetSentTo} has a SpaceBook account, a 6-digit code is on its way. It is valid for 10 minutes; check Spam too.", color = Color(0xFF0F7A4C), textAlign = TextAlign.Center)
                    ui.devCode?.takeIf { pk.wantuch.spacebook.BuildConfig.DEBUG }?.let { Text("Test server: no mail sender is set up yet, so the code is shown here: $it", style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFFFF7DF), RoundedCornerShape(8.dp)).padding(8.dp)) }
                    OutlinedTextField(code, { v -> code = v.filter { it.isDigit() }.take(6) }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors,
                        label = { Text("Code from the email") }, singleLine = true, textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center, letterSpacing = 6.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next))
                    pwField("New password (at least 6 characters)", password) { password = it }
                    pwField("Confirm new password", confirm) { confirm = it }
                    ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.resetPassword(email, code, password, confirm) }, enabled = !ui.busy && code.length == 6,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape, colors = ButtonDefaults.buttonColors(containerColor = green),
                    ) {
                        if (ui.busy) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Set new password and log in", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { code = ""; vm.leaveReset() }) { Text("Change email") }
                        TextButton(onClick = { code = ""; vm.sendReset(email) }, enabled = !ui.busy) { Text("Send the code again") }
                    }
                }
                tab == 0 -> {
                    GoogleButton(vm, ui.busy)
                    Text("or with your email", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        ident, { ident = it }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text("Email") }, singleLine = true,
                        placeholder = { Text("you@example.com or 03xx xxxxxxx") }, leadingIcon = { Icon(Icons.Rounded.Person, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    )
                    pwField("Password", password) { password = it }
                    ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.login(ident, password) }, enabled = !ui.busy && ident.isNotBlank() && password.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1554E0)),
                    ) {
                        if (ui.busy) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Login", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    // straight in as the demo user, like the website's landing page (Irfan, 2026-11-22): Home opens on the Study & Test Hub
                    androidx.compose.material3.OutlinedButton(
                        onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp), shape = fieldShape,
                        border = androidx.compose.foundation.BorderStroke(2.dp, green),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = green),
                    ) {
                        Icon(Icons.Rounded.Person, null)
                        Text("Login as Demo user", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
                    }
                    TextButton(onClick = { forgot = true; password = ""; confirm = ""; code = ""; if ('@' in ident) email = ident.trim(); vm.leaveReset() }) { Text("Forgot password?") }
                    TextButton(onClick = { tab = 1; vm.clearError() }) { Text("New here? Create an account") }
                }
                tab == 1 && ui.codeSentTo == null -> {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text("Full name") }, singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Person, null) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text("Email") }, singleLine = true,
                        placeholder = { Text("you@example.com") }, leadingIcon = { Icon(Icons.Rounded.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
                    OutlinedTextField(whatsapp, { whatsapp = it }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors, label = { Text("WhatsApp mobile number") }, singleLine = true,
                        placeholder = { Text("03xx xxxxxxx") }, leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next))
                    pwField("Password (at least 6 characters)", password) { password = it }
                    pwField("Confirm password", confirm) { confirm = it }
                    OutlinedTextField(refCode, { v -> refCode = v.filter { it.isLetterOrDigit() }.take(20).uppercase() }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors,
                        label = { Text("Referral code (optional)") }, singleLine = true,
                        supportingText = { Text("If a friend or teacher gave you a code, enter it here") })
                    ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.sendCode(name, email, whatsapp, password, confirm) }, enabled = !ui.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape, colors = ButtonDefaults.buttonColors(containerColor = green),
                    ) {
                        if (ui.busy) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Send verification code", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    TextButton(onClick = { tab = 0; vm.clearError() }) { Text("Already have an account? Login") }
                }
                tab == 1 -> {
                    Text("We emailed a 6-digit code to ${ui.codeSentTo}. It is valid for 10 minutes.", color = Color(0xFF0F7A4C), textAlign = TextAlign.Center)
                    ui.devCode?.takeIf { pk.wantuch.spacebook.BuildConfig.DEBUG }?.let { Text("Test server: no mail sender is set up yet, so the code is shown here: $it", style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFFFF7DF), RoundedCornerShape(8.dp)).padding(8.dp)) }
                    OutlinedTextField(code, { v -> code = v.filter { it.isDigit() }.take(6) }, Modifier.fillMaxWidth(), shape = fieldShape, colors = fieldColors,
                        label = { Text("Verification code") }, singleLine = true, textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center, letterSpacing = 6.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done))
                    ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.register(name, email, whatsapp, password, code, refCode) }, enabled = !ui.busy && code.length == 6,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape, colors = ButtonDefaults.buttonColors(containerColor = green),
                    ) {
                        if (ui.busy) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Verify and create account", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { code = ""; vm.editDetails() }) { Text("Change details") }
                        TextButton(onClick = { code = ""; vm.sendCode(name, email, whatsapp, password, confirm) }, enabled = !ui.busy) { Text("Send the code again") }
                    }
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanBox("Demo user", listOf("Chapter 1 of every book", "10 test MCQs", "No account needed"), ti(0xFFF2FBF6), Color(0xFF9FDCBF), Modifier.weight(1f))
                        PlanBox("Free account", listOf("Chapters 1 and 2 of every book", "50 test MCQs", "Progress saved to your account"), ti(0xFFFFFFFF), ti(0xFFE3EBF7), Modifier.weight(1f))
                    }
                    Text("As a demo user your progress stays on this phone only.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Button(
                        onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(containerColor = green),
                    ) { Text("Continue as demo user", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
                    TextButton(onClick = { tab = 1; vm.clearError() }) { Text("Create a free account instead") }
                }
            }
            HorizontalDivider(color = ti(0xFFD5E2F2))
            Text("By continuing you agree to our Terms of Service and Privacy Policy (in Me).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        }
    }
}

@Composable
private fun PlanBox(title: String, items: List<String>, fill: Color, line: Color, modifier: Modifier) {
    Column(modifier.background(fill, RoundedCornerShape(12.dp)).border(1.5.dp, line, RoundedCornerShape(12.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.Bold, color = ti(0xFF0B2056))
        items.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
    }
}

/** "Continue with Google": Credential Manager shows the phone's Google accounts; the ID token goes to the server (api/auth.php social_login). */
@androidx.compose.runtime.Composable
private fun GoogleButton(vm: AuthViewModel, busy: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.material3.OutlinedButton(
        onClick = {
            scope.launch {
                try {
                    val option = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
                    val request = androidx.credentials.GetCredentialRequest.Builder().addCredentialOption(option).build()
                    val result = androidx.credentials.CredentialManager.create(context).getCredential(context, request)
                    val cred = result.credential
                    if (cred is androidx.credentials.CustomCredential && cred.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val g = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(cred.data)
                        vm.googleLogin(g.idToken, g.displayName, pk.wantuch.spacebook.referral.InstallRef.code(context))
                    } else vm.fail("Google sign-in did not work. Please try again.")
                } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
                    // The person closed the Google window, OR Google refused after the account was picked (Android reports error 16 / a wrong signing key as "cancelled").
                    // Saying nothing looked like a silent failure, so say what to do.
                    android.util.Log.w("SpaceBookGoogle", "cancelled: " + e.message)
                    vm.fail("Google sign-in was cancelled. If you chose an account and came back here, use your email and password for now and tell us - this app copy may not be registered with Google yet.")
                } catch (e: androidx.credentials.exceptions.NoCredentialException) {
                    vm.fail("No Google account found on this phone. Add one in Settings, or use your email and password.")
                } catch (e: Exception) {
                    vm.fail("Google sign-in did not work. Please try again.")
                }
            }
        },
        enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, ti(0xFFDADCE0)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ti(0xFFFFFFFF), contentColor = ti(0xFF1F2937)),
    ) {
        Text("G", color = Color(0xFF4285F4), fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text("Continue with Google", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
    }
}

/** The Firebase project's web client (google-services.json client_type 3): the ID token is made for it, and the server accepts it (GOOGLE_CLIENT_ID_APP). */
private const val WEB_CLIENT_ID = "710444729724-nv3f81t5piakuseqdqkamsipfq2k71vp.apps.googleusercontent.com"
