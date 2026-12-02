package pk.wantuch.spacebook.ui.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import pk.wantuch.spacebook.ui.home.HeaderLook
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The whole app in the header's light / dark look (Irfan, 2026-11-24: "the whole app theme should change, not only the header").
 * Dark navy is the default; the sun/moon button (HeaderLook) switches. The navy-designed screens (class list, books, chapter
 * home, reader, Tests Preps, Offline, Study Plan...) write their colours as `tc(0xFF0A1A4F)` instead of `Color(0xFF0A1A4F)`:
 * in the dark look that is the very same colour; in the light look it is its light counterpart, worked out from the colour itself:
 *  - dark navy surfaces (page, panels, cards) become near-white blue-greys (the darkest the page, the lighter ones white cards),
 *  - light text (white-ish, pale greys) becomes dark navy text, muted greys a darker grey,
 *  - pale accent text (cyan, amber, violet on navy) becomes the deep shade of the same colour,
 *  - see-through white glass on navy becomes see-through navy on white,
 *  - the strong accent colours (blue, green, purple buttons) stay as they are.
 * Reading HeaderLook.isLight here makes every screen that uses tc() redraw when the button is tapped.
 */
/** a background / surface colour: navy surfaces become light, white glass becomes navy glass; light ones stay */
fun tc(argb: Long): Color = if (HeaderLook.isLight) pick(argb, BG) else Color(argb)
fun tc(argb: Int): Color = tc(argb.toLong() and 0xFFFFFFFFL)
fun tc(c: Color): Color = if (HeaderLook.isLight) pick(c.argbLong(), BG) else c
/** a text / icon colour: pale text becomes dark text (pale accents their deep shade); dark text stays */
fun tf(argb: Long): Color = if (HeaderLook.isLight) pick(argb, FG) else Color(argb)
fun tf(argb: Int): Color = tf(argb.toLong() and 0xFFFFFFFFL)
fun tf(c: Color): Color = if (HeaderLook.isLight) pick(c.argbLong(), FG) else c
/** a named palette colour whose use is not known: dark ones as surfaces, light ones as text */
fun tx(argb: Long): Color = if (HeaderLook.isLight) pick(argb, ANY) else Color(argb)
fun tx(argb: Int): Color = tx(argb.toLong() and 0xFFFFFFFFL)
fun tx(c: Color): Color = if (HeaderLook.isLight) pick(c.argbLong(), ANY) else c

private const val BG = 1
private const val FG = 2
private const val ANY = 3
private fun Color.argbLong(): Long = (((alpha * 255).toInt().toLong() and 0xFF) shl 24) or (((red * 255).toInt().toLong() and 0xFF) shl 16) or
    (((green * 255).toInt().toLong() and 0xFF) shl 8) or ((blue * 255).toInt().toLong() and 0xFF)

private val cache = HashMap<Long, Color>()
private fun pick(argb: Long, role: Int): Color = synchronized(cache) { cache.getOrPut((argb and 0xFFFFFFFFL) or (role.toLong() shl 32)) { map(argb, role) } }

private fun map(argb: Long, role: Int): Color {
    val a = ((argb shr 24) and 0xFF) / 255f
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
    val l = (mx + mn) / 2f
    val d = mx - mn
    val s = if (d == 0f) 0f else d / (1f - abs(2f * l - 1f))
    var h = when {
        d == 0f -> 0f
        mx == r -> ((g - b) / d) % 6f
        mx == g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    if (h < 0f) h += 360f
    if (role != FG) {
        if (a < 0.999f && l > 0.8f) return hsl(222f, .47f, .11f, a * .8f)                        // white glass on navy -> navy glass on white
        if (a < 0.999f && l <= 0.32f) return hsl(h, min(s, .8f) * .55f, .97f, max(a, .55f))      // see-through navy panel -> light panel
        if (l <= 0.32f) return hsl(h, min(s, .8f) * .55f, .945f + (l / .32f) * .05f, a)           // navy page / panels / cards -> light
        if (role == BG) return Color(r, g, b, a)
    }
    return when {
        s < 0.35f && l >= 0.8f -> hsl(h, s * .6f, .10f + (1f - l) * .9f, a)                     // white-ish text -> dark text
        s < 0.35f && l >= 0.55f -> hsl(h, s * .7f, .36f, a)                                     // muted grey text -> darker grey
        s >= 0.35f && l > 0.62f -> hsl(h, min(1f, s * .9f), .30f, a)                            // pale accent text -> deep accent
        else -> Color(r, g, b, a)                                                               // dark text and strong accents stay
    }
}

private fun hsl(h: Float, s: Float, l: Float, a: Float): Color {
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when ((h / 60f).toInt().coerceIn(0, 5)) {
        0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
    }
    return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f), a.coerceIn(0f, 1f))
}

/**
 * For the screens that were drawn light first (white cards, dark navy / slate ink): the same colour in the light look, its dark counterpart in the dark look.
 * White-ish surfaces and borders become navy panels, dark ink becomes pale ink, deep accents (green, blue) a lighter shade of themselves.
 * Use it on surfaces, borders and text of such a screen - not on a gradient or button that is meant to stay the same in both looks.
 */
fun ti(argb: Long): Color = if (HeaderLook.isLight) Color(argb) else invert(argb)
fun ti(argb: Int): Color = ti(argb.toLong() and 0xFFFFFFFFL)
fun ti(c: Color): Color = if (HeaderLook.isLight) c else invert(c.argbLong())

private fun invert(argb: Long): Color = synchronized(cache) {
    cache.getOrPut((argb and 0xFFFFFFFFL) or (4L shl 32)) {
        val a = ((argb shr 24) and 0xFF) / 255f
        val r = ((argb shr 16) and 0xFF) / 255f; val g = ((argb shr 8) and 0xFF) / 255f; val b = (argb and 0xFF) / 255f
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
        val l = (mx + mn) / 2f; val d = mx - mn
        val s = if (d == 0f) 0f else d / (1f - abs(2f * l - 1f))
        var h = when { d == 0f -> 0f; mx == r -> ((g - b) / d) % 6f; mx == g -> (b - r) / d + 2f; else -> (r - g) / d + 4f } * 60f
        if (h < 0f) h += 360f
        when {
            d < 0.12f && l >= 0.97f -> hsl(222f, .47f, .13f, a)                     // white card -> navy card
            d < 0.12f && l >= 0.9f -> hsl(222f, .40f, .17f, a)                      // pale grey fill / hairline -> a step lighter than the card
            d < 0.12f && l >= 0.8f -> hsl(222f, .30f, .30f, a)                      // visible grey border -> visible border
            l <= 0.32f -> hsl(h, min(s, .5f), .96f - l * .45f, a)       // dark ink -> pale ink (the darker the ink, the paler)
            l <= 0.45f && s >= 0.35f -> hsl(h, s * .85f, .66f, a)                   // deep accent text (green, blue) -> lighter
            else -> Color(r, g, b, a)
        }
    }
}

/** The status and navigation bar icons follow the look: white over the navy header, dark over the light one. */
@Composable
fun SbSystemBars() {
    val view = LocalView.current
    val light = HeaderLook.isLight
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val c = WindowCompat.getInsetsController(window, view)
        c.isAppearanceLightStatusBars = light
        c.isAppearanceLightNavigationBars = light
    }
}

/** Two hand-picked colours: [light] in the light look, [dark] in the dark look (for mid-tone text that ti() cannot flip well). */
fun tl(light: Long, dark: Long): Color = Color(if (HeaderLook.isLight) light else dark)
