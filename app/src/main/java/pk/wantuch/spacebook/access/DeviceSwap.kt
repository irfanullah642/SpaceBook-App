package pk.wantuch.spacebook.access

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.DeviceDto
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.domain.repository.AuthRepository
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

/**
 * Moving the account to this phone by an email code, and "My devices" (2026-12-04). Same rules and wording as the website
 * (app/Domain/Identity/DeviceSwap.php on the server): 2 phones + 3 computers per account, the person removes an old one, a 6-digit code
 * goes to the account email, two moves per 30 days; for the rare case a review request goes to support by email. No WhatsApp.
 */
@Serializable
data class SwapHolderDto(val ref: String = "", val kind: String = "", val label: String = "", val status: String = "", val since: String? = null, val lastSeen: String? = null)

/** What the server offers a stopped device (inside the device_limit answer). [ticket] is empty when the person is already signed in. */
@Serializable
data class SwapOfferDto(
    val ticket: String = "",
    val kind: String = "",
    val holders: List<SwapHolderDto> = emptyList(),
    val email: String = "",
    val hasEmail: Boolean = true,
    val left: Int = 0,
    val max: Int = 2,
    val canReview: Boolean = false,
    val support: String = "",
)

@Serializable
data class SwapSendBody(val ticket: String = "")

@Serializable
data class SwapConfirmBody(
    val ticket: String = "",
    val code: String = "",
    val ref: String = "",
    @SerialName("want_device") val wantDevice: Boolean = true,
    @SerialName("device_name") val deviceName: String = "SpaceBook Android",
)

@Serializable
data class SwapReviewBody(val ticket: String = "", val ref: String = "", val reason: String = "")

@Serializable
data class DeviceRemoveBody(val ref: String = "")

/** One answer type for send / confirm / review / remove (the fields that do not apply stay empty). */
@Serializable
data class SwapReply(
    val ok: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val email: String? = null,
    val removed: String? = null,
    val left: Int? = null,
    val user: UserDto? = null,
    val device: DeviceDto? = null,
)

@Serializable
data class MyDevicesDto(
    val ok: Boolean = false,
    val devices: List<SwapHolderDto> = emptyList(),
    val current: String = "",
    val left: Int = 0,
    val max: Int = 2,
    val canReview: Boolean = false,
    val policy: Map<String, Int> = emptyMap(),
)

data class SwapUi(val busy: Boolean = false, val sent: Boolean = false, val message: String = "", val bad: Boolean = false, val done: Boolean = false)

@HiltViewModel
class DeviceSwapViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val api: ApiService,
    private val ents: EntitlementsRepository,
    private val json: Json,
) : ViewModel() {
    private val _ui = MutableStateFlow(SwapUi())
    val ui: StateFlow<SwapUi> = _ui.asStateFlow()

    fun reset() { _ui.value = SwapUi() }

    private fun fail(r: ApiResult.Failure) {
        _ui.value = _ui.value.copy(busy = false, bad = true, message = if (r.offline) "Cannot reach SpaceBook right now. Check your internet and try again." else r.message)
    }

    fun send(ticket: String) = viewModelScope.launch {
        _ui.value = _ui.value.copy(busy = true, message = "", bad = false)
        when (val r = apiCall(json) { api.deviceSwapSend(SwapSendBody(ticket)) }) {
            is ApiResult.Failure -> fail(r)
            is ApiResult.Success -> _ui.value = if (r.value.ok) SwapUi(sent = true, message = r.value.message ?: "We sent a 6-digit code to your email.")
            else _ui.value.copy(busy = false, bad = true, message = r.value.error ?: "Could not send the code. Try again.")
        }
    }

    fun confirm(ticket: String, code: String, ref: String) = viewModelScope.launch {
        _ui.value = _ui.value.copy(busy = true, message = "", bad = false)
        when (val r = auth.swapDevice(ticket, code.filter { it.isDigit() }, ref)) {
            is ApiResult.Failure -> fail(r)
            is ApiResult.Success -> {
                if (ticket.isBlank()) ents.refresh()                       // already signed in on this phone: the warning goes, the plan answer is read again
                _ui.value = SwapUi(done = true, message = "Done. This device is now on your account.")
            }
        }
    }

    fun review(ticket: String, ref: String, reason: String) = viewModelScope.launch {
        _ui.value = _ui.value.copy(busy = true, message = "", bad = false)
        when (val r = apiCall(json) { api.deviceSwapReview(SwapReviewBody(ticket, ref, reason)) }) {
            is ApiResult.Failure -> fail(r)
            is ApiResult.Success -> _ui.value = _ui.value.copy(busy = false, bad = !r.value.ok, message = if (r.value.ok) (r.value.message ?: "Sent. We will reply to your email.") else (r.value.error ?: "Could not send. Try again."))
        }
    }
}

/** "My devices" of a signed-in person: the list and removing one that is no longer used. */
@HiltViewModel
class MyDevicesViewModel @Inject constructor(private val api: ApiService, private val json: Json) : ViewModel() {
    data class State(val loading: Boolean = true, val data: MyDevicesDto? = null, val message: String = "", val bad: Boolean = false, val busyRef: String = "")

    private val _s = MutableStateFlow(State())
    val s: StateFlow<State> = _s.asStateFlow()

    fun load() = viewModelScope.launch {
        _s.value = _s.value.copy(loading = true)
        when (val r = apiCall(json) { api.myDevices() }) {
            is ApiResult.Failure -> _s.value = State(loading = false, message = if (r.offline) "Cannot reach SpaceBook right now. Check your internet and try again." else r.message, bad = true)
            is ApiResult.Success -> _s.value = State(loading = false, data = r.value, message = _s.value.message, bad = _s.value.bad)
        }
    }

    fun remove(ref: String) = viewModelScope.launch {
        _s.value = _s.value.copy(busyRef = ref, message = "")
        when (val r = apiCall(json) { api.deviceRemove(DeviceRemoveBody(ref)) }) {
            is ApiResult.Failure -> _s.value = _s.value.copy(busyRef = "", message = if (r.offline) "Cannot reach SpaceBook right now. Check your internet and try again." else r.message, bad = true)
            is ApiResult.Success -> {
                _s.value = _s.value.copy(busyRef = "", message = if (r.value.ok) "Device removed. You can now sign in on a new one." else (r.value.error ?: "Could not remove it."), bad = !r.value.ok)
                if (r.value.ok) load()
            }
        }
    }
}

/** "3 days ago" from the server's ISO time (java.time is not used: minSdk 24 without desugaring). */
internal fun agoText(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val t = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(iso.take(19))?.time
    }.getOrNull() ?: return ""
    val days = ((System.currentTimeMillis() - t) / 86_400_000L).toInt()
    return when {
        days <= 0 -> "used today"
        days == 1 -> "used yesterday"
        else -> "used $days days ago"
    }
}

private val REASONS = listOf("My %s was lost or stolen", "My %s is broken", "I changed my %s", "Other")

/** The swap part of the device-limit window: choose the old device, get the code by email, confirm. */
@Composable
internal fun SwapSection(s: SwapOfferDto, onDone: () -> Unit, vm: DeviceSwapViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val place = if (s.kind == "pc") "computer" else "phone"
    var pick by remember(s.ticket) { mutableStateOf(s.holders.firstOrNull()?.ref.orEmpty()) }
    var code by remember(s.ticket) { mutableStateOf("") }
    var why by remember(s.ticket) { mutableStateOf(0) }
    var review by remember(s.ticket) { mutableStateOf(false) }
    LaunchedEffect(s.ticket) { vm.reset() }
    LaunchedEffect(ui.done) {
        if (ui.done) {
            android.widget.Toast.makeText(ctx, ui.message, android.widget.Toast.LENGTH_LONG).show()
            onDone()
        }
    }
    val canSend = s.hasEmail && s.left > 0 && s.holders.isNotEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (s.holders.isNotEmpty()) {
            Text("Remove the $place you no longer use", fontWeight = FontWeight.Bold)
            s.holders.forEach { h ->
                Row(Modifier.fillMaxWidth().clickable(enabled = !ui.busy) { pick = h.ref }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = pick == h.ref, onClick = { pick = h.ref }, enabled = !ui.busy)
                    Column {
                        Text((if (h.kind == "pc") "💻 " else "📱 ") + h.label, fontWeight = FontWeight.SemiBold)
                        Text(agoText(h.lastSeen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (!s.hasEmail) Text("There is no email on this account.", fontWeight = FontWeight.SemiBold)
        else if (s.left < 1) Text("You already moved devices ${s.max} times in the last 30 days.", fontWeight = FontWeight.SemiBold)
        if (canSend) {
            if (!ui.sent) {
                Button(onClick = { vm.send(s.ticket) }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) { Text("Send a code to ${s.email}") }
            } else {
                OutlinedTextField(value = code, onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) }, singleLine = true, label = { Text("6-digit code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.confirm(s.ticket, code, pick) }, enabled = !ui.busy && code.length == 6 && pick.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Remove it and sign me in") }
                TextButton(onClick = { vm.send(s.ticket) }, enabled = !ui.busy) { Text("Send a new code") }
            }
            Text("You can move devices ${s.left} more time${if (s.left == 1) "" else "s"} in the next 30 days.", style = MaterialTheme.typography.bodySmall)
        }
        if (ui.busy) Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Please wait…", style = MaterialTheme.typography.bodySmall) }
        if (ui.message.isNotBlank() && !ui.done) Text(ui.message, color = if (ui.bad) Color(0xFFB91C1C) else Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
        // the rare case: the email cannot be opened (or the monthly limit is used): the request goes to support by email
        if (s.canReview) {
            TextButton(onClick = { review = !review }) { Text(if (review) "Hide" else "I cannot open that email") }
            if (review) {
                Text("Send for review", fontWeight = FontWeight.Bold)
                Text("Our team will look at it and reply to your email.", style = MaterialTheme.typography.bodySmall)
                REASONS.forEachIndexed { i, r ->
                    Row(Modifier.fillMaxWidth().clickable { why = i }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = why == i, onClick = { why = i })
                        Text(r.format(place))
                    }
                }
                OutlinedButton(onClick = { vm.review(s.ticket, pick, REASONS[why].format(place)) }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) { Text("Send for review") }
            }
        } else if (s.support.isNotBlank() && (!canSend || s.left < 1)) {
            Text("Please email our support team at ${s.support}.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The "My devices" window (Me → My devices): the account's devices and removing one that is no longer used. */
@Composable
fun MyDevicesDialog(onClose: () -> Unit, vm: MyDevicesViewModel = hiltViewModel()) {
    val st by vm.s.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<SwapHolderDto?>(null) }
    LaunchedEffect(Unit) { vm.load() }
    val d = st.data
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("My devices", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (st.loading && d == null) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                if (d != null) {
                    Text("Your account works on ${d.policy["mobile"] ?: 2} phones (the app and the browsers of one phone count as one) and ${d.policy["pc"] ?: 3} computers (all browsers of one computer count as one).", style = MaterialTheme.typography.bodySmall)
                    if (d.devices.isEmpty()) Text("No device is registered yet.")
                    d.devices.forEach { h ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text((if (h.kind == "pc") "💻 " else "📱 ") + h.label + if (h.ref == d.current) "  (this device)" else "", fontWeight = FontWeight.SemiBold)
                                Text(agoText(h.lastSeen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (h.ref != d.current) TextButton(onClick = { confirm = h }, enabled = st.busyRef.isEmpty()) {
                                Text(if (st.busyRef == h.ref) "Removing…" else "Remove", color = Color(0xFFB91C1C))
                            }
                        }
                    }
                    Text("You can move devices ${d.left} more time${if (d.left == 1) "" else "s"} in the next 30 days. Removing a device you no longer use makes room for a new one.", style = MaterialTheme.typography.bodySmall)
                }
                if (st.message.isNotBlank()) Text(st.message, color = if (st.bad) Color(0xFFB91C1C) else Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
    confirm?.let { h ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Remove this device?") },
            text = { Text("${h.label} will be signed out of SpaceBook. You can sign in on it again later if a place is free.") },
            confirmButton = { TextButton(onClick = { val r = h.ref; confirm = null; vm.remove(r) }) { Text("Remove", color = Color(0xFFB91C1C)) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
}
