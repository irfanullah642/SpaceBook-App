package pk.wantuch.spacebook.ui.library

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.data.remote.AccessDto
import pk.wantuch.spacebook.data.remote.ClassDto
import pk.wantuch.spacebook.data.remote.EntitlementsDto
import pk.wantuch.spacebook.ui.home.AssetImage
import pk.wantuch.spacebook.ui.home.coverFile

/**
 * The class selection page ("Library" tab, first view), drawn after Irfan's reference design (2026-11-24) like the website's
 * public/sb-classes.js: the plan strip, then one colourful tile per class (big number left, the class
 * picture right, arrow) and an access badge per class. The app has no banner or information panels (Irfan, 2026-11-24).
 *
 * Classes come from the catalog; pictures are the class covers the website uses. The badge follows the same rule as the chapter locks
 * ([pk.wantuch.spacebook.access.AccessRules]): "Unlocked" only when a plan (or the owner's pass) really opens the class; otherwise the free
 * chapters and "Buy Plan", which opens the app's Google Play plans screen. A tile always opens its class (the free chapters stay free).
 */

/** Who may read what, for the badges. [free]: free chapters for this person (demo 1, account 2). */
internal data class GalleryAccess(val access: AccessDto, val owner: Boolean, val free: Int, val entitlements: EntitlementsDto, val signedIn: Boolean)

private val TILES = listOf(
    Triple(0xFFFFD07A, 0xFFFF7AA8, 0xFFE8243C), Triple(0xFFFFC2E2, 0xFFF472B6, 0xFFDB2777), Triple(0xFFC6F36D, 0xFF34D399, 0xFF16A34A),
    Triple(0xFF7DD3FC, 0xFF3B82F6, 0xFF1D4ED8), Triple(0xFF6EE7B7, 0xFF14B8A6, 0xFFCA8A04), Triple(0xFFFDE047, 0xFFFB923C, 0xFFEA580C),
    Triple(0xFFE9A8FF, 0xFF9333EA, 0xFF7E22CE), Triple(0xFF5EEAD4, 0xFF0D9488, 0xFF0F766E), Triple(0xFFA5B4FC, 0xFF6366F1, 0xFF4338CA),
    Triple(0xFFBEF264, 0xFF22C55E, 0xFF15803D), Triple(0xFFFCD34D, 0xFFF97316, 0xFFEA580C), Triple(0xFFC4B5FD, 0xFF8B5CF6, 0xFF6D28D9),
    Triple(0xFFFDE68A, 0xFFF59E0B, 0xFFDC2626), Triple(0xFF93C5FD, 0xFF2563EB, 0xFF1E40AF), Triple(0xFF86EFAC, 0xFF10B981, 0xFF047857),
)

private fun big(c: ClassDto) = when (c.id) { "cls-pg" -> "PG"; "cls-kg" -> "KG"; "cls-nur" -> "Nursery"; else -> c.name.removePrefix("Class").trim() }
private fun label(c: ClassDto) = when (c.id) { "cls-pg" -> "Play Group"; "cls-kg" -> "Kindergarten"; "cls-nur" -> ""; else -> c.name }

internal enum class Lock { OPEN, PART, LOCKED }
internal data class ClassAccess(val kind: Lock, val text: String)

internal fun classAccess(c: ClassDto, g: GalleryAccess): ClassAccess {
    val freeTxt = if (g.free >= 2) "Chapters 1–2 free" else "Chapter 1 free"
    if (g.owner || c.id in g.access.readClasses) return ClassAccess(Lock.OPEN, "Unlocked")
    return ClassAccess(Lock.LOCKED, freeTxt)
}

internal fun planLine(g: GalleryAccess, classes: List<ClassDto>): Pair<String, Boolean> {
    if (g.owner) return "Owner pass is on: every chapter is open on this phone." to false
    val now = System.currentTimeMillis()
    val names = g.entitlements.subscriptions.filter { s ->
        s.status == "active" && (s.expiresAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() > now }.getOrDefault(false) } ?: false)
    }.map { s ->
        when (s.planType) { "prep" -> "Test Preparation"; else -> s.label.ifBlank { "Plan" } }
    }.distinct()
    if (names.isNotEmpty()) return "Active: ${names.joinToString(", ")}." to true
    return (if (!g.signedIn) "Demo: Chapter 1 of every subject is free. Sign in for Chapter 2 too." else "Free account: Chapters 1–2 of every subject are open.") to true
}

/** Plans that are active right now (not ended), for the "active plan" card and for listing the class they open first. */
internal fun activePlans(g: GalleryAccess): List<pk.wantuch.spacebook.data.remote.SubscriptionDto> {
    if (g.owner) return emptyList()
    val now = System.currentTimeMillis()
    return g.entitlements.subscriptions.filter { s ->
        s.status == "active" && (s.expiresAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() > now }.getOrDefault(false) } ?: false)
    }
}

internal fun openedClassIds(g: GalleryAccess, subs: List<pk.wantuch.spacebook.data.remote.SubscriptionDto>): Set<String> =
    (g.access.readClasses + subs.flatMap { it.ent?.classes.orEmpty() }).toSet()

@Composable
internal fun ClassGallery(classes: List<ClassDto>, access: GalleryAccess, onOpen: (String) -> Unit, onBuy: (String) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tc(0xFF071640), tc(0xFF050D26)))),
    ) {
        val cols = when { maxWidth >= 1000.dp -> 3; maxWidth >= 600.dp -> 2; else -> 1 }
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            val subs = activePlans(access)
            val mine = openedClassIds(access, subs)
            if (subs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val (txt, buy) = planLine(access, classes)
                    PlanBar(txt, buy) { onBuy("") }
                }
            } else {
                items(subs.size, span = { GridItemSpan(maxLineSpan) }, key = { "plan-" + subs[it].id }) { k ->
                    val sub = subs[k]
                    val first = sub.ent?.classes?.firstOrNull()
                    ActivePlanCard(sub, first?.let { id -> classes.firstOrNull { it.id == id }?.name }, onOpen = { first?.let(onOpen) })
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Buy another plan", color = tf(0xFF7DD3FC), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { onBuy("") }.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 14.dp))
                }
            }
            // the classes the plan opens are listed first (the tile colour still follows the class's own place in the list)
            val order = classes.indices.sortedBy { if (classes[it].id in mine) 0 else 1 }
            items(order.size, key = { classes[order[it]].id }) { pos ->
                val i = order[pos]
                val c = classes[i]
                ClassTile(c, i, classAccess(c, access), yours = c.id in mine && !access.owner, onClick = { onOpen(c.id) }, onBuy = { onBuy(c.id) })
            }
        }
    }
}

/** The active plan: what it is, what it opens and until when, with a button into the class (the website's "Your active plan" panel). */
@Composable
private fun ActivePlanCard(sub: pk.wantuch.spacebook.data.remote.SubscriptionDto, className: String?, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val e = sub.ent
    val opens = when {
        sub.planType == "ultimate" -> "Every class, subject and book, all tests and models"
        e != null && e.read != "none" && className != null -> "All chapters of every subject of $className are open" + if (e.prep) ", with all tests" else ""
        e != null && e.read == "all" -> "Every class, subject and book are open"
        e != null && e.prep -> "Tests Preps, past papers and course testing are open"
        e != null && e.paper != "none" -> "Paper making and board model papers are open"
        className != null -> "All chapters of every subject of $className are open"
        else -> "Your plan is active"
    }
    val until = sub.expiresAt?.let { runCatching { java.time.OffsetDateTime.parse(it).format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)) }.getOrNull() }
    Column(
        Modifier.fillMaxWidth().shadow(8.dp, shape).clip(shape).background(Brush.linearGradient(listOf(tc(0xFF047857), tc(0xFF0F766E), tc(0xFF0E7490))))
            .border(1.dp, tc(0x2EFFFFFF), shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(tc(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CheckCircle, null, tint = tf(Color.White), modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("YOUR ACTIVE PLAN", color = tf(0xD9FFFFFF), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                Text(sub.label.ifBlank { "Plan" }, color = tf(Color.White), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(opens + (until?.let { " · valid until $it (${sub.daysLeft} days left)" } ?: ""), color = tf(0xEBFFFFFF), fontSize = 12.5.sp)
            }
        }
        if (className != null) Text(
            "Open $className →", color = tf(0xFF065F46), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color.White).clickable(onClick = onOpen).padding(vertical = 11.dp),
        )
    }
}

@Composable
private fun PlanBar(text: String, buy: Boolean, onBuy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tc(0xA60F1E50)).border(1.dp, tc(0x3894A3B8), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = tf(0xFFE2E8F0), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
        if (buy) Text(
            "Buy Plan", color = tf(Color.White), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(tc(0xFF16A34A), tc(0xFF22C55E))))
                .clickable(onClick = onBuy).padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ClassTile(c: ClassDto, i: Int, a: ClassAccess, yours: Boolean, onClick: () -> Unit, onBuy: () -> Unit) {
    val t = TILES[i % TILES.size]
    val shape = RoundedCornerShape(18.dp)
    val b = big(c)
    Box(
        Modifier.fillMaxWidth().height(104.dp).shadow(6.dp, shape).clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(t.first), Color(t.second))))
            .border(if (yours) 3.dp else 2.dp, if (yours) tc(0xFF22C55E) else tc(0x8CFFFFFF), shape)
            .clickable(onClickLabel = "Open ${c.name}", onClick = onClick),
    ) {
        // the class picture on the right, fading into the tile colour on its left edge
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(0.68f).align(Alignment.CenterEnd)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.25f to Color.Black), blendMode = BlendMode.DstIn)
                },
        ) { AssetImage(coverFile(c.id), Modifier.fillMaxSize(), alignment = BiasAlignment(0f, 0.8f)) }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp).widthIn(max = 170.dp)) {
            val size = if (b.length > 3) 30.sp else 46.sp
            Box {
                Text(b, fontSize = size, fontWeight = FontWeight.Black, color = tf(Color.White), maxLines = 1,
                    style = TextStyle(drawStyle = Stroke(width = 9f), shadow = Shadow(tc(0x590F172A), Offset(0f, 6f), 8f)))
                Text(b, fontSize = size, fontWeight = FontWeight.Black, color = Color(t.third), maxLines = 1)
            }
            if (label(c).isNotBlank()) Text(label(c), fontSize = 16.sp, fontWeight = FontWeight.Black, color = tf(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${c.subjects.size} subjects", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tf(0xB30F172A))
        }
        // no "Unlocked" / free-chapters badge on the tile (Irfan, 2026-11-24); only a class the person's plan opens gets a small ribbon (2026-11-25)
        if (yours) Text(
            "✓ Your class", color = tf(Color.White), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(CircleShape).background(tc(0xFF16A34A)).padding(horizontal = 10.dp, vertical = 3.dp),
        )
        // arrow
        Box(
            Modifier.align(Alignment.BottomEnd).padding(10.dp).size(34.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(tc(0xFF0B1B4D)).border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tf(Color.White), modifier = Modifier.size(18.dp)) }
    }
}

/** The saved class as the Library tab last saw it: when Home changes it just before opening the tab, the tab opens that class's books. */
internal object GalleryEntry { var lastHome: String? = null }

/**
 * The Library tab: the class selection page first (as the website's Subjects tab), then that class's books ([LibraryScreen]). A class chosen
 * elsewhere (Home's class cards) opens its books directly; Back, or "All classes", returns to the classes.
 */
@Composable
fun LibraryTab(
    app: pk.wantuch.spacebook.ui.AppViewModel,
    onOpenSubject: (String) -> Unit,
    onSearch: () -> Unit,
    onPlans: (String) -> Unit = {},
) {
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val state by app.state.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val owner by app.ownerPass.collectAsStateWithLifecycle()
    val classes = catalog?.classes.orEmpty()
    var gallery by rememberSaveable {
        mutableStateOf(GalleryEntry.lastHome == null || state.classId == GalleryEntry.lastHome)
    }
    var start by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.classId) {
        // Home set a new class just before switching here: open its books
        if (gallery && state.classId.isNotBlank() && GalleryEntry.lastHome != null && state.classId != GalleryEntry.lastHome) { start = state.classId; gallery = false }
        GalleryEntry.lastHome = state.classId
    }
    BackHandler(enabled = !gallery) { gallery = true }
    if (gallery) {
        val signedIn = state.user != null
        val free = if (signedIn) maxOf(entitlements.free.chapters, pk.wantuch.spacebook.access.AccessRules.FREE_CHAPTERS) else entitlements.free.chapters
        val access = remember(entitlements, owner) { app.access() }
        ClassGallery(
            classes, GalleryAccess(access, owner, free, entitlements, signedIn),
            onOpen = { id -> start = id; gallery = false },   // opens its books; "my class" stays as it is (the books page has "Make this my class")
            onBuy = { id -> onPlans(id) },
        )
    } else Box(Modifier.fillMaxSize()) {
        LibraryScreen(app, onOpenSubject = onOpenSubject, onSearch = onSearch, onPlans = onPlans, startClass = start)
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 12.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(tc(0xFF0A2A8A), tc(0xFF123A9C)))).border(1.dp, tc(0xBF38BDF8), CircleShape)
                .clickable(onClickLabel = "All classes") { gallery = true }.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tf(Color.White), modifier = Modifier.size(16.dp))
            Text("  All classes", color = tf(Color.White), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
