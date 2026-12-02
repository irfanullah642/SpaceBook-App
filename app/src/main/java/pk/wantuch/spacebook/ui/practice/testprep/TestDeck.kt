package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** where the deck is: the question shown, how many there are, and how to move */
internal class DeckNav(val idx: Int, val total: Int, val go: (Int) -> Unit) {
    fun prev() = go(idx - 1)
    fun next() = go(idx + 1)
}

/** the question (pair) shown; Next / Previous slide the cards out to one side and the next ones in from the other. A swipe moves too. */
@Composable
internal fun Deck(nav: DeckNav, modifier: Modifier = Modifier, content: @Composable (Int) -> Unit) {
    val latest by rememberUpdatedState(nav)
    var drag by remember { mutableStateOf(0f) }
    AnimatedContent(
        targetState = nav.idx,
        transitionSpec = {
            val d = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { w -> d * w } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(260, easing = FastOutLinearInEasing)) { w -> -d * w } + fadeOut(tween(220))) using
                SizeTransform(clip = true)
        },
        label = "deck",
        modifier = modifier.fillMaxWidth().pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onDragEnd = { if (drag < -160f) latest.next() else if (drag > 160f) latest.prev(); drag = 0f },
                onDragCancel = { drag = 0f },
            ) { _, dx -> drag += dx }
        },
    ) { i -> content(i) }
}

internal fun LazyListScope.deckItem(key: String, nav: DeckNav, card: @Composable (Int) -> Unit) {
    item(key = key) {
        Deck(nav, Modifier.padding(horizontal = 12.dp)) { i -> card(i) }
    }
    item(key = "$key-nav") { NavRow(nav) }
}

/** Previous / Next Question under the cards, outside them (Irfan, 2026-11-22) */
@Composable
internal fun NavRow(nav: DeckNav) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledButton("Previous", Blue, Blue2, SbIcons.Back, trailing = false, enabled = nav.idx > 0, modifier = Modifier.weight(1f)) { nav.prev() }
        FilledButton("Next Question", Blue, Blue2, Icons.AutoMirrored.Filled.ArrowForward, enabled = nav.idx < nav.total - 1, modifier = Modifier.weight(1.5f)) { nav.next() }
    }
}

@Composable
internal fun Pager(pages: Int, page: Int, total: Int, pp: Color, onPage: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until pages) {
                val on = i == page
                Text(
                    "${i * PER_PAGE + 1}–${minOf((i + 1) * PER_PAGE, total)}",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (on) Color.White else Ink,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Blue else Pill)
                        .border(1.dp, if (on) tc(0xFF60A5FA) else Edge, RoundedCornerShape(50)).clickable { onPage(i) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** ‹ Prev · the page's questions (a list of all pages) · Next › */
@Composable
internal fun ShortPager(pages: Int, page: Int, total: Int, pp: Color, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SmallButton("‹ Prev", pp, enabled = page > 0) { onPage(page - 1) } }
        Picker("Page ${page + 1} of $pages", (0 until pages).map { "${it * PER_PAGE + 1}–${minOf((it + 1) * PER_PAGE, total)}" }, page, pp) { onPage(it) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SmallButton("Next ›", pp, enabled = page < pages - 1) { onPage(page + 1) } }
    }
}
