package pk.wantuch.spacebook.ui.me

import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.BuildConfig
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.model.splitTitle
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.components.EmptyState
import pk.wantuch.spacebook.ui.components.SubjectAvatar
import pk.wantuch.spacebook.ui.theme.Sb
import javax.inject.Inject

// SavedViewModel now lives in SavedViewModel.kt and depends on the domain's use-cases only.

@Composable
fun MeScreen(app: AppViewModel, onSignIn: () -> Unit, onSaved: () -> Unit, onSettings: () -> Unit, onOffline: () -> Unit, onAccount: () -> Unit = {}, onPlans: () -> Unit = {}, onMyPlans: () -> Unit = {}, onPrivacy: () -> Unit = {}, onTerms: () -> Unit = {}, onContact: () -> Unit = {}, onAbout: () -> Unit = {}, onAffiliate: () -> Unit = {}) {
    val state by app.state.collectAsStateWithLifecycle()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf(false) }
    var signingOut by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    MeContent(state.user, state.coins, catalog?.classes.orEmpty(), state.classId, onPickClass = { app.setClass(it) }, onSignIn = onSignIn, onSignOut = { signingOut = true }, onSaved = onSaved, onSettings = onSettings, onOffline = onOffline, onAccount = onAccount,
        plans = if (state.user != null) entitlements.subscriptions else emptyList(), pendingPayments = 0, onPlans = onPlans, onMyPlans = onMyPlans, onPrivacy = onPrivacy, onTerms = onTerms, onContact = onContact, onAbout = onAbout,
        onDeleteAccount = { deleting = true }, onAffiliate = onAffiliate, onDevices = { devices = true })
    if (devices) pk.wantuch.spacebook.access.MyDevicesDialog(onClose = { devices = false })
    if (signingOut) androidx.compose.material3.AlertDialog(
        onDismissRequest = { signingOut = false },
        title = { Text("Sign out?") },
        text = { Text("You can sign in again any time. Downloaded books stay on this phone.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { signingOut = false; app.logout() }) { Text("Sign out") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { signingOut = false }) { Text("Cancel") } },
    )
    val user = state.user
    if (deleting && user != null) DeleteAccountDialog(
        hasPassword = user.hasPassword,
        onDismiss = { deleting = false },
        onDelete = { pw, word, result ->
            app.deleteAccount(pw, word) { err ->
                result(err)
                if (err == null) {
                    deleting = false
                    android.widget.Toast.makeText(context, "Your SpaceBook account and its data were deleted.", android.widget.Toast.LENGTH_LONG).show()
                    onSignIn()
                }
            }
        },
    )
}

/**
 * "Delete my account" (Google Play account deletion): what is deleted, then the password (or DELETE typed, for an account made with
 * Google / Facebook). The server deletes everything (app/Domain/Identity/AccountDeletion.php); the phone then forgets the account.
 */
@Composable
internal fun DeleteAccountDialog(hasPassword: Boolean, onDismiss: () -> Unit, onDelete: (password: String?, word: String?, result: (String?) -> Unit) -> Unit) {
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val ready = if (hasPassword) text.isNotEmpty() else text.trim().equals("DELETE", ignoreCase = true)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Delete your account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This deletes your SpaceBook account for good: your name, number, email, progress, saved items, study plans, results, feed posts and comments. You are signed out on every phone and browser. It cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium)
                Text("Payment records are kept for up to 6 years for tax rules, without your name or number. Google Play purchases are not refunded by deleting the account.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null }, singleLine = true, enabled = !busy,
                    label = { Text(if (hasPassword) "Your password" else "Type DELETE to confirm") },
                    visualTransformation = if (hasPassword) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = if (hasPassword) androidx.compose.ui.text.input.KeyboardType.Password else androidx.compose.ui.text.input.KeyboardType.Text,
                        capitalization = if (hasPassword) androidx.compose.ui.text.input.KeyboardCapitalization.None else androidx.compose.ui.text.input.KeyboardCapitalization.Characters,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = ready && !busy,
                onClick = {
                    busy = true
                    onDelete(if (hasPassword) text else null, if (hasPassword) null else "DELETE") { err -> busy = false; error = err }
                },
            ) { Text(if (busy) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The plans of the signed-in person (the same ones the website shows), what is waiting for approval, and the way to buy or renew. */
@Composable
internal fun PlansCard(plans: List<pk.wantuch.spacebook.domain.model.Subscription>, pending: Int, signedIn: Boolean, onPlans: () -> Unit, onMyPlans: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("My plans", style = MaterialTheme.typography.titleMedium)
            if (plans.isEmpty()) Text(if (signedIn) "Chapters 1 and 2 of every subject and some test MCQs are free. Open Plans to see what each paid plan opens and its price."
                else "Demo: Chapter 1 of every subject and a few test MCQs. A free account adds more. Open Plans to see the paid plans and their prices.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            plans.forEach { p ->
                val state = when (p.status) { "active" -> "Active · ${p.daysLeft} day${if (p.daysLeft == 1) "" else "s"} left"; "suspended" -> "Suspended"; else -> "Ended" }
                Column {
                    Text(p.label, style = MaterialTheme.typography.titleSmall)
                    Text(listOfNotNull(state, p.expiresAt?.take(10)?.let { "ends $it" }).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                        color = if (p.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlans, modifier = Modifier.weight(1f)) { Text(if (plans.isEmpty()) "See plans" else "Buy or renew") }
            }
        }
    }
}

@Composable
internal fun MeContent(
    user: pk.wantuch.spacebook.domain.model.UserDto?,
    coins: Int,
    classes: List<pk.wantuch.spacebook.domain.model.ClassDto>,
    classId: String,
    onPickClass: (String) -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSaved: () -> Unit,
    onSettings: () -> Unit,
    onOffline: () -> Unit,
    onAccount: () -> Unit = {},
    plans: List<pk.wantuch.spacebook.domain.model.Subscription> = emptyList(),
    pendingPayments: Int = 0,
    onPlans: () -> Unit = {},
    onMyPlans: () -> Unit = {},
    onPrivacy: () -> Unit = {},
    onTerms: () -> Unit = {},
    onContact: () -> Unit = {},
    onAbout: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onAffiliate: () -> Unit = {},
    onDevices: () -> Unit = {},
) {
    val navy = ti(0xFF0B2056)
    val line = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD7E6F8))
    // bottom room for the floating Ask SpaceBook (56 dp) and Report (40 dp) buttons, which sit 16 dp above the bottom bar with a 12 dp gap
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 136.dp)) {
        // who the student is: avatar, name and class
        Surface(shape = RoundedCornerShape(18.dp), color = ti(0xFFFFFFFF), border = line, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(84.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFBFD9FF), Color(0xFF5AAEFF)))), contentAlignment = Alignment.Center) {
                    Text(user?.name?.trim()?.firstOrNull()?.uppercase() ?: "👤", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(user?.name ?: "Guest", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = navy, maxLines = 2)
                    Text(if (user != null) user.whatsapp else "Reading without an account", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    classes.firstOrNull { it.id == classId }?.let { c ->
                        Text(c.name, color = Color(0xFF0785FF), fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFE3F0FF)).padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (user == null) Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(SbIcons.Login, null); Spacer(Modifier.width(8.dp)); Text("Sign in or create account")
        }
        // the plans the person has bought (same as the website's My Plans)
        PlansCard(plans, pendingPayments, user != null, onPlans, onMyPlans)
        // my classes
        Surface(shape = RoundedCornerShape(18.dp), color = ti(0xFFFFFFFF), border = line, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text("My Classes", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = navy)
                val chipState = androidx.compose.foundation.lazy.rememberLazyListState()
                androidx.compose.runtime.LaunchedEffect(classId, classes.size) { val k = classes.indexOfFirst { it.id == classId }; if (k > 1) chipState.scrollToItem(k - 1) }
                LazyRow(Modifier.padding(top = 10.dp), state = chipState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classes, key = { it.id }) { c ->
                        val on = classId == c.id
                        Text(c.name, color = if (on) Color(0xFF0785FF) else navy, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) ti(0xFFFFFFFF) else ti(0xFFEAF1FA))
                                .border(if (on) 1.5.dp else 0.dp, if (on) Color(0xFF0785FF) else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) { onPickClass(c.id) }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
        // the menu: one card, coloured icon squares, thin dividers
        Surface(shape = RoundedCornerShape(18.dp), color = ti(0xFFFFFFFF), border = line, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Column {
                if (user != null) MenuRow(SbIcons.User, "My Account", Color(0xFF0785FF), onAccount)
                MenuRow(SbIcons.Saved, "Saved", Color(0xFFE8304F), onSaved)
                MenuRow(SbIcons.Download, "Books on this phone", Color(0xFF7A3FE0), onOffline)
                MenuRow(SbIcons.StudyPlan, "My Plans", Color(0xFF12A05C), onMyPlans)
                if (user != null) MenuRow(SbIcons.User, "My Devices", Color(0xFF6D28D9), onDevices)
                MenuRow(androidx.compose.material.icons.Icons.Rounded.Share, "Affiliate Program: earn by sharing", ti(0xFF047857), onAffiliate)
                MenuRow(SbIcons.Settings, "Settings", Color(0xFFF58220), onSettings)
                MenuRow(SbIcons.Privacy, "Privacy Policy", Color(0xFF475569), onPrivacy)
                MenuRow(SbIcons.Terms, "Terms of Service", ti(0xFF0F766E), onTerms)
                MenuRow(SbIcons.Contact, "Contact Us", Color(0xFF1554E0), onContact)
                MenuRow(SbIcons.About, "About", Color(0xFF0369A1), onAbout, last = user == null)
                if (user != null) MenuRow(SbIcons.Logout, "Sign Out", Color(0xFFE8304F), onSignOut)
                if (user != null) MenuRow(SbIcons.Delete, "Delete my account", Color(0xFFB91C1C), onDeleteAccount, last = true)
            }
        }
        Text("SpaceBook ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, tint: Color, onClick: () -> Unit, last: Boolean = false) {
    Column(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(tint), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            Text(title, Modifier.weight(1f).padding(start = 14.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ti(0xFF0B2056))
            Icon(SbIcons.Forward, null, tint = ti(0xFF0B2056), modifier = Modifier.size(20.dp))
        }
        if (!last) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 68.dp), color = Color(0xFFE3ECF7))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(app: AppViewModel, onBack: () -> Unit, onOpen: (subjectId: String, chapter: Int, page: Int, tab: String) -> Unit, vm: SavedViewModel = hiltViewModel()) {
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val marks = saved.bookmarks
    val notes = saved.notes
    val guest by vm.guestCount.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Saved") }, navigationIcon = { IconButton(onClick = onBack) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        if (marks.isEmpty() && notes.isEmpty() && guest == 0) {
            EmptyState("🔖", "Nothing saved yet", "Tap the bookmark while reading a page, or write a note, and it shows up here.", Modifier.padding(pad))
        } else LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (guest > 0) item(key = "guest") {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("$guest saved ${if (guest == 1) "item was" else "items were"} made on this phone before you signed in. Add ${if (guest == 1) "it" else "them"} to your account?", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = vm::addGuestItems) { Text("Yes, add to my account") }
                    }
                }
            }
            if (marks.isNotEmpty()) item { Text("Bookmarks", style = MaterialTheme.typography.titleMedium) }
            items(marks, key = { "b${it.subjectId}:${it.chapterIndex}:${it.tab}:${it.page}" }) { b ->
                val s = catalog?.subject(b.subjectId)
                Surface(shape = MaterialTheme.shapes.medium, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth().clickable { onOpen(b.subjectId, b.chapterIndex, b.page, b.tab) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SubjectAvatar(s?.emoji ?: "📘", b.subjectId, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${s?.name ?: ""} · ${if (b.tab.isNotBlank()) b.tab + " · " else ""}page ${b.page + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.removeBookmark(b) }) { Icon(SbIcons.Delete, "Remove bookmark") }
                    }
                }
            }
            if (notes.isNotEmpty()) item { Text("Notes and highlights", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            items(notes, key = { "n${it.id}" }) { n ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().clickable { onOpen(n.subjectId, n.chapterIndex, n.page, n.tab) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (n.quote.isNotBlank()) Text("“${n.quote}”", style = MaterialTheme.typography.bodyMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                            if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyLarge)
                            Text("${n.title} · ${if (n.tab.isNotBlank()) n.tab + " · " else ""}page ${n.page + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.removeNote(n) }) { Icon(SbIcons.Delete, "Delete note") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(app: AppViewModel, onBack: () -> Unit) {
    val state by app.state.collectAsStateWithLifecycle()
    var site by remember(state.baseUrlOverride) { mutableStateOf(state.baseUrlOverride) }
    var siteError by remember { mutableStateOf(false) }
    var scale by remember(state.fontScale) { mutableStateOf(state.fontScale.toFloat()) }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") }, navigationIcon = { IconButton(onClick = onBack) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Look", style = MaterialTheme.typography.titleMedium)
            val modes = listOf("Phone" to 0, "Light" to 1, "Dark" to 2)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, (label, v) ->
                    SegmentedButton(state.themeMode == v, { app.setTheme(v) }, SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(label) }
                }
            }
            Text("Text size: ${scale.toInt()}%", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            Slider(scale, { scale = it }, valueRange = 80f..160f, steps = 7, onValueChangeFinished = { app.setFontScale(scale.toInt()) })
            Text("Books and the app both get bigger. Small children may like 130%.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val ctx = androidx.compose.ui.platform.LocalContext.current
            val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
                app.setReminders(granted)
                if (!granted) android.widget.Toast.makeText(ctx, "Reminders need permission to show notifications. You can allow it in the phone's settings.", android.widget.Toast.LENGTH_LONG).show()
            }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Study reminders", style = MaterialTheme.typography.titleMedium)
                    Text("A notification when a session of your study plan starts, with what to study.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = state.remindersOn, onCheckedChange = { on ->
                    if (on && !pk.wantuch.spacebook.platform.StudyNotifications.canNotify(ctx)) askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    else app.setReminders(on)
                })
            }

            // class books prepared in the background on Wi-Fi (domain.model.ChapterFetch, work/DownloadWorker): the learner's opt-out
            var prepOn by remember { mutableStateOf(pk.wantuch.spacebook.platform.AutoPrepare.isOn(ctx)) }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Get my class books ready", style = MaterialTheme.typography.titleMedium)
                    Text("Saves your class books over Wi-Fi only and keeps them up to date, so chapters open at once. Turn off to save space. Books you open are still fetched when needed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = prepOn, onCheckedChange = { prepOn = it; pk.wantuch.spacebook.platform.AutoPrepare.set(ctx, it) })
            }

            // Spaco's speech bubbles (ui/mascot): the same switch as in the drawer; off = no bubbles, the mascot still moves and reacts with faces
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Spaco talks", style = MaterialTheme.typography.titleMedium)
                    Text("Short, kind tips in a small bubble, not more than one every 45 seconds. Turn off to keep Spaco quiet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = pk.wantuch.spacebook.ui.mascot.MascotHub.chatter, onCheckedChange = { pk.wantuch.spacebook.ui.mascot.MascotHub.turnChatter(it) })
            }

            var fxOn by remember { mutableStateOf(pk.wantuch.spacebook.ui.Fx.enabled(ctx)) }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Game sounds", style = MaterialTheme.typography.titleMedium)
                    Text("A short happy sound for a right answer, a soft one for a wrong answer, and a cheer for a new badge.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = fxOn, onCheckedChange = { fxOn = it; pk.wantuch.spacebook.ui.Fx.setEnabled(ctx, it); if (it) pk.wantuch.spacebook.ui.Fx.right(ctx) })
            }

            if (BuildConfig.DEBUG) {   // a test-only site address: never in the app people download
                Text("Server (for developers)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
                Text("Leave empty to use spacebook.pk. On the emulator, http://10.0.2.2:8790/ reaches the PHP server on your PC.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(site, { site = it; siteError = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Site address") }, isError = siteError,
                    supportingText = { if (siteError) Text("Use https://… (or http:// only for 10.0.2.2 / localhost)") })
                Button(onClick = { siteError = !app.setBaseUrl(site.trim()) }) { Text("Use this address") }
            }

            val context = androidx.compose.ui.platform.LocalContext.current
            val gate = remember { pk.wantuch.spacebook.expiry.ExpiryGate.forApp(context).check() }
            if (gate is pk.wantuch.spacebook.expiry.LockState.Counting) {
                val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(java.util.Date(gate.expiresAt))
                Text("Preview build", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
                Text("This preview works until $date (${gate.daysLeft} ${if (gate.daysLeft == 1) "day" else "days"} left). After that it needs the unlock code from the SpaceBook team.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
