package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import pk.wantuch.spacebook.ui.theme.Sb
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.GrammarSummary
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.ProjectWords
import pk.wantuch.spacebook.domain.model.WordCounts
import pk.wantuch.spacebook.domain.model.WordsDto
import pk.wantuch.spacebook.domain.model.prettyClass
import pk.wantuch.spacebook.domain.model.Catalog
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

/**
 * The tabs of Home: the News Feed (open when Home starts), then My Stats, Project Stats and My Account as on the website. The strip shows icons
 * only; every tab has its name as a content description so a screen reader (and the tests) can still find it.
 */
internal class HomeTab(val label: String, val icon: ImageVector, val iconOff: ImageVector)

internal val HOME_TABS = listOf(
    // the same line icons as the website's Home tabs (SbIcons = public/sb-icons.js); the open tab is told by its colour and underline
    HomeTab("News Feed", SbIcons.News, SbIcons.News),
    HomeTab("My Stats", SbIcons.Stats, SbIcons.Stats),
    HomeTab("Project Stats", SbIcons.Project, SbIcons.Project),
)
internal const val TAB_FEED = 0
internal const val TAB_STATS = 1
internal const val TAB_PROJECT = 2
internal const val TAB_ACCOUNT = 3

/**
 * Four big icons in a row, like the tab bar of a social app. The open tab has a filled icon in the brand colour on a soft bubble and a
 * gradient bar underneath; the others are quiet outlines. Tapping a tab never changes what the other tabs hold.
 */
@Composable
internal fun HomeTabRow(selected: Int, onSelect: (Int) -> Unit) {
    // the website's Home tabs (sb-home-fb.css): a white bar, grey names, the open one blue and underlined
    Row(Modifier.fillMaxWidth().background(ti(0xFFFFFFFF)).padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        HOME_TABS.forEachIndexed { i, t -> HomeTabButton(t, selected == i, Modifier.weight(1f)) { onSelect(i) } }
    }
}

@Composable
private fun HomeTabButton(tab: HomeTab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint by animateColorAsState(if (on) FbBlue else FbMuted, label = "tint")
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = tab.label; selected = on },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (on) tab.icon else tab.iconOff, null, tint = tint, modifier = Modifier.size(19.dp))
            Text(tab.label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 5.dp))
        }
        if (on) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(FbBlue))
    }
}

private val numbers = NumberFormat.getIntegerInstance(Locale.US)
internal fun fmt(n: Int): String = numbers.format(n)

internal fun sizeText(bytes: Long): String =
    if (bytes >= 1_048_576) "%.1f MB".format(Locale.US, bytes / 1_048_576.0) else "${maxOf(1L, bytes / 1024)} KB"

private val LANG_NAMES = listOf("en" to "English", "ur" to "اردو", "ps" to "پښتو", "ar" to "العربية")
private val WORD_BLUE = Color(0xFF0284C7)
private val WORD_GREEN: Color get() = ti(0xFF059669)
private val WORD_VIOLET = Color(0xFF7C3AED)
private val WORD_AMBER = Color(0xFFD97706)
private val WORD_ROSE = Color(0xFFE11D48)

/** A card that lists plain facts in two columns. */
@Composable
private fun Tile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = .12f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(value, color = color, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TileRows(tiles: List<Triple<String, String, Color>>) {
    tiles.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (v, l, c) -> Tile(v, l, c, Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

// ───────────────────────────── My Stats: the student's own words ─────────────────────────────

/** "Words from Subjects & Units": what the student marked learnt or already known in the Word Stats of the subjects. */
@Composable
internal fun WordsCard(words: WordsDto, projectTotal: Int, onReset: () -> Unit = {}) {
    val pct = if (projectTotal > 0) minOf(100.0, words.total * 100.0 / projectTotal) else 0.0
    Card {
        Text("🧠 My Vocabulary", style = MaterialTheme.typography.titleMedium)
        Text("Words from Subjects & Units", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        TileRows(listOf(
            Triple(fmt(words.learnt), "✅ Words learnt", WORD_GREEN),
            Triple(fmt(words.knew), "⭐ Already knew", WORD_AMBER),
            Triple(fmt(words.today), "Learnt today", WORD_BLUE),
            Triple(fmt(words.week), "Learnt in 7 days", WORD_VIOLET),
        ))
        LANG_NAMES.forEach { (k, name) ->
            val m = words.byLang[k]
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(72.dp))
                Text("${fmt((m?.learnt ?: 0) + (m?.knew ?: 0))}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(52.dp))
                Text("${fmt(m?.learnt ?: 0)} learnt · ${fmt(m?.knew ?: 0)} knew", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            if (words.total > 0) Box(Modifier.fillMaxWidth(maxOf(pct / 100.0, .006).toFloat()).height(8.dp).clip(RoundedCornerShape(50)).background(WORD_GREEN))
        }
        Text(
            if (projectTotal > 0) "${fmt(words.total)} of ${fmt(projectTotal)} project words marked (${if (pct < 0.1 && words.total > 0) "under 0.1" else "%.1f".format(Locale.US, pct)}%). Tap ✅ Learnt or ⭐ Knew it next to a word in the Word Stats tab of any subject."
            else "${fmt(words.total)} words marked. Tap ✅ Learnt or ⭐ Knew it next to a word in the Word Stats tab of any subject.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
        // like the Reset of a test or a plan on the website: every mark goes back to zero (Home asks the student first)
        if (words.total > 0) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = onReset, shape = RoundedCornerShape(16.dp)) { Text("↺ Reset") }
        }
    }
}

// ───────────────────────────── Project Stats ─────────────────────────────

/** How many distinct words the books hold, for the whole project and for each class. */
@Composable
internal fun ProjectStatsTab(words: ProjectWords?, catalog: Catalog?, grammar: GrammarSummary? = null, onOpenGrammar: (lang: String) -> Unit = {}) {
    if (words == null) {
        Card { Text("The word counts of the books are not on this phone yet.", style = MaterialTheme.typography.bodyMedium) }
        GrammarStatsCard(grammar, onOpenGrammar)
        return
    }
    val p = words.project
    val totals = words.totals

    // 1. Government vs Private Courses
    Card {
        Text("🏛️ Curriculum Classification", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text("Official KPK textbook curriculum alongside private supplementary series.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF0FDF4), modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("Government (KPK)", style = MaterialTheme.typography.bodySmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = ti(0xFF166534))
                    Text("174 Books · 2,161 Chs", style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Classes 1–12 · 41,966 Pgs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFEFF6FF), modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("Private & ECE", style = MaterialTheme.typography.bodySmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Color(0xFF1E40AF))
                    Text("54 Books · 468 Chs", style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Munawar Kanz · ECE", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // 2. Master Curriculum & Library Totals
    Card {
        Text("📊 Academic Curriculum & Library", style = MaterialTheme.typography.titleMedium)
        Text(
            "Master academic stats across Classes 1–12 (KPK & BISE Alignment)" + if (words.generated.isNotBlank()) " · indexed ${words.generated}" else "",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        TileRows(listOf(
            Triple(fmt(totals.books), "Total Books in Library", WORD_BLUE),
            Triple(fmt(totals.chapters), "Total Book Chapters", WORD_GREEN),
            Triple(fmt(totals.topics), "Curriculum Topics / Sections", WORD_VIOLET),
            Triple(fmt(totals.pages), "Printed Textbook Pages", WORD_AMBER),
            Triple("${(totals.words / 1000000.0).let { "%.1f".format(it) }}M", "Total Book Words", WORD_ROSE),
            Triple(fmt(totals.totalQuestions), "Question Bank (SLOs)", WORD_BLUE),
            Triple(fmt(totals.workedExamples), "Worked Examples & Solved", WORD_GREEN),
        ))
    }

    // 3. Question Bank & Problem Categories
    Card {
        Text("🎯 Question Bank & Problem Categories", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text("Board SLOs, end-of-chapter reviews, numericals and practical tasks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        TileRows(listOf(
            Triple(fmt(totals.mcq), "Multiple Choice (MCQs)", WORD_BLUE),
            Triple(fmt(totals.short), "Short Questions (SQs)", WORD_GREEN),
            Triple(fmt(totals.long), "Long Questions (LQs)", WORD_VIOLET),
            Triple(fmt(totals.num), "Numericals & Problems", WORD_AMBER),
            Triple(fmt(totals.task), "Tasks & Exercises", WORD_BLUE),
            Triple(fmt(totals.fill), "Fill in the Blanks", WORD_GREEN),
            Triple(fmt(totals.lang), "Grammar / Language", WORD_VIOLET),
            Triple(fmt(totals.tf), "True / False Questions", WORD_AMBER),
        ))
    }

    // 4. Top 20 Most Repeated Words
    if (words.top20Overall.isNotEmpty()) {
        Card {
            Text("🏆 Top Most Repeated Words in Textbooks", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Exact frequency count across 32.8 million textbook words.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            words.top20Overall.take(15).chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(item.word, style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                Text("${fmt(item.count.toInt())}x", style = MaterialTheme.typography.bodySmall, color = WORD_BLUE, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    // 5. Class-by-Class Breakdown
    if (words.metrics.isNotEmpty()) {
        Card {
            Text("📖 Curriculum Breakdown by Class", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Books, chapters, topics, pages and questions per grade.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            val orderedMetrics = words.metrics.keys.sortedBy { id -> id.filter { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE }
            orderedMetrics.forEach { cid ->
                val m = words.metrics[cid]
                if (m != null) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.name, style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("${fmt(m.totalQuestions)} Qs", style = MaterialTheme.typography.bodyMedium, color = WORD_BLUE, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                        Text(
                            "${m.books} Books · ${m.chapters} Chs · ${m.topics} Topics · ${fmt(m.pages)} Pgs · ${fmt(m.mcq)} MCQs · ${fmt(m.num)} Numericals",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }

    // 6. Project Vocabulary
    Card {
        Text("📚 Project Vocabulary", style = MaterialTheme.typography.titleMedium)
        Text(
            "Distinct words in the book text · numbers, equations and symbols excluded" + if (words.generated.isNotBlank()) " · indexed ${words.generated}" else "",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        TileRows(listOf(
            Triple(fmt(p.all), "Distinct words, all four languages", WORD_BLUE),
            Triple(fmt(p.en), "English words", WORD_GREEN),
            Triple(fmt(p.ur), "Urdu words", WORD_VIOLET),
            Triple(fmt(p.ps), "Pashto words", WORD_AMBER),
            Triple(fmt(p.ar), "Arabic words", WORD_ROSE),
        ))
    }

    // 7. Words per class
    Card {
        Text("Words per class", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ClassRow("Class", null, header = true)
        val ordered = words.classes.keys.sortedBy { id -> id.filter { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE }
        ordered.forEach { id ->
            ClassRow(catalog?.cls(id)?.name ?: prettyClass(id), words.classes[id], header = false)
        }
    }
    GrammarStatsCard(grammar, onOpenGrammar)
}

/** "Grammar Stats": one row per language with what the books hold; tapping a language opens the website's Grammar Stats page (the lessons and practice) on it. */
@Composable
internal fun GrammarStatsCard(grammar: GrammarSummary?, onOpen: (lang: String) -> Unit) {
    if (grammar == null || grammar.langs.isEmpty()) return
    Card {
        Text("🧩 Grammar Stats", style = MaterialTheme.typography.titleMedium)
        Text(
            "Lessons and practice questions from the English, Urdu, Pashto and Arabic books, from easy to hard. Tap a language to learn it.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        grammar.ordered().forEach { (code, l) ->
            Surface(
                onClick = { onOpen(code) }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (l.native.isNotBlank() && l.native != l.name) "${l.name}  ${l.native}" else l.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${fmt(l.total.topics)} topics · ${fmt(l.total.lessons)} lessons · ${fmt(l.total.exercises)} practice questions",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("Learn ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ClassRow(name: String, c: WordCounts?, header: Boolean) {
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = style, color = color, fontWeight = if (header) FontWeight.Bold else FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f))
        listOf(
            if (c == null) "All" else fmt(c.all), if (c == null) "En" else fmt(c.en), if (c == null) "Ur" else fmt(c.ur),
            if (c == null) "Ps" else fmt(c.ps), if (c == null) "Ar" else fmt(c.ar),
        ).forEachIndexed { i, t ->
            Text(t, style = style, color = color, fontWeight = weight, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(if (i == 0) 54.dp else 46.dp))
        }
    }
}

// ───────────────────────────── My Account ─────────────────────────────

/** What the Account page knows about this student and this phone. */
data class AccountInfo(
    val name: String? = null,
    val subtitle: String = "Reading without an account",
    val signedIn: Boolean = false,
    /** the server's plan id: "free" ... */
    val planId: String = "free",
    val coins: Int = 0,
    /** epoch millis when this preview build stops working, 0 = never */
    val previewEnds: Long = 0,
    val previewDaysLeft: Int = 0,
)

private fun planName(id: String) = id.ifBlank { "free" }.replaceFirstChar { it.uppercase() }

@Composable
internal fun AccountTab(info: AccountInfo, prep: PrepSnapshot?, actions: HomeActions) {
    val tests = prep?.tests?.tests.orEmpty()
    val mcqs = tests.sumOf { it.questions }
    val minutes = tests.sumOf { it.minutes }
    val name = planName(info.planId)

    // who
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                Text(info.name?.trim()?.firstOrNull()?.uppercase() ?: "👤", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(info.name ?: "Guest", style = MaterialTheme.typography.titleMedium)
                Text(info.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!info.signedIn) Button(onClick = actions.signIn, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text("Sign in") }
            OutlinedButton(onClick = actions.openProfile, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text("Profile & settings") }
        }
    }

    // subscription
    Card {
        Text("🧾 Subscription", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        TileRows(listOf(
            Triple(name, "current plan", WORD_GREEN),
            Triple(if (info.previewEnds > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(info.previewEnds)) else "—", "valid until", WORD_BLUE),
            Triple(if (info.signedIn) "On" else "Off", "saving progress to your account", WORD_VIOLET),
        ))
        if (info.previewEnds > 0) {
            Text(
                "This is a preview build: it works for ${info.previewDaysLeft} more ${if (info.previewDaysLeft == 1) "day" else "days"}. After that it needs the unlock code from the SpaceBook team.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // plans and pricing (the same two the website shows until the owner announces prices)
    Text("💳 Plans & pricing", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp))
    PlanOffer(
        "Free", "Free", current = info.planId.equals("free", true), note = null,
        features = listOf("Every textbook, Class 1 to 12", "Word meanings and sentence meanings (offline)", "Animated solutions", "Test preparation MCQ bank", "Study plans and reminders", "Progress saved on this device"),
    )
    PlanOffer(
        "Premium", "Price to be announced", current = info.planId.equals("premium", true), note = "Coming soon",
        features = listOf("Progress saved in your account on every device", "More study plans and test papers", "Priority support"),
    )

    // usage
    Card {
        Text("📈 Usage", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        TileRows(listOf(
            Triple(fmt(mcqs), "test MCQs answered", WORD_BLUE),
            Triple(fmt(prep?.usage?.studiedQuestions ?: 0), "questions practised (all drills)", WORD_GREEN),
            Triple(fmt(minutes), "minutes of test study", WORD_VIOLET),
            Triple(fmt(tests.size), "tests started", WORD_AMBER),
            Triple(fmt(prep?.plans?.size ?: 0), "study plans", WORD_ROSE),
            Triple(fmt(prep?.words?.total ?: 0), "words marked learnt / known", WORD_GREEN),
            Triple(sizeText(prep?.usage?.bytes ?: 0), "saved on this phone (${prep?.usage?.keys ?: 0} items)", WORD_BLUE),
        ))
        Text(
            "Usage is counted from what this phone has saved${if (info.signedIn) " and your account" else ""}. Nothing here is billed: every feature is currently free.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlanOffer(title: String, price: String, current: Boolean, note: String?, features: List<String>) {
    val accent = if (current) WORD_GREEN else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(5.dp).background(accent))
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(if (current) "✅ Your current plan" else note ?: "Available", style = MaterialTheme.typography.bodySmall, color = if (current) WORD_GREEN else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(price, style = MaterialTheme.typography.titleSmall, color = accent, textAlign = TextAlign.End, modifier = Modifier.padding(start = 12.dp))
                }
                Spacer(Modifier.height(8.dp))
                features.forEach { Text("✔ $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }
    }
}
