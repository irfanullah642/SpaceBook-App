package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 3. Exam: 10 MCQs Per Page with Vibrant UI, Textbook Verification & In-place Updates
@Composable
fun ExamTenMcqsView(
    questions: List<McqItem>,
    currentPage: Int,
    userAnswers: Map<Int, Int>,
    onAnswer: (Int, Int) -> Unit,
    onVerify: (McqItem) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit
) {
    val startIndex = currentPage * 10
    val endIndex = minOf(startIndex + 10, questions.size)
    val pageQuestions = questions.subList(startIndex, endIndex)
    val totalPages = (questions.size + 9) / 10

    // Compute live session stats
    val totalAnswered = userAnswers.size
    var totalCorrect = 0
    userAnswers.forEach { (qIdx, ans) ->
        if (qIdx < questions.size && ans == questions[qIdx].answer) {
            totalCorrect++
        }
    }
    val accuracy = if (totalAnswered > 0) (totalCorrect * 100) / totalAnswered else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Vibrant Exam Top Banner with Live Stats
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF1E3A8A))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Q. ${startIndex + 1} of ${questions.size}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color.White
                        )

                        // Timer Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFECFDF5))
                                .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "⏱️ 00:28:45",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF047857)
                            )
                        }

                        Text("🔖", fontSize = 16.sp)
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x3310B981))
                                .border(1.dp, Color(0xFF10B981), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("⭐ Score: $totalCorrect / $totalAnswered", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6EE7B7))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x3338BDF8))
                                .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("📊 Accuracy: $accuracy%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBAE6FD))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x33C084FC))
                                .border(1.dp, Color(0xFFC084FC), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("🚀 $totalAnswered / ${questions.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3E8FF))
                        }
                    }
                }
            }
        }

        items(
            count = pageQuestions.size,
            key = { localIdx -> startIndex + localIdx }
        ) { localIdx ->
            val globalIdx = startIndex + localIdx
            val q = pageQuestions[localIdx]
            val selected = userAnswers[globalIdx]
            val isAnswered = (selected != null)

            val subjectColor = when {
                q.subject.contains("urdu", true) -> Color(0xFF10B981)
                q.subject.contains("eng", true) -> Color(0xFF0284C7)
                q.subject.contains("math", true) -> Color(0xFFF59E0B)
                q.subject.contains("sci", true) || q.subject.contains("bio", true) || q.subject.contains("chem", true) || q.subject.contains("phys", true) -> Color(0xFF06B6D4)
                q.subject.contains("isl", true) -> Color(0xFF8B5CF6)
                else -> Color(0xFF6366F1)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Accent border on the left
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(subjectColor)
                    )

                    Column(Modifier.padding(14.dp)) {
                        // Cadre Verification, Exercise vs SLO Badge & Cognitive Level Bar
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("🎯 ETEA / NTS PST Verified", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (q.isSlo) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFFECFDF5))
                                            .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text("🎯 SLO Conceptual", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF047857))
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFFEFF6FF))
                                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text("📘 Textbook Exercise", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1D4ED8))
                                    }
                                }

                                val diffText = if (q.cls <= 2) "⭐ Knowledge" else if (q.subject.contains("math", true) || q.subject.contains("sci", true)) "🔥 Analytical" else "💡 Understanding"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                    Text(diffText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                                }
                            }
                        }

                        // Hierarchy strip with Study Topic and Verify Page Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "QUESTION ${globalIdx + 1} • Class ${q.cls} ${q.subject}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF475569)
                                )
                                Text(
                                    "Unit ${q.chapter} › ${q.topic}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = subjectColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { onVerify(q) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("📖 Lesson", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                }
                                Button(
                                    onClick = { onVerify(q) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF0FDF4)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("🔍 Page ${q.page}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(q.question, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF0F172A))
                        if (q.urdu.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(q.urdu, fontSize = 13.sp, color = Color(0xFF1E293B), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        q.options.forEachIndexed { optIdx, optText ->
                            val isSelected = (selected == optIdx)
                            val isCorrect = (optIdx == q.answer)

                            val badgeBg = when (optIdx) {
                                0 -> Color(0xFFE0E7FF)
                                1 -> Color(0xFFF3E8FF)
                                2 -> Color(0xFFDCFCE7)
                                else -> Color(0xFFFEF3C7)
                            }
                            val badgeText = when (optIdx) {
                                0 -> Color(0xFF4338CA)
                                1 -> Color(0xFF7E22CE)
                                2 -> Color(0xFF15803D)
                                else -> Color(0xFFB45309)
                            }

                            val bgColor = when {
                                !isAnswered -> Color.White
                                isCorrect -> Color(0xFFECFDF5)
                                isSelected -> Color(0xFFFEF2F2)
                                else -> Color.White
                            }
                            val borderColor = when {
                                !isAnswered -> Color(0xFFE2E8F0)
                                isCorrect -> Color(0xFF10B981)
                                isSelected -> Color(0xFFEF4444)
                                else -> Color(0xFFE2E8F0)
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable(enabled = !isAnswered) { onAnswer(globalIdx, optIdx) },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(if (isAnswered && (isCorrect || isSelected)) 1.5.dp else 1.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isAnswered && isCorrect) Color(0xFF10B981) else if (isAnswered && isSelected) Color(0xFFEF4444) else badgeBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (isAnswered && isCorrect) "✓" else if (isAnswered && isSelected) "✗" else "${('A'.code + optIdx).toChar()}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            color = if (isAnswered && (isCorrect || isSelected)) Color.White else badgeText
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        optText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0F172A),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isAnswered && isCorrect) {
                                        Text(
                                            "✓ Correct",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF059669)
                                        )
                                    } else if (isAnswered && isSelected) {
                                        Text(
                                            "✗ Your Choice",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFDC2626)
                                        )
                                    }
                                }
                            }
                        }

                        if (isAnswered && q.explanation.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text("💡 ${q.explanation}", fontSize = 11.sp, color = Color(0xFF1E293B), lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrevPage,
                        enabled = currentPage > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (currentPage > 0) Color(0xFFF8FAFC) else Color(0xFFF1F5F9),
                            contentColor = if (currentPage > 0) Color(0xFF334155) else Color(0xFF94A3B8)
                        ),
                        border = BorderStroke(1.dp, if (currentPage > 0) Color(0xFFCBD5E1) else Color(0xFFE2E8F0)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("< Previous", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Status Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFECFDF5))
                            .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                "Page ${currentPage + 1} of $totalPages",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46)
                            )
                        }
                    }

                    Button(
                        onClick = onNextPage,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (currentPage == totalPages - 1) "Finish ✓" else "Next >",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
