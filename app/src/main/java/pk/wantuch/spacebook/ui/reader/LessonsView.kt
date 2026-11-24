package pk.wantuch.spacebook.ui.reader

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray

/** one lesson of the section on screen: the page it is on (index for SBApp.go), its heading, first line and printed page number */
data class WebLesson(val p: Int, val t: String, val s: String, val l: String) {
    companion object {
        fun parse(json: String): List<WebLesson> = runCatching {
            val a = JSONArray(json)
            (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> WebLesson(o.optInt("p"), o.optString("t"), o.optString("s"), o.optString("l")) } }
        }.getOrDefault(emptyList())
    }
}

private val LV_COLORS = listOf(0xFF3B82F6, 0xFF22C55E, 0xFFA855F7, 0xFFEC4899, 0xFFF59E0B, 0xFF06B6D4, 0xFF8B5CF6, 0xFF10B981).map { Color(it) }

/** "Lessons view | Textbook pages": the switch at the top of the reader's two ways of reading a chapter (web: public/sb-reader.js) */
@Composable
fun ReadModeSwitch(lessons: Boolean, onLessons: () -> Unit, onPages: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(tc(0xF00B1A46)).border(1.dp, tc(0x59818CF8), RoundedCornerShape(14.dp)).padding(3.dp),
    ) {
        listOf(true to "▦  Lessons view", false to "📖  Textbook pages").forEach { (isL, label) ->
            val on = isL == lessons
            Text(
                label, color = if (on) Color.White else tx(0xFFCBD5E1), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(11.dp))
                    .background(if (on) Brush.horizontalGradient(listOf(tc(0xFF0891B2), tc(0xFF2563EB))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .semantics { role = Role.Tab; selected = on }
                    .clickable { if (isL) onLessons() else onPages() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * The Lessons view of the app's reader: every lesson (heading) of the section on screen as a numbered card, two columns on a tablet,
 * read from the same pages the Textbook pages view turns (reader_bridge.js SBApp.lessons). A card opens its page; the place in the book
 * is the reader's own, so switching back and forth never loses it.
 */
@Composable
fun LessonsView(
    lessons: List<WebLesson>?, section: String, title: String, currentPage: Int, onPick: (WebLesson) -> Unit, onPages: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tc(0xFF0A1A46), tc(0xFF040A1D))))) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = if (maxWidth > 700.dp) 2 else 1
            val list = lessons.orEmpty()
            val state = rememberLazyGridState()
            LaunchedEffect(list.size) {
                val i = list.indexOfFirst { it.p >= currentPage }
                if (i > 0) state.scrollToItem(i + 1)
            }
            LazyVerticalGrid(
                GridCells.Fixed(cols), Modifier.fillMaxSize(), state = state,
                contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth()) {
                        ReadModeSwitch(lessons = true, onLessons = {}, onPages = onPages)
                        if (title.isNotBlank()) Text(title, color = tf(Color.White), fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                        Text(
                            listOf(section, if (list.isNotEmpty()) "${list.size} lessons on ${list.map { it.p }.distinct().size} pages" else "").filter { it.isNotBlank() }.joinToString(" · "),
                            color = tf(0xFF94A3B8), fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                when {
                    lessons == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = tc(0xFF22D3EE)) }
                    }
                    list.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("This part has no separate lessons. Read it in Textbook pages.", color = tf(0xFFCBD5E1), fontSize = 14.sp, modifier = Modifier.padding(24.dp))
                    }
                    else -> itemsIndexed(list) { i, l -> LessonCard(i, l, l.p == currentPage) { onPick(l) } }
                }
            }
        }
    }
}

@Composable
private fun LessonCard(i: Int, l: WebLesson, here: Boolean, onClick: () -> Unit) {
    val c = LV_COLORS[i % LV_COLORS.size]
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clip(shape)
            .background(Brush.horizontalGradient(listOf(lerp(c, tc(0xFF0B1A46), 0.65f), tc(0xEB0B1A46))))
            .border(if (here) 1.5.dp else 1.dp, if (here) tc(0xFF22D3EE) else c.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(c, lerp(c, Color.White, 0.35f)))), contentAlignment = Alignment.Center) {
            Text("${i + 1}".padStart(2, '0'), color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(quranAnnotated("Page ${l.l} — ${l.t}"), color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (l.s.isNotBlank()) Text(quranAnnotated(l.s), color = tf(0xFFCBD5E1), fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(28.dp).clip(CircleShape).border(1.dp, tc(0x66FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            Text(if (here) "●" else "›", color = if (here) tx(0xFF22D3EE) else tf(Color.White), fontSize = if (here) 11.sp else 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}
