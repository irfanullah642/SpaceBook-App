package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.Features
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.data.prep.PrepSnapshot
import pk.wantuch.spacebook.data.prep.ProjectTotals
import pk.wantuch.spacebook.data.prep.ProjectWords
import pk.wantuch.spacebook.data.prep.WordCounts
import pk.wantuch.spacebook.data.remote.Catalog
import pk.wantuch.spacebook.data.remote.ClassDto
import java.util.Calendar
import java.util.Locale

/*
 * Home in the website's social-feed layout (public/sb-home-fb.js, sb-home-fb.css): a Stories row with one card per class, the Home tabs,
 * the project's numbers as SpaceBook posts and the student's own numbers as "Only me" posts, and on a wide screen a shortcuts column on
 * the left and "Your progress" on the right.
 */

/** What Home remembers while the app is open (the website keeps these in sessionStorage): the open tab and the feed's filter. */
internal object HomeSession {
    var tab: Int = TAB_FEED
    /** true = the News Feed shows the 📊 Project Stats posts (the default), false = the students' posts */
    var feedStats: Boolean = true
}

// ── likes on the SpaceBook posts (kept on the phone, like the website's localStorage) ──────────────────────────────────────────────

internal class PostLikes(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sb_home_post_likes", Context.MODE_PRIVATE)
    fun all(): Set<String> = prefs.getStringSet("liked", emptySet()).orEmpty()
    fun toggle(id: String): Set<String> {
        val now = all().toMutableSet().apply { if (!add(id)) remove(id) }
        prefs.edit().putStringSet("liked", now).apply()
        return now
    }
}

// ── class cover pictures (the same files the class page uses: covers/Classes Cards/Another-Look) ───────────────────────────────────

private val coverCache = LruCache<String, ImageBitmap>(24)

internal fun coverFile(classId: String): String? {
    val f = when (classId) {
        "cls-pg" -> "PG"; "cls-nur" -> "Nursery"; "cls-kg" -> "KG"
        else -> Regex("^cls(\\d+)$").find(classId)?.groupValues?.get(1)
    } ?: return null
    return "site/covers/Classes Cards/Another-Look/$f.webp"
}

@Composable
private fun rememberAssetImage(path: String?): ImageBitmap? {
    val context = LocalContext.current
    val img by produceState(path?.let { coverCache.get(it) }, path) {
        if (path == null || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { s ->
                    BitmapFactory.decodeStream(s, null, BitmapFactory.Options().apply { inSampleSize = 1 })?.asImageBitmap()
                }
            }.getOrNull()
        }?.also { coverCache.put(path, it) }
    }
    return img
}

@Composable
internal fun AssetImage(path: String?, modifier: Modifier, contentScale: ContentScale = ContentScale.Crop, alignment: Alignment = Alignment.Center) {
    val img = rememberAssetImage(path)
    if (img != null) Image(img, null, modifier, contentScale = contentScale, alignment = alignment)
}

private const val LOGO = "site/logo_tuitionhub_trans.png"

// ── Stories ───────────────────────────────────────────────────────────────────────────────────────────────────────────────────

private fun level(classId: String): Pair<String, Color> {
    val n = Regex("^cls(\\d+)$").find(classId)?.groupValues?.get(1)?.toIntOrNull() ?: return "Early Years" to Color(0xFFEC4899)
    return when {
        n <= 5 -> "Primary" to Color(0xFFF59E0B)
        n <= 8 -> "Middle" to Color(0xFF10B981)
        n <= 10 -> "Matric" to Color(0xFF0284C7)
        else -> "Intermediate" to Color(0xFF7C3AED)
    }
}

private val GRADS = listOf(
    0xFF0EA5E9 to 0xFF1D4ED8, 0xFF22C55E to 0xFF0F766E, 0xFFF59E0B to 0xFFC2410C, 0xFFA855F7 to 0xFF6D28D9,
    0xFFEC4899 to 0xFFBE123C, 0xFF14B8A6 to 0xFF0E7490, 0xFF6366F1 to 0xFF312E81, 0xFFF97316 to 0xFFB91C1C,
).map { Color(it.first) to Color(it.second) }

/** The Play Group, Nursery and KG classes come first when the catalogue has them, then Class 1 to 12. */
private fun storyOrder(c: ClassDto): Int = when (c.id) {
    "cls-pg" -> -3; "cls-nur" -> -2; "cls-kg" -> -1
    else -> Regex("(\\d+)").find(c.id)?.value?.toIntOrNull() ?: 99
}

@Composable
internal fun StoriesRow(catalog: Catalog?, onAll: () -> Unit, onClass: (String) -> Unit) {
    val classes = remember(catalog) { catalog?.classes.orEmpty().sortedBy(::storyOrder) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val big = maxWidth >= 760.dp
        val w = if (big) 140.dp else 104.dp
        val h = if (big) 250.dp else 180.dp
        LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics { contentDescription = "Classes" },
            contentPadding = PaddingValues(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "all") { AllClassesStory(classes.size, w, h, big, onAll) }
            items(classes.withIndex().toList(), key = { it.value.id }) { (i, c) -> ClassStory(c, GRADS[i % GRADS.size], w, h, big) { onClass(c.id) } }
        }
    }
}

@Composable
private fun AllClassesStory(count: Int, w: Dp, h: Dp, big: Boolean, onClick: () -> Unit) {
    val top = if (big) .72f else .60f
    Box(
        Modifier.width(w).height(h).clip(RoundedCornerShape(12.dp)).background(Color.White).border(0.5.dp, Color(0x22000000), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).semantics { contentDescription = "All classes" },
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(top).background(Color.White)) {
            listOf(listOf("cls-pg", "cls3"), listOf("cls7", "cls10")).forEach { row ->
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    row.forEachIndexed { i, id ->
                        Box(Modifier.weight(1f).fillMaxHeight().padding(start = if (i == 1) 2.dp else 0.dp, bottom = 2.dp).background(Color(0xFFE0F2FE))) {
                            AssetImage(coverFile(id), Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        // the plus sits on the line between the collage and the name, like Facebook's "Create story"
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val y = maxHeight * top - 18.dp
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = y).size(36.dp).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape).background(FbBlue),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("All Classes", fontWeight = FontWeight.Bold, fontSize = if (big) 14.sp else 12.5.sp, color = FbInk)
            Text("${fmt(count)} classes", fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, color = FbMuted)
        }
    }
}

@Composable
private fun ClassStory(c: ClassDto, g: Pair<Color, Color>, w: Dp, h: Dp, big: Boolean, onClick: () -> Unit) {
    val (lvName, lv) = level(c.id)
    val dark = Color(0xFF0B1220)
    Box(
        Modifier.width(w).height(h).clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(g.first, g.second), start = Offset(0f, 0f), end = Offset(300f, 600f)))
            .clickable(onClick = onClick).semantics { contentDescription = "Open ${c.name}" },
    ) {
        Text(
            c.subjects.firstOrNull()?.emoji ?: "📘", fontSize = if (big) 56.sp else 42.sp,
            modifier = Modifier.align(BiasAlignment(0f, -0.25f)),
        )
        AssetImage(coverFile(c.id), Modifier.fillMaxSize(), alignment = BiasAlignment(0f, -0.4f))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .25f), .22f to Color.Transparent, .48f to Color.Transparent,
                    .82f to lerp(lv, dark, .45f), 1f to dark,
                ),
            ),
        )
        Text(
            lvName.uppercase(Locale.US), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = if (big) 10.sp else 8.5.sp, letterSpacing = .5.sp,
            modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .85f)).padding(1.5.dp)
                .clip(RoundedCornerShape(50)).background(lv).padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(start = 9.dp, end = 9.dp, bottom = 10.dp)) {
            Text(c.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = if (big) 16.sp else 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.padding(top = 3.dp, bottom = 3.dp).width(if (big) 60.dp else 46.dp).height(if (big) 3.dp else 2.dp).background(lv))
            Text("📚 ${fmt(c.subjects.size)} subjects", color = Color.White.copy(alpha = .95f), fontSize = if (big) 11.sp else 9.5.sp, maxLines = 1)
        }
    }
}

// ── posts ─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

internal class ArtTheme(val a: Long, val a2: Long, val bg1: Long, val bg2: Long)

private val THEMES = mapOf(
    "blue" to ArtTheme(0xFF0B3B8F, 0xFF1D4ED8, 0xFFF0F9FF, 0xFFBFDBFE),
    "green" to ArtTheme(0xFF14532D, 0xFF16A34A, 0xFFF0FDF4, 0xFFBBF7D0),
    "teal" to ArtTheme(0xFF134E4A, 0xFF0D9488, 0xFFF0FDFA, 0xFF99F6E4),
    "sky" to ArtTheme(0xFF0C4A6E, 0xFF0284C7, 0xFFF0F9FF, 0xFFBAE6FD),
    "violet" to ArtTheme(0xFF3B0764, 0xFF7C3AED, 0xFFFAF5FF, 0xFFDDD6FE),
    "amber" to ArtTheme(0xFF7C2D12, 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A),
    "rose" to ArtTheme(0xFF881337, 0xFFE11D48, 0xFFFFF1F2, 0xFFFECDD3),
)

/** A chip in a post's picture: icon, number, label and its colour (g green, p violet, a amber, r rose). */
internal class ArtChip(val icon: String, val value: String, val label: String, val kind: Char)

internal class StatPost(
    val id: String, val theme: String, val title: String, val num: String, val unit: String, val deco: String, val text: String,
    val chips: List<ArtChip>, val tag: String,
    /** null = a SpaceBook page post; a name = the student's own "Only me" post */
    val author: String? = null,
    val hash: String = "#SpaceBook",
    val goalPct: Int? = null,
    val bars: List<Pair<String, Int>>? = null,
)

/** The project's numbers, the seven posts of posts() in sb-home-fb.js; the counts are the app's own (ProjectWords), with the same fallbacks. */
internal fun projectPosts(words: ProjectWords?): List<StatPost> {
    val t: ProjectTotals = words?.totals ?: ProjectTotals()
    val p: WordCounts = words?.project ?: WordCounts()
    val langs = listOf(ArtChip("Aa", fmt(p.en), "English", 'g'), ArtChip("ا", fmt(p.ur), "Urdu", 'p'), ArtChip("ښ", fmt(p.ps), "Pashto", 'a'), ArtChip("ع", fmt(p.ar), "Arabic", 'r'))
        .filter { it.value != "0" }
    return listOf(
        StatPost("books", "blue", "Total Books", fmt(t.books), "Books", "📚", "Our growing collection of knowledge! 🚀",
            listOf(ArtChip("🏛️", fmt(t.curriculumBooks), "Gov", 'g'), ArtChip("💼", fmt(t.books - t.curriculumBooks), "Private / ECE", 'p')), "More Books. A Brighter Future."),
        StatPost("chapters", "green", "Total Chapters", fmt(t.chapters), "Chapters", "📑", "Every unit of every textbook, chapter by chapter. 📑",
            listOf(ArtChip("🏛️", fmt(t.govChapters), "Gov Units", 'g'), ArtChip("💼", fmt(t.chapters - t.govChapters), "Private", 'p')), "One Chapter at a Time."),
        StatPost("topics", "teal", "Syllabus Topics", fmt(t.topics), "Topics", "📌", "Every concept of the syllabus, explained. 📌",
            listOf(ArtChip("🏛️", fmt(t.govTopics), "Gov", 'g'), ArtChip("💼", fmt(t.topics - t.govTopics), "Private", 'p')), "Every Concept Covered."),
        StatPost("pages", "sky", "Textbook Volume", fmt(t.pages), "Pages", "📖", "Whole textbooks, page by page, on any phone or computer. 📖",
            listOf(ArtChip("✨", fmt(t.digitalPages), "Interactive digital pages", 'g')), "Read Anywhere, Anytime."),
        StatPost("words", "violet", "Text Corpus", String.format(Locale.US, "%.1fM", t.words / 1e6), "Words", "💬",
            "${fmtL(t.words)} words of textbook text in four languages. 💬", langs, "Four Languages, One Library."),
        StatPost("questions", "amber", "Question Bank", fmt(t.totalQuestions), "Questions", "🎯", "Solved SLOs, MCQs and exercises, ready for practice. 🎯",
            listOf(ArtChip("🎯", fmt(t.mcq), "MCQs", 'g'), ArtChip("❓", fmt(t.short), "Short", 'p'), ArtChip("📝", fmt(t.long), "Long", 'a'), ArtChip("🔢", fmt(t.num), "Numericals", 'r')),
            "Practice Makes Perfect."),
        StatPost("examples", "rose", "Worked Examples", fmt(t.workedExamples), "Solutions", "💡", "Step-by-step solutions for every worked example. 💡",
            listOf(ArtChip("🧪", fmt(t.task), "Tasks / Exercises", 'g'), ArtChip("✏️", fmt(t.fill), "Fill in blanks", 'p')), "Learn Step by Step."),
    )
}

private fun fmtL(n: Long): String = java.text.NumberFormat.getIntegerInstance(Locale.US).format(n)

/** The student's progress today, from the phone's own study record (the Tests Preps practice). */
internal class MyNumbers(
    val studied: Int, val correct: Int, val wrong: Int, val accuracy: Int, val streak: Int, val todayMinutes: Int,
    val todayQuestions: Int, val goal: Int, val week: List<Pair<String, Int>>,
) {
    val goalPct get() = if (goal > 0) minOf(100, Math.round(100f * todayQuestions / goal)) else 0

    companion object {
        /** The website's default daily goal (getStudyStats: dailyGoal || 20). */
        const val DEFAULT_GOAL = 20

        fun of(prep: PrepSnapshot): MyNumbers {
            val t = prep.tests.totals
            // minutes studied on each of the last 7 days, oldest first; the day letters count back from today
            val mins = prep.tests.week.takeLast(7).let { List(7 - it.size) { 0 } + it }
            val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1
            val week = mins.mapIndexed { i, m -> days[((today - (6 - i)) % 7 + 7) % 7] to m }
            return MyNumbers(
                studied = maxOf(prep.usage.studiedQuestions, t.questions), correct = t.correct, wrong = (t.questions - t.correct).coerceAtLeast(0),
                accuracy = t.accuracy, streak = t.streak, todayMinutes = mins.last(), todayQuestions = t.todayQuestions, goal = DEFAULT_GOAL, week = week,
            )
        }
    }
}

/** The student's own numbers as posts (myPosts() in sb-home-fb.js), each "Only me". */
internal fun myPosts(n: MyNumbers, who: String): List<StatPost> {
    val grade = when { n.accuracy >= 75 -> Triple("🌟", "Distinction", 'g'); n.accuracy >= 60 -> Triple("👍", "Good progress", 'a'); else -> Triple("📖", "Practice needed", 'r') }
    val weekTotal = n.week.sumOf { it.second }
    return listOf(
        StatPost("my-studied", "blue", "Studied Questions", fmt(n.studied), if (n.studied == 1) "Question" else "Questions", "📝",
            "Questions I have practised across all subjects. 📝", listOf(ArtChip("✅", fmt(n.correct), "Correct", 'g'), ArtChip("❌", fmt(n.wrong), "To revise", 'r')),
            "Every Question Counts.", author = who, hash = "#MySpaceBook"),
        StatPost("my-accuracy", "violet", "My Accuracy", "${n.accuracy}%", "Correct", "🎯", "How many of my answers were right. 🎯",
            listOf(ArtChip(grade.first, "", grade.second, grade.third)), "Aim for the Top.", author = who, hash = "#MySpaceBook"),
        StatPost("my-streak", "amber", "Study Streak", fmt(n.streak), if (n.streak == 1) "Day" else "Days", "🔥", "Days in a row I have studied. 🔥",
            listOf(ArtChip("💪", "", "Keep the momentum", 'a')), "Don't Break the Chain.", author = who, hash = "#MySpaceBook"),
        StatPost("my-time", "teal", "Study Time Today", fmt(n.todayMinutes), "Minutes", "⏱️", "Time I spent studying today. ⏱️",
            emptyList(), "Small Steps, Big Results.", author = who, hash = "#MySpaceBook"),
        StatPost("my-goal", "green", "Today's Goal", "${fmt(n.todayQuestions)} / ${fmt(n.goal)}", "Questions", "🏁", "My progress towards today's study goal. 🏁",
            listOf(ArtChip("📈", "${n.goalPct}%", "done", 'g')), "Daily Practice, Better Exams.", author = who, hash = "#MySpaceBook", goalPct = n.goalPct),
        StatPost("my-week", "sky", "7-Day Activity", "", "", "📈", "My study practice over the last 7 days. 📈",
            listOf(ArtChip("⏱️", fmt(weekTotal), "minutes this week", 'g')), "Consistency Wins.", author = who, hash = "#MySpaceBook", bars = n.week),
    )
}

internal fun shareStatPost(context: Context, p: StatPost) {
    val text = "${p.title}: ${if (p.num.isNotEmpty()) "${p.num} ${p.unit}" else p.text} on SpaceBook #SpaceBook\nhttps://spacebook.pk/"
    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "SpaceBook"); putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** A white card as on Facebook: full width on a phone, rounded when there is room around it. */
@Composable
internal fun FbCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val round = if (maxWidth >= 600.dp) 12.dp else 0.dp
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(round), color = Color.White, shadowElevation = 1.dp) { Column { content() } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatPostCard(p: StatPost, liked: Boolean, onLike: () -> Unit, onComment: () -> Unit, onShare: () -> Unit) {
    val th = THEMES[p.theme] ?: THEMES.getValue("blue")
    val a = Color(th.a); val a2 = Color(th.a2)
    FbCard {
        // who posted it
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (p.author == null) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF0C2A57)), contentAlignment = Alignment.Center) {
                    AssetImage(LOGO, Modifier.size(28.dp), ContentScale.Fit)
                }
            } else {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)))), contentAlignment = Alignment.Center) {
                    Text(p.author.firstOrNull()?.uppercase() ?: "Y", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
            }
            Column(Modifier.padding(start = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.author ?: "SpaceBook", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FbInk)
                    if (p.author == null) Icon(Icons.Rounded.Verified, "Verified", tint = FbBlue, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (p.author == null) "KPK Portal · " else "My progress · ", color = FbMuted, fontSize = 12.sp)
                    Icon(if (p.author == null) Icons.Outlined.Public else Icons.Outlined.Lock, null, tint = FbMuted, modifier = Modifier.size(12.dp))
                    if (p.author != null) Text(" Only me", color = FbMuted, fontSize = 12.sp)
                }
            }
        }
        Text(p.text, fontSize = 15.sp, color = FbInk, lineHeight = 21.sp, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp))
        Text(p.hash, fontSize = 15.sp, color = Color(0xFF0866FF), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp))

        // the picture
        Box(
            Modifier.fillMaxWidth().heightIn(min = 280.dp)
                .drawBehind {
                    drawRect(Brush.radialGradient(listOf(Color.White, Color(th.bg1), Color(th.bg2)), center = Offset.Zero, radius = size.maxDimension * 1.1f))
                }
                .semantics { contentDescription = "${p.title}: ${p.num} ${p.unit}" },
        ) {
            Text("🎓\n⚛️ ✨", fontSize = 22.sp, lineHeight = 32.sp, textAlign = TextAlign.End, modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp).alpha(.35f))
            Text(p.deco, fontSize = 76.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp).rotate(-6f))
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AssetImage(LOGO, Modifier.size(32.dp), ContentScale.Fit)
                    Column(Modifier.padding(start = 6.dp)) {
                        Row {
                            Text("Space", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF0F172A))
                            Text("Book", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = a2)
                        }
                        Text("Read · Learn · Grow", fontSize = 11.sp, color = Color(0xFF334155))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.width(4.dp).height(22.dp).rotate(-30f).background(Color(0xFFFACC15), RoundedCornerShape(2.dp)))
                    Text(
                        p.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(a).padding(horizontal = 18.dp, vertical = 4.dp),
                    )
                    Box(Modifier.width(4.dp).height(22.dp).rotate(30f).background(Color(0xFFFACC15), RoundedCornerShape(2.dp)))
                }
                if (p.num.isNotEmpty()) Row(verticalAlignment = Alignment.Bottom) {
                    Text(p.num, color = a2, fontWeight = FontWeight.Black, fontSize = if (p.num.length > 9) 40.sp else 54.sp, lineHeight = 56.sp)
                    Text(" ${p.unit}", color = a, fontWeight = FontWeight.Black, fontSize = 26.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
                p.goalPct?.let { pct ->
                    Box(Modifier.fillMaxWidth(.86f).height(16.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .75f))) {
                        Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFF22C55E), a2))))
                    }
                }
                p.bars?.let { WeekBars(it, a, a2) }
                if (p.chips.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.chips.forEach { ArtChipView(it) }
                }
                Column(Modifier.fillMaxWidth().padding(top = 6.dp, end = 70.dp)) {
                    Text(p.tag, fontFamily = FontFamily.Cursive, fontStyle = FontStyle.Italic, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Box(Modifier.width(150.dp).height(3.dp).background(Color(0xFFF59E0B)))
                }
            }
        }

        if (liked) Row(Modifier.padding(start = 14.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFF0866FF)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ThumbUp, null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
            Text("You like this", color = FbMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        }
        HorizontalDivider(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp), color = FbLine)
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            PostAction(if (liked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp, "Like", if (liked) Color(0xFF0866FF) else FbMuted, onLike)
            PostAction(Icons.Outlined.ChatBubbleOutline, "Comment", FbMuted, onComment)
            PostAction(Icons.AutoMirrored.Outlined.Reply, "Share", FbMuted, onShare, mirror = true)
        }
    }
}


@Composable
private fun androidx.compose.foundation.layout.RowScope.PostAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit, mirror: Boolean = false) {
    Row(
        Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp).then(if (mirror) Modifier.graphicsFlip() else Modifier))
        Text(label, color = tint, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 7.dp))
    }
}

private fun Modifier.graphicsFlip() = this.scale(scaleX = -1f, scaleY = 1f)

@Composable
private fun ArtChipView(c: ArtChip) {
    val (bg, fg) = when (c.kind) {
        'g' -> Color(0xFFDCFCE7) to Color(0xFF14532D)
        'p' -> Color(0xFFEDE9FE) to Color(0xFF4C1D95)
        'a' -> Color(0xFFFEF3C7) to Color(0xFF78350F)
        'r' -> Color(0xFFFFE4E6) to Color(0xFF881337)
        else -> Color.White to Color(0xFF0F172A)
    }
    Row(Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(c.icon, fontSize = 13.sp, color = fg)
        if (c.value.isNotEmpty()) Text(" ${c.value}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = fg)
        Text(" ${c.label}", fontSize = 13.sp, color = fg)
    }
}

@Composable
private fun WeekBars(days: List<Pair<String, Int>>, a: Color, a2: Color) {
    val max = maxOf(5, days.maxOfOrNull { it.second } ?: 0)
    Row(Modifier.fillMaxWidth(.92f).height(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        days.forEachIndexed { i, (day, v) ->
            val today = i == days.lastIndex
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text(fmt(v), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = a)
                val frac = maxOf(.06f, v.toFloat() / max)
                Box(
                    Modifier.padding(vertical = 3.dp).widthIn(max = 40.dp).fillMaxWidth().fillMaxHeight(frac * .78f)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(Brush.verticalGradient(if (today) listOf(Color(0xFF4ADE80), Color(0xFF16A34A)) else listOf(Color(0xFF38BDF8), a2))),
                )
                Text(day, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (today) Color(0xFF15803D) else Color(0xFF334155))
            }
        }
    }
}

/** "📊 Show the detailed statistics …" under the posts; the old Project Stats / My Stats content opens below it. */
@Composable
internal fun MoreStatsButton(open: Boolean, label: String, onClick: () -> Unit) {
    FbCard {
        Text(
            if (open) "▲ Hide the detailed statistics" else label, color = FbBlue, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp),
        )
    }
}

/** The News Feed's filter bar on Home: All posts, 📊 Project Stats (on by default) and Refresh. */
@Composable
internal fun HomeFeedFilters(stats: Boolean, onAll: () -> Unit, onStats: () -> Unit, onRefresh: () -> Unit, onBlocked: (() -> Unit)? = null) {
    val colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFE7F3FF), selectedLabelColor = Color(0xFF0369A1))
    Row(Modifier.fillMaxWidth().background(Color.White).horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !stats, onClick = onAll, label = { Text("All posts", fontWeight = if (!stats) FontWeight.Bold else FontWeight.Medium) }, colors = colors)
        FilterChip(selected = stats, onClick = onStats, label = { Text("Project Stats", fontWeight = if (stats) FontWeight.Bold else FontWeight.Medium) }, leadingIcon = { Icon(SbIcons.Stats, null, modifier = Modifier.size(16.dp)) }, colors = colors)
        FilterChip(selected = false, onClick = onRefresh, label = { Text("↻ Refresh") }, colors = colors)
        if (onBlocked != null) FilterChip(selected = false, onClick = onBlocked, label = { Text("🚫 Blocked") }, colors = colors)
    }
}

/** The SpaceBook posts as list items, shared by the News Feed's Project Stats filter and the Project Stats tab. */
internal fun LazyListScope.statPostItems(posts: List<StatPost>, liked: Set<String>, onLike: (String) -> Unit, onComment: () -> Unit, onShare: (StatPost) -> Unit) {
    posts.forEach { p ->
        item(key = "post-" + p.id) {
            StatPostCard(p, p.id in liked, onLike = { onLike(p.id) }, onComment = onComment, onShare = { onShare(p) })
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ── wide screens: shortcuts on the left, "Your progress" on the right ─────────────────────────────────────────────────────────────

private val SHORTCUTS = listOf(
    Shortcut("subjects", SbIcons.Subjects, "Subjects & Units", 0xFFE0F2FE, 0xFF0284C7), Shortcut("tests-preps", SbIcons.TestsPreps, "Tests Preps", 0xFFEDE9FE, 0xFF7C3AED),
    Shortcut("papers", SbIcons.Papers, "Papers", 0xFFD1FAE5, 0xFF059669), Shortcut("create-test", SbIcons.CreateTest, "Create Test", 0xFFFFE4E6, 0xFFE11D48),
    Shortcut("assistant", SbIcons.Assistant, "Ask SpaceBook", 0xFFE0E7FF, 0xFF4F46E5), Shortcut("study-plan", SbIcons.StudyPlan, "Study Plan", 0xFFFEF3C7, 0xFFD97706),
    Shortcut("games", SbIcons.Games, "Games", 0xFFFCE7F3, 0xFFDB2777), Shortcut("grammar-stats", SbIcons.GrammarStats, "Grammar Stats", 0xFFCCFBF1, 0xFF0D9488),
    Shortcut("saved", SbIcons.Saved, "Saved", 0xFFF3E8FF, 0xFF9333EA),
).filter { Features.on(it.key) } // Papers and Games are switched off for now (ui/Features.kt)

/** One shortcut: the website's line icon (sb-home-fb.js) in [ink] on a soft circle of [bg]. */
private class Shortcut(val key: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String, val bg: Long, val ink: Long)

@Composable
internal fun ShortcutsColumn(name: String, onAccount: () -> Unit, onSection: (String) -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
        ShortcutRow(onAccount) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)))), contentAlignment = Alignment.Center) {
                Text(name.firstOrNull()?.uppercase() ?: "G", color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            Text(name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = FbInk, modifier = Modifier.padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SHORTCUTS.forEach { s ->
            ShortcutRow({ onSection(s.key) }) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(s.bg)), contentAlignment = Alignment.Center) { Icon(s.icon, null, tint = Color(s.ink), modifier = Modifier.size(20.dp)) }
                Text(s.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = FbInk, modifier = Modifier.padding(start = 12.dp))
            }
        }
        HorizontalDivider(Modifier.padding(top = 12.dp), color = Color(0xFFCED0D4))
        Text("SpaceBook © 2026 · KPK Textbook Board", fontSize = 11.sp, color = FbMuted, modifier = Modifier.padding(8.dp))
    }
}

@Composable
private fun ShortcutRow(onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
internal fun ProgressCard(n: MyNumbers, onPractice: () -> Unit, onMyStats: () -> Unit, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = Color.White, shadowElevation = 1.dp) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)) {
            Text("Your progress", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = FbMuted, modifier = Modifier.padding(bottom = 6.dp))
            listOf(
                "🔥 Streak" to "${fmt(n.streak)} ${if (n.streak == 1) "day" else "days"}", "🎯 Accuracy" to "${n.accuracy}%",
                "📝 Studied questions" to fmt(n.studied), "⏱️ Study time today" to "${fmt(n.todayMinutes)} min",
            ).forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                    Text(k, fontSize = 14.sp, color = FbInk, modifier = Modifier.weight(1f))
                    Text(v, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = FbInk)
                }
                HorizontalDivider(color = FbLine)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)) {
                Text("Today's goal", fontSize = 13.sp, color = FbMuted, modifier = Modifier.weight(1f))
                Text("${fmt(n.todayQuestions)} / ${fmt(n.goal)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FbMuted)
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(FbLine)) {
                Box(Modifier.fillMaxWidth(n.goalPct / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFF22C55E), FbBlue))))
            }
            Text(
                "🚀 Continue daily practice", color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(FbBlue).clickable(onClick = onPractice).padding(10.dp),
            )
            Text(
                "See all my stats", color = FbBlue, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onMyStats).padding(top = 8.dp),
            )
        }
    }
}
