package pk.wantuch.spacebook.ui.library

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.model.WordCounts
import pk.wantuch.spacebook.domain.model.ClassDto
import pk.wantuch.spacebook.domain.model.SubjectDto

/*
 * The Book Selection page (a class's books) in the dark navy SpaceBook look, the same as the website's (public/sb-books.js / .css),
 * after Irfan's design (book-design/ref.png): a bilingual "Select a Book / کتاب منتخب کریں" banner, "Make this my class" (saved as
 * pref/class, the website's own setting), one colourful card per book (the real cover, English and Urdu name, an arrow), the
 * free-preview mark with "Unlock all chapters" (the plans screen), the class's vocabulary (js/word_stats_summary.js, read by
 * ProjectWords) and three information cards.
 */

private val BkBg1: Color get() = tx(0xFF040A1D)
private val BkBg2: Color get() = tx(0xFF0A1A46)
private val BkMute: Color get() = tx(0xFF9FB3D6)

/** Urdu names when the catalogue has none (the usual board names); the same list as sb-books.js */
private val UR_FALLBACK = mapOf(
    "math" to "ریاضی", "phy" to "طبیعیات", "chem" to "کیمیا", "bio" to "حیاتیات", "eng" to "انگریزی", "urdu" to "اردو", "isl" to "اسلامیات",
    "stat" to "شماریات", "cs" to "کمپیوٹر سائنس", "ishist" to "تاریخ اسلام", "islhist" to "تاریخ اسلام", "pst" to "مطالعہ پاکستان", "civics" to "شہریت",
    "sci" to "جنرل سائنس", "gsci" to "جنرل سائنس", "gk" to "معلومات عامہ", "ikhtiari" to "اسلامیات اختیاری", "islopt" to "اسلامیات اختیاری",
    "mq" to "مطالعہ قرآن حکیم", "quran" to "مطالعہ قرآن حکیم", "hpe" to "صحت و جسمانی تعلیم", "comp" to "کمپیوٹر سائنس", "pakstudy" to "مطالعہ پاکستان",
    "drawing" to "ڈرائنگ", "nazira" to "ناظرہ قرآن", "pashto" to "پشتو", "sst" to "معاشرتی علوم",
)

internal fun urduName(s: SubjectDto): String =
    s.ur.ifBlank { UR_FALLBACK[s.id.substringAfter('-').removePrefix("mun-")].orEmpty() }

/** the dark page background, behind the banner and the books */
internal val BookPageBrush = Brush.verticalGradient(listOf(BkBg2, BkBg1))

/** each card's own colour, in order (the same list as sb-books.js) */
private val CARD_COLORS = listOf(
    0xFFA855F7, 0xFF2563EB, 0xFF0EA5E9, 0xFF16A34A, 0xFF0D9488, 0xFFEAB308, 0xFF0891B2, 0xFF3B82F6, 0xFF64748B, 0xFF06B6D4, 0xFFDC2626, 0xFF9333EA, 0xFF1D4ED8, 0xFF15803D,
).map { Color(it) }

@Composable
internal fun BookSelectionGrid(
    cls: ClassDto,
    shown: List<SubjectDto>,
    reading: Map<String, ReadingPosition>,
    isMine: Boolean,
    onMakeMine: () -> Unit,
    fullAccess: (String) -> Boolean,
    freeChapters: Int,
    onUnlock: () -> Unit,
    words: WordCounts?,
    onOpenSubject: (String) -> Unit,
) {
    val anyLocked = shown.any { !fullAccess(it.id) }
    val context = LocalContext.current
    // offline books (Irfan, 2026-11-30): the chip lists what is saved on this phone; each card has a download icon beside its arrow
    val offVm: pk.wantuch.spacebook.ui.offline.OfflineBooksViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val storedBooks by offVm.stored.collectAsStateWithLifecycle()
    var showOffline by remember { mutableStateOf(false) }
    if (showOffline) pk.wantuch.spacebook.ui.offline.OfflineBooksDialog(onOpen = { onOpenSubject(it.id) }, onClose = { showOffline = false })
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().background(BookPageBrush),
    ) {
        // no "Select a Book" banner in the app (Irfan, 2026-11-24)
        item(key = "actions", span = { GridItemSpan(maxLineSpan) }) { Actions(cls.name, shown.size, isMine, onMakeMine, anyLocked, onUnlock, storedBooks.size) { showOffline = true } }
        itemsIndexed(shown, key = { _, s -> s.id }) { i, s ->
            val chip = ""   // no "Ch. 1 free" pill on the book cards (Irfan, 2026-11-24): "Unlock all chapters" above says it
            BookCard(s, CARD_COLORS[i % CARD_COLORS.size], reading[s.id], chip, allowed = fullAccess(s.id), onBuy = onUnlock) { onOpenSubject(s.id) }
        }
        if (words != null && words.all > 0) item(key = "vocab", span = { GridItemSpan(maxLineSpan) }) { Vocabulary(cls.name, words) }
        item(key = "foot", span = { GridItemSpan(maxLineSpan) }) {
            InfoCards(onHelp = {
                runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/923430155606"))) }
            })
        }
    }
}

@Composable
private fun Banner() {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = tx(0xFF38BDF8), spotColor = tx(0xFF38BDF8))
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(tc(0xFF0B4FB8), tc(0xFF0A2F86), tc(0xFF0B2470), tc(0xFF0B3AA0))))
            .border(1.5.dp, tc(0xD960A5FA), shape),
    ) {
        Image(painterResource(R.drawable.bk_banner_left), null, contentScale = ContentScale.Crop, alpha = 0.45f, modifier = Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row {
                        Text("Select a ", color = tf(Color.White), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Book", color = tf(0xFF4ADE80), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("Explore our comprehensive collection of books", color = tf(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(tc(0x4D93C5FD)))
            UrText("کتاب منتخب کریں", 24.sp, Color.White, FontWeight.Bold, Modifier.padding(top = 4.dp), center = true)
            UrText("ہماری بہترین کتابوں کے مجموعے سے استفادہ کریں۔", 14.sp, tc(0xFFDBEAFE), center = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(className: String, count: Int, isMine: Boolean, onMakeMine: () -> Unit, anyLocked: Boolean, onUnlock: () -> Unit, offlineCount: Int, onOffline: () -> Unit) {
    // the three pills on one line (Irfan, 2026-11-24): it scrolls sideways on a phone too narrow for them
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill(
            if (isMine) "⭐ My class" else "⭐ Make this my class",
            fg = if (isMine) Color.White else tx(0xFF1F1300),
            bg = if (isMine) Brush.verticalGradient(listOf(tc(0xFF22C55E), tc(0xFF15803D))) else Brush.verticalGradient(listOf(tc(0xFFFDE047), tc(0xFFF5B301))),
            onClick = onMakeMine,
        )
        Pill("$className · $count book${if (count == 1) "" else "s"}", fg = tx(0xFFA5F3FC), bg = SolidBrush(0x1A22D3EE), border = tx(0x5922D3EE), onClick = null)
        Pill("⬇ Offline books · $offlineCount", fg = Color.White, bg = SolidBrush(0xFF15803D), border = tx(0xFF4ADE80), onClick = onOffline)
        if (anyLocked) Pill("🔓 Unlock all chapters", fg = tx(0xFFE0E7FF), bg = SolidBrush(0x406366F1), border = tx(0x99A5B4FC), onClick = onUnlock)
        else Pill("✓ Full access to every chapter", fg = tx(0xFFBBF7D0), bg = SolidBrush(0x2422C55E), border = tx(0x664ADE80), onClick = null)
    }
}

private fun SolidBrush(argb: Long) = Brush.horizontalGradient(listOf(Color(argb), Color(argb)))

@Composable
private fun Pill(text: String, fg: Color, bg: Brush, border: Color? = null, onClick: (() -> Unit)?) {
    var m = Modifier.height(34.dp).clip(CircleShape).background(bg)
    if (border != null) m = m.border(1.dp, border, CircleShape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Box(m.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun UrText(text: String, size: TextUnit, color: Color, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text, modifier = modifier.fillMaxWidth(), color = color, fontSize = size, fontWeight = weight, lineHeight = size * 1.6f,
        style = TextStyle(textDirection = TextDirection.Rtl), textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
private fun BookCard(s: SubjectDto, c: Color, position: ReadingPosition?, chip: String, allowed: Boolean, onBuy: () -> Unit, onClick: () -> Unit) {
    val ur = urduName(s)
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = c, spotColor = c)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(c, tc(0xFF0A1640), 0.6f), lerp(c, tc(0xFF06102E), 0.4f))))
            .border(2.dp, lerp(c, Color.White, 0.2f), shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box {
            // the cover files are stored narrow (as on the website): stretched to the card, behind them the subject's colour and emoji
            Box(Modifier.fillMaxWidth().aspectRatio(0.93f).background(pk.wantuch.spacebook.ui.theme.Sb.brushFor(s.id)), contentAlignment = Alignment.Center) {
                Text(s.emoji, fontSize = 36.sp)
                coil3.compose.AsyncImage(
                    model = "file:///android_asset/covers/${s.id}.webp", contentDescription = "${s.name} cover",
                    contentScale = ContentScale.FillBounds, modifier = Modifier.matchParentSize(),
                )
            }
            if (position != null) Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp).size(22.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tc(0xFF22C55E), tc(0xFF16A34A)))).border(2.dp, tc(0xFFBBF7D0), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("✓", color = tf(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            if (chip.isNotBlank()) Text(
                "🔒 $chip", color = tf(0xFFFDE68A), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(CircleShape).background(tc(0xCC050B1F))
                    .border(1.dp, tc(0x8CFBBF24), CircleShape).padding(horizontal = 7.dp, vertical = 2.dp),
            )
            pk.wantuch.spacebook.ui.offline.OfflineDlButton(s.id, s.name, allowed, onBuy, Modifier.align(Alignment.BottomEnd).padding(end = 43.dp, bottom = 7.dp))
            Box(
                Modifier.align(Alignment.BottomEnd).padding(7.dp).size(30.dp).clip(CircleShape).background(tc(0xFF0B1F5C)).border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("→", color = tf(Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        }
        Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(s.name, color = tf(Color.White), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp, textAlign = TextAlign.Center)
            if (ur.isNotBlank()) Text(ur, color = tf(Color.White), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, style = TextStyle(textDirection = TextDirection.Rtl))
            if (position != null) Text("Continue · ch. ${position.chapterIndex + 1}", color = tf(0xFFA5F3FC), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Vocabulary(className: String, w: WordCounts) {
    val no = Regex("\\d+").find(className)?.value.orEmpty()
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(tc(0xD90A1E5A), tc(0xD9081642))))
            .border(1.5.dp, tc(0x9960A5FA), shape).padding(14.dp),
    ) {
        Text("📚 Vocabulary of $className books", color = tf(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Distinct words in the book text · numbers, equations and symbols excluded", color = BkMute, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        val tiles = buildList {
            add("Distinct words" to w.all)
            add("English words" to w.en)
            add("Urdu words" to w.ur)
            add("Pashto words" to w.ps)
            if (w.ar > 0) add("Arabic words" to w.ar)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2) {
            tiles.forEach { (label, n) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(tc(0xFF1E4FD0), tc(0xFF133A9F))))
                        .border(1.dp, tc(0x9993C5FD), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(label.uppercase(), color = tf(0xFFDBEAFE), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.3.sp, maxLines = 1)
                    Text("%,d".format(n), color = tf(Color.White), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Text("Unlock the knowledge of $className with SpaceBook!", color = tf(Color.White), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        UrText((if (no.isNotBlank()) "کلاس $no کا علم حاصل کریں " else "علم حاصل کریں ") + "SpaceBook کے ساتھ!", 13.sp, tc(0xFFE0F2FE), center = true)
    }
}

@Composable
private fun InfoCards(onHelp: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoCard(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF1E3A8A))), tc(0xB393C5FD), "i", tc(0xFF1D4ED8), Color.White, "Important Note:", tc(0xFFFDE047), null) {
            Text("Select your book to get access to all chapters.", color = tf(Color.White), fontSize = 13.sp)
            UrText("اپنی کتاب منتخب کریں اور تمام ابواب تک رسائی حاصل کریں۔", 13.sp, Color.White)
        }
        InfoCard(Brush.horizontalGradient(listOf(tc(0xFF15803D), tc(0xFF14532D))), tc(0x9986EFAC), "🛡", Color.White, tc(0x24FFFFFF), "Secure & Trusted", tc(0xFF86EFAC), null) {
            Text("Your data is safe with us.", color = tf(Color.White), fontSize = 13.sp)
        }
        InfoCard(Brush.horizontalGradient(listOf(tc(0xFF16A34A), tc(0xFF166534))), tc(0xB386EFAC), "💬", Color.White, tc(0xFF22C55E), "Need Help?", Color.White, onHelp) {
            Text("Contact on WhatsApp", color = tf(Color.White), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun InfoCard(bg: Brush, line: Color, icon: String, iconFg: Color, iconBg: Color, title: String, titleColor: Color, onClick: (() -> Unit)?, body: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    var m = Modifier.fillMaxWidth().clip(shape).background(bg).border(1.5.dp, line, shape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Row(m.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(iconBg), contentAlignment = Alignment.Center) {
            Text(icon, color = iconFg, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            body()
        }
    }
}
