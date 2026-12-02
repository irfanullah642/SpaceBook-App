@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import pk.wantuch.spacebook.domain.model.ExamCountdown
import pk.wantuch.spacebook.domain.model.todayNumber
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.Readiness
import pk.wantuch.spacebook.domain.model.ReadinessBand
import pk.wantuch.spacebook.domain.model.ReadinessCalc

/** The readiness of the test the learner used last (PST, CT ...), with its name. */
data class ReadinessUi(val testId: String, val title: String, val readiness: Readiness)

private val Green = Color(0xFF3FB950)
private val Amber = Color(0xFFF5C542)
private val Red = Color(0xFFF85149)

fun bandText(b: ReadinessBand) = when (b) {
    ReadinessBand.READY -> "Ready for the test"
    ReadinessBand.GETTING_THERE -> "Getting there"
    ReadinessBand.NEEDS_WORK -> "Needs more practice"
}

private fun bandColor(b: ReadinessBand) = when (b) {
    ReadinessBand.READY -> Green
    ReadinessBand.GETTING_THERE -> Amber
    ReadinessBand.NEEDS_WORK -> Red
}

/**
 * Home's test readiness (SpaceBook 2.0): one number that says how ready the learner is for the test they practise, from their own answers.
 * The score is free for everyone. Which topics are weak, and the practice for them, come with the Test Prep Plan ([paid]).
 */
@Composable
fun ReadinessCard(r: ReadinessUi, paid: Boolean, onPractise: () -> Unit, onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    val x = r.readiness
    val context = LocalContext.current
    var examDay by remember(r.testId) { mutableStateOf(ExamDates.get(context, r.testId)) }
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${r.title} readiness", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            ExamRow(r.title, examDay) { examDay = it; ExamDates.set(context, r.testId, it) }
            if (!x.enough) {
                Text("Answer ${ReadinessCalc.MIN_ANSWERS} questions in ${r.title} to see how ready you are. ${x.answered} of ${ReadinessCalc.MIN_ANSWERS} so far.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { (x.answered / ReadinessCalc.MIN_ANSWERS.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Button(onClick = onPractise, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) { Text("Practise ${r.title}") }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${x.percent}%", fontWeight = FontWeight.Bold, fontSize = 28.sp, color = bandColor(x.band))
                    Text(bandText(x.band), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                }
                LinearProgressIndicator(progress = { x.percent / 100f }, modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp), color = bandColor(x.band), trackColor = MaterialTheme.colorScheme.surfaceVariant)
                if (paid) {
                    if (x.weak.isNotEmpty()) {
                        Text("Weak topics", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            x.weak.forEach { w -> Surface(shape = RoundedCornerShape(10.dp), color = Red.copy(alpha = 0.18f)) { Text(w, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) } }
                        }
                    }
                    Button(onClick = onPractise, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) { Text(if (x.weak.isNotEmpty()) "Practise weak topics" else "Keep practising") }
                } else {
                    Text("🔒 See which topics are weak and practise them with the Test Prep Plan.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = onUnlock, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color(0xFF3A2A00)),
                    ) { Text("See the Test Prep Plan", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** A slim banner at the bottom of the Jobs screen: the readiness for the learner's test, and a way to practise it. */
@Composable
fun ReadinessBanner(r: ReadinessUi, onPractise: () -> Unit, modifier: Modifier = Modifier) {
    val x = r.readiness
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (x.enough) "Your ${r.title} readiness: ${x.percent}%" else "Practise ${r.title} to see your readiness", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(if (x.enough) bandText(x.band) else "${x.answered} of ${ReadinessCalc.MIN_ANSWERS} questions so far", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.TextButton(onClick = onPractise) { Text("Practise") }
        }
    }
}

/** "N days to PST" with a way to set or clear the date. The date is the learner's own, kept on the phone. */
@Composable
internal fun ExamRow(test: String, examDay: Int?, onChange: (Int?) -> Unit) {
    val context = LocalContext.current
    val today = todayNumber()
    val line = ExamCountdown.text(examDay, today, test)
    fun pick() {
        val c = java.util.Calendar.getInstance()
        if (examDay != null && examDay >= today) c.timeInMillis = examDay * 86_400_000L + 12 * 3_600_000L
        val d = android.app.DatePickerDialog(context, { _, y, m, dd ->
            val u = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m, dd) }
            val day = (u.timeInMillis / 86_400_000L).toInt()
            if (ExamCountdown.isValid(day, todayNumber())) onChange(day)
        }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH))
        d.datePicker.minDate = System.currentTimeMillis() - 1000
        d.datePicker.maxDate = System.currentTimeMillis() + ExamCountdown.MAX_DAYS * 86_400_000L
        d.show()
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(line ?: "Is your $test date fixed?", Modifier.weight(1f), fontSize = 13.sp, fontWeight = if (line != null) FontWeight.SemiBold else FontWeight.Normal, color = if (line != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { pick() }) { Text(if (line != null) "Change" else "Set exam date") }
        if (line != null) TextButton(onClick = { onChange(null) }) { Text("Clear") }
    }
}
