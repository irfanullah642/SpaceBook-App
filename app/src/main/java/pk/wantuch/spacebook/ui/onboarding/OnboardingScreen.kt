package pk.wantuch.spacebook.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.ui.mascot.MascotHub
import pk.wantuch.spacebook.ui.mascot.Spaco

/**
 * The first-run tour, exactly as in the approved design (docs/design/mascot-onboarding.html): a plain background, Skip on top, one idea per
 * screen with Spaco and a big picture, progress dots, one big button. The last screen leads to Create account or Log in.
 * The pages are in OnboardingPages.kt. Colours come from the theme, so the light and the dark look both work.
 */
@Composable
fun OnboardingScreen(onLogin: () -> Unit, onSignup: () -> Unit) {
    val pages = onboardingPages
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(Unit) { MascotHub.init(context); MascotHub.setScreen(MascotScreen.ONBOARDING) }
    val last = pager.currentPage == pages.lastIndex
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            if (!last) Text(
                "Skip", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).clickable(role = Role.Button, onClick = onLogin).padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i -> PageBody(pages[i]) }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(pages.size) { i ->
                val on = i == pager.currentPage
                Box(
                    Modifier.padding(horizontal = 3.dp).height(8.dp).width(if (on) 22.dp else 8.dp).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { if (last) onSignup() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
            ) { Text(pages[pager.currentPage].button, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
            if (last) OutlinedButton(
                onClick = onLogin, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            ) { Text(LABEL_LOGIN, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            else Box(Modifier.heightIn(min = 52.dp))   // keeps the button where it is on every page
        }
    }
}

@Composable
private fun PageBody(p: OnbPage) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Spaco(p.face, size = 132.dp, description = "Spaco")
        Text(p.title, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground)
        Text(p.text, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.padding(top = 6.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { Art(p.art) }
    }
}

private val Indigo = Color(0xFF6D5CFF); private val Teal = Color(0xFF1FB89A); private val Amber = Color(0xFFF59E0B); private val Red = Color(0xFFEF4444)
private val Cyan = Color(0xFF0EA5A5); private val Blue = Color(0xFF2F8CFF); private val Rose = Color(0xFFFF5C8A); private val Purple = Color(0xFFB249F8); private val Mint = Color(0xFF22C7A0)

@Composable
private fun Chip(text: String, color: Color) {
    Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(color, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp))
}

@Composable
private fun ChipRow(items: List<Pair<String, Color>>) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items.forEach { Chip(it.first, it.second) } }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

@Composable
private fun Tag(text: String, own: Boolean) {
    val bg = if (own) Color(0xFFDDF1FF) else Color(0xFFFFF1D6)
    val fg = if (own) Color(0xFF064E96) else Color(0xFF8A5200)
    Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(bg, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
}

@Composable
private fun Line(title: String, sub: String) {
    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Node(text: String, color: Color) {
    Box(Modifier.size(38.dp).background(color, CircleShape).semantics { contentDescription = "Step $text" }, contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold)
    }
}

/** the picture of each page (simple shapes and text, so nothing is downloaded and it works offline) */
@Composable
private fun Art(art: OnbArt) {
    when (art) {
        OnbArt.WELCOME -> ChipRow(listOf("Learn" to Color(0xFF0785FF), "Practice" to Mint, "Prepare" to Color(0xFFF58220)))
        OnbArt.PREP -> {
            ChipRow(listOf("PST" to Indigo, "CT" to Teal, "SST" to Amber))
            ChipRow(listOf("DM" to Red, "PET" to Cyan, "TT" to Blue, "AT" to Rose, "Qari" to Purple))
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Node("1", Mint); Node("2", Color(0xFF0785FF)); Node("3", Color(0xFFB8C6DC))
            }
        }
        OnbArt.PAPERS -> {
            InfoCard { Tag(LABEL_PAST_PAPER, own = false); Line("PST 2023 · Paper A", "An earlier test paper, as it was asked") }
            InfoCard { Tag(LABEL_MADE_BY_SPACEBOOK, own = true); Line("PST Practice Set 4", "Questions written by our team") }
        }
        OnbArt.BOOKS -> {
            val colors = listOf(Indigo, Rose, Teal, Blue, Amber, Purple)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { (1..6).forEach { Chip("$it", colors[it - 1]) } }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { (7..12).forEach { Chip("$it", colors[(it - 7 + 3) % 6]) } }
            InfoCard { Line("Physics · Class 9", "Downloaded · works offline") }
        }
        OnbArt.HABIT -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("5", "Streak", Modifier.weight(1f)); Stat("120", "XP", Modifier.weight(1f)); Stat("7/10", "Daily goal", Modifier.weight(1f))
            }
            InfoCard { Line("Quiz", "Which planet is the Red Planet?  Venus · Mars · Earth") }
        }
        OnbArt.LEAGUE -> {
            InfoCard { Line("Bronze league · you are 4th", "Weekly XP · starts again every Monday") }
            ChipRow(listOf("Bronze" to Color(0xFFC77D3E), "Silver" to Color(0xFF94A3B8), "Gold" to Color(0xFFB98600)))
        }
        OnbArt.WORDS -> {
            InfoCard { Line("curious", "wanting to know more  ·  تجسس") }
            InfoCard { Line("brave", "not afraid  ·  بہادر") }
        }
        OnbArt.START -> PrepareChoice()
    }
}

/** "Get my class books ready": on by default, Wi-Fi only; the same switch is in Settings. The books start loading once a class is chosen. */
@Composable
private fun PrepareChoice() {
    val context = LocalContext.current
    var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(pk.wantuch.spacebook.platform.AutoPrepare.isOn(context)) }
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Line("Get my class books ready", "Saved on your phone over Wi-Fi, so chapters open at once, even with no internet. Change this any time in Settings.")
            }
            androidx.compose.material3.Switch(checked = on, onCheckedChange = { on = it; pk.wantuch.spacebook.platform.AutoPrepare.set(context, it) })
        }
    }
}
