package pk.wantuch.spacebook.ui.plans

import pk.wantuch.spacebook.ui.components.SbIcons
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.billing.PlanChoice
import pk.wantuch.spacebook.billing.PlayBilling
import pk.wantuch.spacebook.data.remote.ApiResult
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.SalePlansDto
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.ui.AppViewModel
import javax.inject.Inject

@HiltViewModel
class PlansViewModel @Inject constructor(private val api: ApiService, private val json: Json, val billing: PlayBilling) : ViewModel() {
    private val _plans = MutableStateFlow<SalePlansDto?>(null)
    val plans: StateFlow<SalePlansDto?> = _plans.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun load() {
        _error.value = null
        billing.loadProducts()
        viewModelScope.launch {
            when (val r = apiCall(json) { api.salePlans() }) {
                is ApiResult.Success -> _plans.value = r.value
                is ApiResult.Failure -> _error.value = if (r.offline) "No internet. Connect to see the plans." else r.message
            }
        }
    }
}

/**
 * The plans inside the app: Student (one class) and Teacher (up to 8 subjects), bought with Google Play only ([PlayBilling]).
 * Prices come from Google Play; a plan whose product is not in Google Play yet says so and cannot be bought.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlansScreen(app: AppViewModel, startClass: String, startSubject: String, startPlan: String, onBack: () -> Unit, onSignIn: () -> Unit, vm: PlansViewModel = hiltViewModel()) {
    val state by app.state.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val data by vm.plans.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val products by vm.billing.products.collectAsStateWithLifecycle()
    val playLoaded by vm.billing.loaded.collectAsStateWithLifecycle()
    val status by vm.billing.status.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    LaunchedEffect(Unit) { vm.load(); vm.billing.clearStatus() }

    var plan by remember { mutableStateOf(startPlan.ifBlank { if (startSubject.isNotBlank() && startClass.isBlank()) "teacher" else "student" }) }
    var cls by remember { mutableStateOf(startClass) }
    var teacherClass by remember { mutableStateOf(startClass) }
    val subjects = remember { mutableStateListOf<String>().apply { if (startSubject.isNotBlank()) add(startSubject) } }
    /** the purchase waiting for the parental gate (the plan chosen and the account), null when no gate is open */
    var gate by remember { mutableStateOf<Pair<PlanChoice, Int>?>(null) }
    gate?.let { (choice, uid) ->
        ParentalGate(
            onPass = { gate = null; activity?.let { vm.billing.buy(it, choice, uid) } },
            onCancel = { gate = null },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Plans") }, navigationIcon = { IconButton(onClick = onBack) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        val d = data
        if (d == null) {
            Column(Modifier.fillMaxSize().padding(pad).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = { vm.load() }, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                } else CircularProgressIndicator()
            }
            return@Scaffold
        }
        val current = d.plans.firstOrNull { it.id == plan } ?: d.plans.firstOrNull()
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // my plans
            val mine = if (state.user != null) entitlements.subscriptions else emptyList()
            if (mine.isNotEmpty()) item {
                Surface(shape = MaterialTheme.shapes.large, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("My plans", style = MaterialTheme.typography.titleMedium)
                        mine.forEach { p ->
                            Text(p.label, style = MaterialTheme.typography.titleSmall)
                            Text((if (p.status == "active") "Active" else if (p.status == "suspended") "Suspended" else "Ended") + (p.expiresAt?.take(10)?.let { " · ends $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = if (p.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    d.plans.forEachIndexed { i, p ->
                        SegmentedButton(selected = plan == p.id, onClick = { plan = p.id }, shape = SegmentedButtonDefaults.itemShape(i, d.plans.size)) { Text(p.title) }
                    }
                }
            }
            if (current != null) item {
                Surface(shape = MaterialTheme.shapes.large, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(current.title, style = MaterialTheme.typography.titleLarge)
                        Text((vm.billing.price(current.id) ?: "PKR ${current.price}") + " · " + current.duration, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(current.tagline, style = MaterialTheme.typography.bodyMedium)
                        current.includes.forEach { Text("✓ $it", style = MaterialTheme.typography.bodyMedium) }
                        current.excludes.forEach { Text("✗ $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        if (current.notice.isNotBlank()) Text(current.notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (current?.pick == "class") item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Choose your class", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.classes.forEach { c -> FilterChip(selected = cls == c.id, onClick = { cls = c.id }, label = { Text(c.name) }) }
                    }
                }
            }
            if (current?.pick == "subjects") item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Choose up to ${current.maxSubjects} subjects (${subjects.size} chosen)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.classes.forEach { c -> FilterChip(selected = teacherClass == c.id, onClick = { teacherClass = c.id }, label = { Text(c.name) }) }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.subjects.filter { it.cls == teacherClass }.forEach { s ->
                            val on = s.id in subjects
                            FilterChip(selected = on, onClick = { if (on) subjects.remove(s.id) else if (subjects.size < current.maxSubjects) subjects.add(s.id) }, label = { Text(s.name) })
                        }
                    }
                    if (subjects.isNotEmpty()) Text("Chosen: " + subjects.mapNotNull { id -> d.subjects.firstOrNull { it.id == id }?.let { "${it.name} (${d.classes.firstOrNull { c -> c.id == it.cls }?.name ?: it.cls})" } }.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                // a debug build shows the button even before the products exist in Play Console, to try the parental gate (buy() then says "not available yet")
                val productThere = current != null && (PlayBilling.PRODUCTS[current.id]?.let { it in products } == true || pk.wantuch.spacebook.BuildConfig.DEBUG)
                val chosen = current != null && (if (current.pick == "class") cls.isNotBlank() else subjects.isNotEmpty())
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        state.user == null -> Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("Sign in to buy a plan") }
                        !playLoaded -> Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(20.dp)); Text("  Connecting to Google Play…") }
                        !productThere -> Text("This plan is not available in Google Play yet. Please check again soon.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> Button(
                            enabled = chosen && status !is PlayBilling.Status.Working && activity != null,
                            onClick = {
                                val u = state.user ?: return@Button
                                val c = current ?: return@Button
                                // Families policy: a parent or guardian answers the gate before Google Play opens
                                gate = PlanChoice(c.id, if (c.pick == "class") cls else null, if (c.pick == "subjects") subjects.toList() else emptyList()) to u.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (chosen) "Buy with Google Play" else if (current?.pick == "class") "Choose a class first" else "Choose subjects first") }
                    }
                    when (val s = status) {
                        is PlayBilling.Status.Working -> Text("Confirming your purchase…", style = MaterialTheme.typography.bodyMedium)
                        is PlayBilling.Status.Done -> Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        is PlayBilling.Status.Failed -> Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        else -> {}
                    }
                    if (state.user != null) OutlinedButton(onClick = { vm.billing.restore() }, modifier = Modifier.fillMaxWidth()) { Text("Restore purchases") }
                    Text("Payments are handled by Google Play. A plan lasts until the end of the session shown above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("👪 Ask a parent or guardian before buying. Payments are made through Google Play.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text("خریدنے سے پہلے والدین یا سرپرست سے پوچھیں۔ ادائیگی گوگل پلے کے ذریعے ہوتی ہے۔", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

/**
 * Google Play Families policy: before a purchase starts, a check a young child cannot easily pass. A new random multiplication
 * (6 to 12 × 6 to 12) each time; three wrong answers close the dialog. Nothing is bought here: a right answer only opens Google Play.
 */
@Composable
internal fun ParentalGate(onPass: () -> Unit, onCancel: () -> Unit) {
    fun ask() = (6..12).random() to (6..12).random()
    var q by remember { mutableStateOf(ask()) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(0) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Ask a parent or guardian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A parent or guardian must answer this before buying.", style = MaterialTheme.typography.bodyMedium)
                Text("خریداری سے پہلے والدین یا سرپرست یہ سوال حل کریں۔", style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.fillMaxWidth())
                Text("What is ${q.first} × ${q.second}?", style = MaterialTheme.typography.titleLarge)
                androidx.compose.material3.OutlinedTextField(
                    value = answer, onValueChange = { v -> answer = v.filter { it.isDigit() }.take(4) }, singleLine = true,
                    label = { Text("Answer") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (wrong > 0) Text("That is not right. ${3 - wrong} ${if (3 - wrong == 1) "try" else "tries"} left.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = answer.isNotEmpty(), onClick = {
                if (answer.toIntOrNull() == q.first * q.second) onPass()
                else {
                    wrong += 1
                    if (wrong >= 3) onCancel() else { q = ask(); answer = "" }
                }
            }) { Text("Continue") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}
