package pk.wantuch.spacebook.ui.live

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * "What does my plan give in League?": every League perk, whether the learner has it now (the server says so, from the plan they really have),
 * the subject cups that are open or closed, and a plain way to get the rest. Nothing is promised that the server does not do.
 */
@Composable
fun LeaguePlanScreen(onBack: () -> Unit, links: LeagueLinks, vm: LiveViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { vm.loadMenu() }
    val c by vm.cups.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("‹ Back", fontSize = 15.sp) }
        Text("🏆 League and your plan", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        val cups = c
        if (cups == null) { Text("Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant); return@Column }
        val p = cups.perks
        Text(
            if (p.paid) "Your plan: ${p.planLabel}. Here is what it adds in League for Class ${cups.classNo}." else "You use League free. Here is what a plan adds for Class ${cups.classNo}.",
            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("🎯 " + levelLine(cups.level), fontWeight = FontWeight.SemiBold)
        Perk("Weekly class cup, table, trophies", "Free for everybody", true)
        Perk("Live duels and class rooms", "Free for everybody", true)
        Perk("Explanation after every question", "Plan for the class or the subject", p.detail)
        Perk("Subject cups (one a week per book)", "Plan for the class or the subject", p.subjectCups)
        Perk("Weakest-subject tip with a link to its chapters", "Any plan; Tests Prep links with the Tests Prep plan", p.tips)
        if (cups.subjects.isNotEmpty()) {
            Text("Subject cups of Class ${cups.classNo}", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
            cups.subjects.forEach { Text((if (it.open) "✅ " else "🔒 ") + it.name + "  ·  ${it.questions} questions", fontSize = 14.sp) }
        }
        Text("Prices and the plan that fits you are in Plans. Nothing is charged here.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Button(onClick = links.onPlans, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text(if (p.paid) "See all plans" else "See plans", fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = links.onParent, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) { Text("Ask a parent to get it") }
    }
}

@Composable
private fun Perk(title: String, who: String, have: Boolean) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(who, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (have) "✅ You have it" else "🔒", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
