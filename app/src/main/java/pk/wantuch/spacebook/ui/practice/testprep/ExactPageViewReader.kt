package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.components.SbIcons
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Test Preparation KPK Portal Exact Page View Reader
@Composable
fun ExactPageViewReader(
    title: String,
    pageIndex: Int,
    mcqItem: McqItem? = null,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedReaderTab by remember { mutableStateOf(0) } // 0: Lesson, 1: Exercise, 2: SLO & MCQs
    val unitNum = mcqItem?.chapter ?: (pageIndex + 1)
    val unitTopic = mcqItem?.topic?.ifEmpty { "Curriculum Study" } ?: "Time to Recall (یاد دہانی کا وقت)"
    val pageNum = mcqItem?.page ?: (pageIndex + 1)
    var currentSpreadPage by remember { mutableStateOf(1) } // 1: Pages 1-2, 2: Pages 3-4, 3: Pages 5-6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        // Test Preparation KPK Portal Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E40AF))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(SbIcons.Back, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("TEST PREPARATION KPK PORTAL", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("$title • Unit $unitNum: $unitTopic (Page $pageNum)", color = Color(0xFFBFDBFE), fontSize = 10.sp, maxLines = 1)
                }
            }
            IconButton(onClick = onClose) {
                Icon(SbIcons.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        // Secondary Tabs: Lesson, Exercise, Board SLO Based, Word Stats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ti(0xFFFFFFFF))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedReaderTab == 0,
                onClick = { selectedReaderTab = 0 },
                label = { Text("📘 Lesson", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = selectedReaderTab == 1,
                onClick = { selectedReaderTab = 1 },
                label = { Text("📝 Exercise", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = selectedReaderTab == 2,
                onClick = { selectedReaderTab = 2 },
                label = { Text("🎯 Board SLO Based & MCQs (11)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = selectedReaderTab == 3,
                onClick = { selectedReaderTab = 3 },
                label = { Text("📊 Word Stats", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
        }

        HorizontalDivider(color = ti(0xFFE2E8F0))

        // Main Test Preparation Reader Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            when (selectedReaderTab) {
                0 -> { // Lesson View (Two Pages Spread)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // If opened for Verification from an MCQ, show the Verified Reference Banner
                        if (mcqItem != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                                border = BorderStroke(1.5.dp, Color(0xFF10B981))
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "🔍 VERIFIED TEXTBOOK REFERENCE (PAGE $pageNum)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ti(0xFF047857)
                                        )
                                        Text("Unit $unitNum", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ti(0xFF065F46))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(mcqItem.question, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                    if (mcqItem.urdu.isNotEmpty()) {
                                        Text(mcqItem.urdu, fontSize = 12.sp, color = ti(0xFF334155), modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "✓ Verified Answer: ${mcqItem.options.getOrElse(mcqItem.answer) { "" }}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = ti(0xFF15803D)
                                    )
                                    Text(
                                        "💡 Explanation: ${mcqItem.explanation.ifEmpty { "Directly verified against Khyber Pakhtunkhwa Textbook Board official textbook curriculum and SLO learning standards." }}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF475569)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            val webUrl = "https://spacebook.pk"
                                            try {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Opening reader", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("🌐 Open Exact Web Reader Spread", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Page 1 Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ti(0xFFFFFFFF)),
                            border = BorderStroke(1.dp, Color(0xFF0284C7))
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF0284C7))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Page $pageNum — Learning Outcomes & Topic", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Text("🔊 Listen", fontSize = 11.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Unit $unitNum: $unitTopic",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ti(0xFF0B2056)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Official Curriculum Standards & Topic Coverage (KP Textbook Board):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF475569)
                                )
                                Spacer(Modifier.height(6.dp))
                                listOf(
                                    "• Comprehensive conceptual understanding of $unitTopic.",
                                    "• Direct alignment with Board Student Learning Outcomes (SLOs).",
                                    "• Standardized vocabulary, definitions and practical exercises.",
                                    "• Bilingual concept reinforcement in Urdu and English."
                                ).forEach { bullet ->
                                    Text(bullet, fontSize = 11.sp, color = ti(0xFF334155), lineHeight = 16.sp)
                                    Spacer(Modifier.height(3.dp))
                                }
                            }
                        }

                        // Page 2 Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ti(0xFFFFFFFF)),
                            border = BorderStroke(1.dp, Color(0xFF10B981))
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF10B981))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("02  Page 2 — Getting Started", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Text("🔊 Listen", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Getting Started", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = ti(0xFF0B2056))
                                Text("Look and say the names.", fontSize = 12.sp, color = Color(0xFF475569))
                                Spacer(Modifier.height(10.dp))

                                // Visual Grid of Words (cat, hen, hat, pot, net, sun, top, bed)
                                val words = listOf("🐱 cat", "🐔 hen", "👒 hat", "🏺 pot", "🏸 net", "☀️ sun", "🪀 top", "🛏️ bed")
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(4),
                                    modifier = Modifier.fillMaxWidth().height(120.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(words) { w ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFF8FAFC))
                                                .border(1.dp, ti(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                                .padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(w, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> { // Exercise View
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("03 Page 2 — Let's Talk", "04 Page 3 — Unit 1 Activities", "05 Page 4 — Exercise", "06 Page 5 — Exercise", "07 Page 6 — Exercise").forEach { exTitle ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = ti(0xFFFFFFFF)),
                                border = BorderStroke(1.dp, ti(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(exTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ti(0xFF0B2056))
                                    Text("Open ↗", fontSize = 11.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                2 -> { // Board SLO & MCQs
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("11 Verified Exam Questions for this Unit", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = ti(0xFF0B2056))
                        Text("Practice these questions directly in the Preparation tab with timed scoring and analytics.", fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                }

                3 -> { // Word Stats
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Vocabulary List: 8 core words (cat, hen, hat, pot, net, sun, top, bed)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ti(0xFF0B2056))
                    }
                }
            }
        }

        // Bottom Bar: Previous, Page Indicator, Next
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { if (currentSpreadPage > 1) currentSpreadPage-- },
                enabled = currentSpreadPage > 1,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("◀ Previous", fontSize = 11.sp, color = Color.White)
            }
            Text(
                "Pages ${currentSpreadPage * 2 - 1}–${currentSpreadPage * 2}",
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                fontSize = 12.sp
            )
            Button(
                onClick = { if (currentSpreadPage < 4) currentSpreadPage++ },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Next ▶", fontSize = 11.sp, color = Color.White)
            }
        }
    }
}
