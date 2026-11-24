package pk.wantuch.spacebook.access

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.security.MessageDigest

/**
 * One computer + one mobile per account with a paid plan (the server decides: App\Domain\Identity\DeviceGuard).
 * The app tells the server which phone it is (X-SB-Device: a SHA-256 of this phone's Android ID for this app, the same after a
 * reinstall, never the advertising ID). When the server stops a sign-in or a paid answer on a third device, [DeviceLimitBus] gets the
 * warning and [DeviceLimitDialog] shows it over every screen, in English and Urdu, with the WhatsApp button (same text as the website).
 */
object DeviceId {
    @SuppressLint("HardwareIds")
    fun of(ctx: Context): String {
        val android = runCatching { Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) }.getOrNull().orEmpty()
        val seed = if (android.isNotBlank() && android != "9774d56d682e549c") android else ctx.getSharedPreferences("spacebook_store", Context.MODE_PRIVATE)
            .let { p -> p.getString("device_seed", null) ?: java.util.UUID.randomUUID().toString().also { p.edit().putString("device_seed", it).apply() } }
        val d = MessageDigest.getInstance("SHA-256").digest(("spacebook|" + ctx.packageName + "|" + seed).toByteArray())
        return d.joinToString("") { "%02x".format(it) }
    }

    fun name(): String = (android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + android.os.Build.MODEL).trim().take(60)
}

@Serializable
data class RegDeviceDto(val kind: String = "", val label: String = "", val status: String = "", val since: String? = null, val lastSeen: String? = null, val extra: Boolean = false)

@Serializable
data class DeviceLimitDto(
    val reason: String = "",
    val title: String = "",
    val message: String = "",
    val titleUr: String = "",
    val messageUr: String = "",
    val kind: String = "",
    val thisDevice: String = "",
    val requestRef: String = "",
    val requestPending: Boolean = false,
    val devices: List<RegDeviceDto> = emptyList(),
    val policy: Map<String, Int> = emptyMap(),
    val whatsapp: String = "",
    val accountId: Int = 0,
)

@Serializable
data class DeviceLimitAnswer(val code: String = "", val deviceLimit: DeviceLimitDto? = null)

object DeviceLimitBus {
    private val _current = MutableStateFlow<DeviceLimitDto?>(null)
    val current: StateFlow<DeviceLimitDto?> = _current.asStateFlow()
    private var shownKey = ""

    /** A new warning (the same one is shown once until it changes). */
    fun post(d: DeviceLimitDto?) {
        if (d == null) return
        val key = d.reason + "|" + d.requestRef
        if (key == shownKey && _current.value == null) return
        shownKey = key
        _current.value = d
    }

    fun dismiss() { _current.value = null }
}

@Composable
fun DeviceLimitHost() {
    val d by DeviceLimitBus.current.collectAsStateWithLifecycle()
    d?.let { DeviceLimitDialog(it) { DeviceLimitBus.dismiss() } }
}

@Composable
fun DeviceLimitDialog(d: DeviceLimitDto, onClose: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("⚠️ " + d.title, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(d.message, style = MaterialTheme.typography.bodyMedium)
                Surface(color = Color(0x22F59E0B), shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.padding(10.dp).fillMaxWidth()) {
                        Text(d.titleUr, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl))
                        Text(d.messageUr, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl, lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.4f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("💻 ${d.policy["pc"] ?: 1} PC", style = MaterialTheme.typography.labelLarge)
                    Text("📱 ${d.policy["mobile"] ?: 1} mobile", style = MaterialTheme.typography.labelLarge)
                }
                if (d.devices.isNotEmpty()) {
                    Text("Registered devices on this account:", fontWeight = FontWeight.SemiBold)
                    d.devices.forEach { Text((if (it.kind == "pc") "💻 " else "📱 ") + it.label, style = MaterialTheme.typography.bodySmall) }
                }
                if (d.thisDevice.isNotBlank()) Text("This device: ${d.thisDevice}" + (if (d.requestRef.isNotBlank()) " · request ${d.requestRef}" + (if (d.requestPending) " (waiting for approval)" else "") else ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Changed or lost your phone? Our team can move your plan to the new device. Write to us on WhatsApp.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            if (d.whatsapp.isNotBlank()) Button(
                onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(d.whatsapp)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
            ) { Text("Contact on WhatsApp") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}
