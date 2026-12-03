package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.mascot.MascotWalker

/**
 * The top bar of the main screens (approved design, docs/design/mascot-onboarding.html): only the small menu button that opens the drawer, and
 * Spaco, the mascot, who walks along the rest of the bar. Tapping Spaco opens the assistant ([onMascot]). The logo, the theme switch, search
 * and the profile picture moved into the drawer (ui/AppDrawer.kt). It uses the same navy / light look as the old header (HeaderLook).
 */
@Composable
fun AppTopBar(onMenu: () -> Unit, onMascot: () -> Unit) {
    val p = rememberHdr()
    Box(Modifier.fillMaxWidth().navyHeaderBg(p)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            HdrRoundButton(SbIcons.Menu, "Open the menu", p, onClick = onMenu)
            MascotWalker(Modifier.weight(1f).padding(start = 8.dp), onTap = onMascot)
        }
    }
}
