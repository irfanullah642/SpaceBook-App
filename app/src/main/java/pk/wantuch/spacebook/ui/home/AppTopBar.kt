package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.ui.components.SbIcons

/**
 * The top bar of the main screens now that the tabs live in the bottom bar and the drawer: the drawer (menu) button, the logo, the
 * theme switch, search, and the profile picture (the first letter of the name; a person icon when nobody is signed in) that opens Me.
 * It uses the same navy / light look as the old tab header (HeaderLook).
 */
@Composable
fun AppTopBar(initial: String?, onMenu: () -> Unit, onSearch: () -> Unit, onProfile: () -> Unit) {
    val p = rememberHdr()
    Box(Modifier.fillMaxWidth().navyHeaderBg(p)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HdrRoundButton(SbIcons.Menu, "Open the menu", p, onClick = onMenu)
            NavyBrand(Modifier.padding(start = 10.dp), p)
            Spacer(Modifier.weight(1f))
            ThemeButton(p, Modifier.padding(end = 8.dp))
            NavySearch(onSearch, pill = false, modifier = Modifier.padding(end = 8.dp), p = p)
            Box(
                Modifier.size(40.dp).shadow(6.dp, CircleShape, ambientColor = HdrPill, spotColor = HdrPill).clip(CircleShape).background(p.round)
                    .border(1.dp, p.roundLine, CircleShape).clickable(role = Role.Button, onClick = onProfile)
                    .semantics { contentDescription = "My profile" },
                contentAlignment = Alignment.Center,
            ) {
                if (initial.isNullOrBlank()) Icon(SbIcons.User, null, tint = p.roundIcon, modifier = Modifier.size(20.dp))
                else Text(initial.take(1).uppercase(), color = p.roundIcon, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
