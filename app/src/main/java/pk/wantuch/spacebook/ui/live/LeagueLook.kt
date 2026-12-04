package pk.wantuch.spacebook.ui.live

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.LeagueLevel

/** The colours and small pieces that make the League screens lively (gradient cards, emoji tiles, a pulsing icon). */
object LeagueColors {
    val purple = Color(0xFF7C4DFF)
    val blue = Color(0xFF2979FF)
    val gold1 = Color(0xFFFFB300)
    val gold2 = Color(0xFFFF6F00)
    val green = Color(0xFF00C853)
    val teal = Color(0xFF00B8D4)
    val pink = Color(0xFFFF4081)
    val orange = Color(0xFFFF9100)
    val red = Color(0xFFE53935)
    val tiles = listOf(
        listOf(Color(0xFF7C4DFF), Color(0xFF536DFE)), listOf(Color(0xFFFF4081), Color(0xFFFF6E40)), listOf(Color(0xFF00BFA5), Color(0xFF00B8D4)),
        listOf(Color(0xFFFF9100), Color(0xFFFFC400)), listOf(Color(0xFF2979FF), Color(0xFF00B0FF)), listOf(Color(0xFF00C853), Color(0xFF64DD17)),
    )
}

fun subjectEmoji(name: String): String {
    val n = name.lowercase()
    return when {
        "bio" in n -> "🧬"; "chem" in n -> "⚗️"; "phys" in n -> "⚛️"; "math" in n -> "📐"; "english" in n -> "🔤"; "urdu" in n -> "✍️"
        "islam" in n || "quran" in n -> "🕌"; "comput" in n -> "💻"; "science" in n -> "🔬"; "pak" in n -> "🇵🇰"; "hist" in n -> "🏛️"; "geo" in n -> "🌍"
        "health" in n -> "🏃"; "social" in n -> "🌐"; "draw" in n -> "🎨"; "pashto" in n -> "📜"; else -> "📚"
    }
}

/** how many stars a level shows (Starter 1 ... Champion 5) */
fun levelStars(l: LeagueLevel) = when (l.name) { "Starter" -> 1; "Explorer" -> 2; "Challenger" -> 3; "Board" -> 4; else -> 5 }

@Composable
fun GradientCard(colors: List<Color>, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val m = modifier.clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(colors)).let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Box(m) { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content) }
}

@Composable
fun Chip(text: String) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun pulse(from: Float = 0.92f, to: Float = 1.08f, ms: Int = 900): Float {
    val t = rememberInfiniteTransition(label = "pulse")
    return t.animateFloat(from, to, infiniteRepeatable(tween(ms), RepeatMode.Reverse), label = "p").value
}

/** the top of the League screen: a big pulsing icon, the class level with stars, and what a cup is like */
@Composable
fun Hero(classNo: Int, level: LeagueLevel?) {
    GradientCard(listOf(LeagueColors.purple, LeagueColors.blue)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚔️", fontSize = 46.sp, modifier = Modifier.scale(pulse()).padding(end = 12.dp))
            Column {
                Text("League Arena", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (level != null) "Class $classNo · ${level.name} level  " + "⭐".repeat(levelStars(level)) else "Race, win, collect trophies", color = Color.White.copy(alpha = 0.92f), fontSize = 14.sp)
            }
        }
        if (level != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("${level.questions} questions"); Chip("${level.seconds} s each"); if (level.speedBonus >= 100) Chip("⚡ speed counts")
        }
    }
}

/** a big button with an icon, a title and a line under it */
@Composable
fun ArenaButton(emoji: String, title: String, sub: String, colors: List<Color>, enabled: Boolean, onClick: () -> Unit) {
    GradientCard(colors, Modifier.fillMaxWidth().heightIn(min = 72.dp).alpha(if (enabled) 1f else 0.55f), onClick = if (enabled) onClick else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 34.sp, modifier = Modifier.padding(end = 12.dp))
            Column {
                Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(sub, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp)
            }
        }
    }
}
