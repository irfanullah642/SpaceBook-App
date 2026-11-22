package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.components.SbIcons
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.InputStream

// 1. Preparation GridView: All test names visible immediately
@Composable
fun PreparationGridView(tracks: List<TestTrack>, onSelect: (TestTrack) -> Unit) {
    // the website's new Tests Preps look (sb-tests-preps.js): banner, tinted cards, footer
    TestsPrepsLook(tracks, onSelect)
}

// 2. Class Covers GridView
@Composable
fun ClassCoversGridView(onSelectClass: (Int) -> Unit) {
    val context = LocalContext.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items((1..12).toList()) { clsNum ->
            val coverBitmap = remember(clsNum) {
                try {
                    val stream: InputStream = try {
                        context.assets.open("covers/$clsNum.png")
                    } catch (_: Exception) {
                        try {
                            context.assets.open("covers/$clsNum.webp")
                        } catch (_: Exception) {
                            context.assets.open("covers/class-cls$clsNum.webp")
                        }
                    }
                    BitmapFactory.decodeStream(stream)
                } catch (e: Exception) {
                    null
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectClass(clsNum) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap.asImageBitmap(),
                            contentDescription = "Class $clsNum",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentScale = ContentScale.FillBounds
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(Color(0xFFE2E8F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Class $clsNum", fontWeight = FontWeight.Bold, color = Color(0xFF0B2056))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Class $clsNum", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF0B2056))
                        Text("Books →", fontSize = 11.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Subject Books GridView inside selected Class
@Composable
fun SubjectBooksGridView(
    classNum: Int,
    subjects: List<CatalogSubject>,
    onSelectBook: (CatalogSubject) -> Unit
) {
    val context = LocalContext.current
    val folderSuffix = remember(classNum) {
        when (classNum) {
            1 -> "1st"
            2 -> "2nd"
            3 -> "3rd"
            else -> "${classNum}th"
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(subjects) { s ->
            val subSlug = s.id.substringAfter("cls$classNum-", "")
            val coverBitmap = remember(classNum, s.id) {
                try {
                    val stream: InputStream = if (s.id.contains("-mun-")) {
                        context.assets.open("covers/Munawar/${s.id}.webp")
                    } else {
                        context.assets.open("book_covers/$folderSuffix/kptb_cls${classNum}_$subSlug.webp")
                    }
                    BitmapFactory.decodeStream(stream)
                } catch (e: Exception) {
                    try {
                        val streamFallback = try {
                            context.assets.open("covers/$classNum.png")
                        } catch (_: Exception) {
                            context.assets.open("covers/class-cls$classNum.webp")
                        }
                        BitmapFactory.decodeStream(streamFallback)
                    } catch (e2: Exception) {
                        null
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectBook(s) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap.asImageBitmap(),
                            contentDescription = s.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp),
                            contentScale = ContentScale.FillBounds
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(s.emoji, fontSize = 36.sp)
                        }
                    }
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            s.name,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color(0xFF0B2056),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (s.ur.isNotEmpty()) {
                            Text(
                                s.ur,
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Download PDF ⬇️", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    }
                }
            }
        }
    }
}

@Composable
fun CadreFeatureTile(label: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// Test Configuration Dialog with Government Syllabus Policy Defaults & Links
@Composable
fun TestConfigDialog(
    track: TestTrack,
    onDismiss: () -> Unit,
    onStart: (String, String, List<String>, Boolean) -> Unit
) {
    val context = LocalContext.current
    var difficulty by remember { mutableStateOf("easy_hard") }
    var dailyLimit by remember { mutableStateOf("30") }
    var includeStory by remember { mutableStateOf(true) }

    // Look up government syllabus policy
    val govt = remember(track.id) {
        GOVT_SYLLABUS_MAP[track.id] ?: GOVT_SYLLABUS_MAP["pst"]!!
    }

    // Default checked subjects according to official government policy
    val selectedSubjects = remember(track.id) {
        mutableStateListOf<String>().apply { addAll(govt.subjects) }
    }

    val questionTypes = listOf(
        "MCQs", "True / False",
        "Words meaning", "Synonyms / Antonyms",
        "Short questions", "Long questions"
    )
    val selectedTypes = remember { mutableStateListOf("MCQs", "Words meaning") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. PINNED MODERN HEADER
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEFF6FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(track.emoji, fontSize = 22.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${track.title} Practice Setup",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE2E8F0))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = track.scale.ifEmpty { "ETEA / NTS Cadre" },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Official Govt Policy",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                    // Close Button
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = SbIcons.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFF475569)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                // 2. SCROLLABLE BODY
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sub-pills (Practice, Mock Test, Past Papers)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF16A34A))
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text("Practice", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text("Mock Test", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text("Past Papers", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Trophy Hero Banner
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF15803D), Color(0xFF16A34A))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🏆", fontSize = 28.sp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "${track.title} (${track.fullName})",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "ETEA / NTS Verified KPK Syllabus Bank",
                                        color = Color(0xFFDCFCE7),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }

                    // 6 Feature Grid (2x3)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadreFeatureTile("📖 Chapter-wise Practice", Color(0xFFECFDF5), Color(0xFF059669), Modifier.weight(1f))
                            CadreFeatureTile("⏱️ Full Length Mock Test", Color(0xFFEFF6FF), Color(0xFF2563EB), Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadreFeatureTile("📚 Subject-wise Test", Color(0xFFFEF3C7), Color(0xFFD97706), Modifier.weight(1f))
                            CadreFeatureTile("📑 Syllabus & Weightage", Color(0xFFFCE7F3), Color(0xFFDB2777), Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadreFeatureTile("🎯 Weak Areas Practice", Color(0xFFEDE9FE), Color(0xFF7C3AED), Modifier.weight(1f))
                            CadreFeatureTile("📜 Past Papers Solved", Color(0xFFE0F2FE), Color(0xFF0284C7), Modifier.weight(1f))
                        }
                    }

                    // Your Progress Bar
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Progress", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            Text("64%", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF16A34A))
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { 0.64f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFF16A34A),
                            trackColor = Color(0xFFE2E8F0)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text("640 / 1,000 Questions", fontSize = 10.sp, color = Color(0xFF64748B))
                    }

                    // Government Policy Alert Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF0FDF4))
                            .border(BorderStroke(1.dp, Color(0xFFBBF7D0)), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🏛️", fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Official KPK Syllabus & Distribution:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF166534)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(govt.summary, fontSize = 11.sp, color = Color(0xFF14532D), lineHeight = 16.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "📥 View Official Syllabus PDF ↗",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7),
                                modifier = Modifier.clickable {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(govt.link))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                }
                            )
                        }
                    }

                    // Question Progression Order (Segmented Pills)
                    Column {
                        Text(
                            "Question Progression Order",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(
                                "easy_hard" to "📈 Easy → Hard",
                                "hard_easy" to "📉 Hard → Easy",
                                "random" to "🎲 Random"
                            )
                            options.forEach { (key, label) ->
                                val isSelected = difficulty == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) Color(0xFF0284C7) else Color(0xFFF1F5F9))
                                        .border(
                                            BorderStroke(1.dp, if (isSelected) Color(0xFF0284C7) else Color(0xFFE2E8F0)),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { difficulty = key }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF334155),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Per-Session Question Limit
                    Column {
                        Text(
                            "Per-Session Question Limit",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val limits = listOf(
                                "10" to "10 Qs",
                                "30" to "30 Qs",
                                "50" to "50 Qs",
                                "100" to "100 Qs",
                                "4000" to "All (4k+)"
                            )
                            limits.forEach { (valKey, label) ->
                                val isSelected = dailyLimit == valKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF0284C7) else Color(0xFFF1F5F9))
                                        .border(
                                            BorderStroke(1.dp, if (isSelected) Color(0xFF0284C7) else Color(0xFFE2E8F0)),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { dailyLimit = valKey }
                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF334155),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Story & Chapter Narrative Questions Option
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFEFF6FF))
                            .border(BorderStroke(1.dp, Color(0xFFBFDBFE)), RoundedCornerShape(10.dp))
                            .clickable { includeStory = !includeStory }
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = includeStory,
                                onCheckedChange = { includeStory = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2563EB)),
                                modifier = Modifier.size(20.dp).padding(top = 2.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "📖 Include Story & Lesson Narrative Questions",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1E3A8A)
                                )
                                Text(
                                    "(سبق و کہانی کے فہم سے متعلق سوالات)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF2563EB)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Includes reading comprehension & narrative questions from KPK textbooks along with grammar & syllabus rules.",
                                    fontSize = 10.sp,
                                    color = Color(0xFF475569),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    // Question Formats / Types
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Question Formats Included",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "${selectedTypes.size} selected",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF64748B)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        questionTypes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { type ->
                                    val isChecked = selectedTypes.contains(type)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isChecked) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                                            .border(
                                                BorderStroke(1.dp, if (isChecked) Color(0xFF93C5FD) else Color(0xFFE2E8F0)),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                if (isChecked) selectedTypes.remove(type)
                                                else selectedTypes.add(type)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (isChecked) Color(0xFF2563EB) else Color.White)
                                                    .border(BorderStroke(1.dp, if (isChecked) Color(0xFF2563EB) else Color(0xFFCBD5E1)), RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isChecked) {
                                                    Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = type,
                                                fontSize = 11.sp,
                                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isChecked) Color(0xFF1E3A8A) else Color(0xFF475569)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }

                    // Syllabus Subjects
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Syllabus Subjects (${selectedSubjects.size} Active)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Reset to Govt Policy",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7),
                                modifier = Modifier.clickable {
                                    selectedSubjects.clear()
                                    selectedSubjects.addAll(govt.subjects)
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val allSubjects = listOf(
                            "English", "General Science", "Mathematics",
                            "Urdu", "Islamiyat", "Social Studies",
                            "Biology", "Chemistry", "Physics",
                            "Drawing", "HPE", "Quran", "Arabic"
                        )
                        allSubjects.chunked(3).forEach { rowSubs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowSubs.forEach { sub ->
                                    val isSelected = selectedSubjects.contains(sub)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                                            .border(
                                                BorderStroke(1.dp, if (isSelected) Color(0xFF93C5FD) else Color(0xFFE2E8F0)),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                if (isSelected) selectedSubjects.remove(sub)
                                                else selectedSubjects.add(sub)
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (if (isSelected) "✓ " else "") + sub,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                for (k in rowSubs.size until 3) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                // 3. PINNED BOTTOM ACTION BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.32f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 13.sp,
                            color = Color(0xFF475569),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = { onStart(difficulty, dailyLimit, selectedSubjects.toList(), includeStory) },
                        modifier = Modifier
                            .weight(0.68f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text(
                            text = "Start Practice (10 Per Page) →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
