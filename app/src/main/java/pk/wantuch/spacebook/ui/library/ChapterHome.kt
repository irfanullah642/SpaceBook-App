package pk.wantuch.spacebook.ui.library

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.model.WordCounts
import pk.wantuch.spacebook.domain.model.ClassDto
import pk.wantuch.spacebook.domain.model.SubjectDto
import pk.wantuch.spacebook.domain.model.splitTitle
import pk.wantuch.spacebook.ui.components.SbIcons

/*
 * A book's chapters in the Chapter Reader's dark navy look (Irfan, 2026-11-24; the website's public/sb-reader.* draws the same):
 * a chapter banner (English and Urdu title, class and book, the two download buttons), "Continue reading", the chapter list with the
 * chapter being read, the locked ones (the same AppViewModel.canRead rule as before) and the book's vocabulary (js/word_stats_summary.js,
 * the Word Stats numbers). The chapter itself opens in the reader, where Lessons view / Textbook pages switch (ui/reader/LessonsView.kt).
 */

private val RdBg1: Color get() = tx(0xFF040A1D)
private val RdBg2: Color get() = tx(0xFF0A1A46)
private val RdMute: Color get() = tx(0xFF9FB3D6)
private val RdCyan: Color get() = tx(0xFF22D3EE)
private val RdGreen: Color get() = tx(0xFF4ADE80)
private val ROW_COLORS = listOf(0xFF3B82F6, 0xFF22C55E, 0xFFA855F7, 0xFFEC4899, 0xFFF59E0B, 0xFF06B6D4, 0xFF8B5CF6, 0xFF10B981).map { Color(it) }

/** the book's distinct words (the website's Word Stats numbers), null when the book has none */
internal object BookWords {
    private var cache: Map<String, WordCounts>? = null
    fun of(context: Context, subjectId: String): WordCounts? {
        val all = cache ?: runCatching {
            val js = context.assets.open("site/js/word_stats_summary.js").bufferedReader().use { it.readText() }
            val o = Json.parseToJsonElement(js.substring(js.indexOf('{'), js.lastIndexOf('}') + 1)).jsonObject
            (o["subjects"]?.jsonObject ?: return@runCatching emptyMap<String, WordCounts>()).mapValues { (_, v) ->
                val m = v.jsonObject
                fun n(k: String) = m[k]?.jsonPrimitive?.intOrNull ?: 0
                WordCounts(en = n("en"), ur = n("ur"), ps = n("ps"), ar = n("ar"), all = n("all"))
            }
        }.getOrDefault(emptyMap()).also { cache = it }
        return all[subjectId]?.takeIf { it.all > 0 }
    }
}

@Composable
internal fun ChapterHome(
    subject: SubjectDto?, cls: ClassDto?, position: ReadingPosition?, onBack: () -> Unit, onOpenChapter: (Int, String) -> Unit,
    locked: (Int) -> Boolean = { false }, focus: Int = 0, onPlans: () -> Unit = {},
) {
    val tabSpec = position?.tab?.takeIf { Regex("[a-z0-9_-]+").matches(it) }?.let { "=$it" }.orEmpty()
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(RdBg2, RdBg1)))) {
        if (subject == null) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📘", fontSize = 40.sp); Text("Book not found", color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Go back and pick another book.", color = RdMute)
            }
            return@Box
        }
        val words = remember(subject.id) { BookWords.of(context, subject.id) }
        val cur = (position?.chapterIndex ?: focus).coerceIn(0, (subject.chapters.size - 1).coerceAtLeast(0))
        val curTitle = splitTitle(subject.chapters.getOrNull(cur)?.t.orEmpty())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = if (maxWidth > 700.dp) 2 else 1
            LazyVerticalGrid(
                GridCells.Fixed(cols), Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 212.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Banner(subject, cls, curTitle.primary.ifBlank { subject.name }, curTitle.local, cur, onBack, locked, onPlans)
                }
                if (position != null) item(span = { GridItemSpan(maxLineSpan) }) {
                    val t = splitTitle(position.chapterTitle)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(tc(0xFF15803D), tc(0xFF16A34A), tc(0xFF0E7490))))
                            .border(1.dp, tc(0x9986EFAC), RoundedCornerShape(16.dp))
                            .clickable { onOpenChapter(position.chapterIndex, "") }.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("▶", color = tf(Color.White), fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Continue reading", color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text(t.primary + (if (position.pageCount > 0) " · page ${position.page + 1}" else ""), color = tf(0xFFDCFCE7), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("CHAPTERS · ${subject.chapters.size}", color = RdCyan, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 1.6.sp, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                }
                items(subject.chapters.size, key = { it }) { i ->
                    ChapterRow(i, subject.chapters[i].t, active = i == cur && position != null, locked = locked(i)) { onOpenChapter(i, tabSpec) }
                }
                if (words != null) item(span = { GridItemSpan(maxLineSpan) }) { Vocabulary(cls?.name.orEmpty(), subject.name, words) }
            }
        }
    }
}

@Composable
private fun Banner(subject: SubjectDto, cls: ClassDto?, title: String, titleUr: String, cur: Int, onBack: () -> Unit, locked: (Int) -> Boolean, onPlans: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    // a compact card (Irfan, 2026-11-24): back + badges in one row, the titles under it, the two download buttons alike
    Column(
        Modifier.fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = RdCyan, spotColor = RdCyan)
            .clip(shape)
            .background(Brush.linearGradient(listOf(tc(0xFF0E225C), tc(0xFF0A1842), tc(0xFF221250))))
            .border(1.dp, tc(0x5267E8F9), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tc(0x1F22D3EE)).border(1.dp, tc(0x6622D3EE), RoundedCornerShape(10.dp))) {
                Icon(SbIcons.Back, "Back", tint = tf(0xFFA5F3FC), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                listOfNotNull(cls?.name, subject.name).joinToString(" · "), color = tf(0xFFE0F2FE), fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(10.dp)).background(tc(0x1F22D3EE)).border(1.dp, tc(0x8022D3EE), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Unit ${cur + 1}", color = tf(Color.White), fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF3B82F6)))).padding(horizontal = 9.dp, vertical = 4.dp))
        }
        val words = title.trim().split(Regex("\\s+"))
        Text(
            buildAnnotatedString {
                if (words.size > 1) { append(words.dropLast(1).joinToString(" ") + " "); withStyle(SpanStyle(color = RdGreen)) { append(words.last()) } } else append(title)
            },
            color = tf(Color.White), fontSize = 21.sp, fontWeight = FontWeight.Black, lineHeight = 25.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
        Text(
            "Chapter ${cur + 1} of ${subject.chapters.size} · Lessons and textbook pages", color = tf(0xFFCBD5E1), fontSize = 12.sp, lineHeight = 15.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp, top = 1.dp),
        )
        if (titleUr.isNotBlank()) Text(
            titleUr, color = tf(0xFFFDE68A), fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = TextStyle(textDirection = TextDirection.Rtl), textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth().padding(top = 2.dp, end = 2.dp),
        )
        // the book's two download buttons (offline cache, chapter PDFs): side by side on a wide screen, else one under the other, full width
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            if (maxWidth >= 520.dp) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DownloadAllChapters(subject.id, subject.name, Modifier.weight(1f), fill = true, allowed = !locked(9999), onBuy = onPlans)
                DownloadChaptersPdf(subject, cls?.id.orEmpty(), locked, Modifier.weight(1f), fill = true)
            } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DownloadAllChapters(subject.id, subject.name, Modifier.fillMaxWidth(), fill = true, allowed = !locked(9999), onBuy = onPlans)
                DownloadChaptersPdf(subject, cls?.id.orEmpty(), locked, Modifier.fillMaxWidth(), fill = true)
            }
        }
    }
}

@Composable
private fun ChapterRow(i: Int, raw: String, active: Boolean, locked: Boolean, onClick: () -> Unit) {
    val t = splitTitle(raw)
    val c = ROW_COLORS[i % ROW_COLORS.size]
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 66.dp)
            .then(if (active) Modifier.shadow(10.dp, shape, ambientColor = RdCyan, spotColor = RdCyan) else Modifier)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(lerp(c, tc(0xFF0B1A46), if (locked) 0.82f else 0.62f), tc(0xEB0B1A46))))
            .border(if (active) 1.5.dp else 1.dp, if (active) RdCyan else c.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick)
            .semantics { if (locked) contentDescription = "Chapter ${i + 1}, needs a plan" }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        active -> Brush.linearGradient(listOf(tc(0xFF16A34A), RdGreen))
                        locked -> Brush.linearGradient(listOf(tc(0xFF475569), tc(0xFF64748B)))
                        else -> Brush.linearGradient(listOf(c, lerp(c, Color.White, 0.35f)))
                    },
                ),
            contentAlignment = Alignment.Center,
        ) { Text(t.number.ifBlank { "${i + 1}" }.padStart(2, '0'), color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.primary, color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (t.local.isNotBlank()) Text(t.local, color = tf(0xFFA5B4FC), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(textDirection = TextDirection.Rtl), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.width(8.dp))
        when {
            locked -> Text("🔒", fontSize = 18.sp)
            active -> Text("📖", fontSize = 18.sp)
            else -> Box(Modifier.size(30.dp).clip(CircleShape).border(1.dp, tc(0x66FFFFFF), CircleShape), contentAlignment = Alignment.Center) { Text("›", color = tf(Color.White), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun Vocabulary(className: String, bookName: String, w: WordCounts) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(shape)
            .background(Brush.linearGradient(listOf(tc(0xD90E225C), tc(0xCC221250))))
            .border(1.dp, tc(0x4767E8F9), shape).padding(12.dp),
    ) {
        Text(
            buildAnnotatedString { append("Vocabulary of "); withStyle(SpanStyle(color = tf(0xFFFBBF24))) { append(className) }; append(" $bookName") },
            color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 15.sp,
        )
        Text("Distinct words in this book (the Word Stats numbers)", color = tf(0xFFA5B4FC), fontSize = 12.sp)
        Spacer(Modifier.size(8.dp))
        val tiles = listOf(
            Triple("Distinct Words", w.all, tc(0xFF0EA5E9)), Triple("English Words", w.en, tc(0xFF22C55E)), Triple("Urdu Words", w.ur, tc(0xFFA855F7)),
            Triple("Pashto Words", w.ps, tc(0xFFF59E0B)), Triple("Arabic Words", w.ar, tc(0xFFEC4899)),
        )
        val marks = listOf("Aa", "En", "ا", "ښ", "ع")
        tiles.chunked(2).forEachIndexed { r, pair ->
            Row(Modifier.fillMaxWidth().padding(top = if (r == 0) 0.dp else 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { k, (label, n, c) ->
                    val idx = r * 2 + k
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(lerp(c, tc(0xFF0B1A46), 0.8f)).border(1.dp, c.copy(alpha = 0.55f), RoundedCornerShape(12.dp)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(lerp(c, Color.Black, 0.3f)), contentAlignment = Alignment.Center) { Text(marks[idx], color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(label, color = tf(0xFFCBD5E1), fontSize = 11.5.sp, maxLines = 1)
                            Text("%,d".format(n), color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 17.sp)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
