package pk.wantuch.spacebook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.home.HdrBlueLight
import pk.wantuch.spacebook.ui.home.HeaderLook
import pk.wantuch.spacebook.ui.home.NavyBrand
import pk.wantuch.spacebook.ui.home.rememberHdr

/** One row of the drawer. */
internal class DrawerItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** A titled group of rows (Study, Practice, Account, Help ...). */
internal class DrawerSection(val title: String, val items: List<DrawerItem>)

/**
 * The side menu: everything that is not one of the five bottom tabs (Home, Books, Tests, Study Plan, Ask AI). Who is signed in and their
 * plan on top, then the groups, then Sign in / Sign out. It follows the header's navy or light look and opens from the start side of the
 * screen, so it is on the right for Urdu and Pashto (ModalNavigationDrawer follows the layout direction).
 */
@Composable
internal fun AppDrawer(
    user: UserDto?, paid: Boolean, sections: List<DrawerSection>,
    onProfile: () -> Unit, onSignIn: () -> Unit, onPlans: () -> Unit, onSignOut: () -> Unit, close: () -> Unit, isOpen: Boolean = true,
    onSearch: () -> Unit = {},
) {
    val p = rememberHdr()
    val scroll = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(isOpen) { if (!isOpen) scroll.scrollTo(0) }   // it opens at the top, not where it was left
    var confirmOut by remember { mutableStateOf(false) }
    ModalDrawerSheet(drawerContainerColor = p.mid, drawerContentColor = p.text, modifier = Modifier.widthIn(max = 320.dp)) {
        Column(Modifier.verticalScroll(scroll).statusBarsPadding().navigationBarsPadding().padding(bottom = 12.dp)) {
            NavyBrand(Modifier.padding(start = 18.dp, top = 14.dp, end = 18.dp), p)

            // who is signed in, and the plan
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp).clip(RoundedCornerShape(14.dp)).background(p.glass)
                    .border(1.dp, p.glassLine, RoundedCornerShape(14.dp)).clickable { close(); if (user == null) onSignIn() else onProfile() }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(p.round).border(1.dp, p.roundLine, CircleShape), contentAlignment = Alignment.Center) {
                    val initial = user?.name?.trim()?.take(1).orEmpty()
                    if (initial.isEmpty()) Icon(SbIcons.User, null, tint = p.roundIcon, modifier = Modifier.size(22.dp))
                    else Text(initial.uppercase(), color = p.roundIcon, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(user?.name?.ifBlank { null } ?: "Not signed in", color = p.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when { user == null -> "Sign in or create an account"; user.email.isNotBlank() -> user.email; else -> user.whatsapp },
                        color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (user != null) {
                    Text(
                        if (paid) "PAID" else "FREE", color = if (paid) Color(0xFF052E16) else p.title, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (paid) Color(0xFF4ADE80) else p.round).padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            if (user == null) {
                Text(
                    "Sign in", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp)).background(HdrBlueLight.copy(alpha = .9f))
                        .clickable(role = Role.Button) { close(); onSignIn() }.padding(vertical = 13.dp),
                )
            }
            if (user != null && !paid) {
                Text(
                    "See plans and upgrade", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp)).background(HdrBlueLight.copy(alpha = .9f))
                        .clickable(role = Role.Button) { close(); onPlans() }.padding(vertical = 11.dp),
                )
            }

            // moved here from the top bar: search and the theme switch (Spaco chatter is in Settings) (the profile is the card above)
            Text(
                "QUICK", color = p.sub, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
            )
            DrawerRow("Search", SbIcons.Search, p.text, p.menuIcon) { close(); onSearch() }
            DrawerSwitchRow(if (HeaderLook.isLight) "Light theme" else "Dark theme", if (HeaderLook.isLight) pk.wantuch.spacebook.ui.home.SunIcon else pk.wantuch.spacebook.ui.home.MoonIcon, p.text, p.menuIcon, !HeaderLook.isLight) { HeaderLook.toggle() }

            sections.filter { it.items.isNotEmpty() }.forEach { s ->
                Text(
                    s.title.uppercase(), color = p.sub, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
                )
                s.items.forEach { it -> DrawerRow(it.label, it.icon, p.text, p.menuIcon) { close(); it.onClick() } }
            }

            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = p.glassLine)
            if (user != null) DrawerRow("Sign out", SbIcons.Logout, Color(0xFFF87171), Color(0xFFF87171)) { confirmOut = true }
            else DrawerRow("Sign in", SbIcons.Login, p.text, p.menuIcon) { close(); onSignIn() }
        }
    }
    if (confirmOut) {
        AlertDialog(
            onDismissRequest = { confirmOut = false },
            title = { Text("Sign out?") },
            text = { Text("You can sign in again any time. Your progress stays on your account.") },
            confirmButton = { TextButton(onClick = { confirmOut = false; close(); onSignOut() }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirmOut = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DrawerRow(label: String, icon: ImageVector, text: Color, iconTint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp).clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
        Text(label, color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A drawer row with a switch at its end (theme, mascot chatter). The whole row is the tap target. */
@Composable
private fun DrawerSwitchRow(label: String, icon: ImageVector, text: Color, iconTint: Color, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp).clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch, onClick = onToggle).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
        Text(label, color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = null)
    }
}
