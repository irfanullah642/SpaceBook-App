package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated Test Preparation Screen implementing the complete native KPK/ETEA Preparation Procedure:
 * - Search & Cadre categories (Teaching Cadres, Other Govt, All Tests)
 * - Cadre track cards (PST, CT, SST-Gen, SST-Math, SST-Bio, PET, DM, TT, AT, Lecturer, etc.)
 * - Setup & Syllabus mapping dialog (Official Govt syllabus breakdown, question progression, per-session limits, story narrative questions, syllabus subjects)
 * - Interactive 10 MCQs per page runner with instant evaluation, explanations, timer, live scores
 * - Verified textbook page reader for in-depth curriculum confirmation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestPrepMainScreen(
    onBack: (() -> Unit)? = null,
    /** "View in book" on the practice page: a subject's chapter (0-based), opened with the app's own reader */
    onOpenBook: (subjectId: String, chapter: Int) -> Unit = { _, _ -> },
    /** the Word Bank tab of a test: the website's Word Bank page (AppNav passes a FeatureScreen) */
    wordBank: @Composable () -> Unit = {},
) {
    // a card opens the practice page for that test (the website's sb-pastprep.js): past papers beside similar course MCQs
    val pastVm: PastPrepViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    var openTest by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val database = remember(context) { TestPrepDatabase.getInstance(context) }
    val mcqRepository = remember(context) { OfflineMcqRepository(context) }

    var tracks by remember { mutableStateOf<List<TestTrack>>(emptyList()) }

    // Active Exam flow state
    var selectedExamTrack by remember { mutableStateOf<TestTrack?>(null) }
    var isExamConfigOpen by remember { mutableStateOf(false) }
    var examQuestions by remember { mutableStateOf<List<McqItem>>(emptyList()) }
    var examPage by remember { mutableStateOf(0) } // 10 MCQs per page
    var userExamAnswers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var isExamActive by remember { mutableStateOf(false) }

    // Page Reader verification state
    var readingBookTitle by remember { mutableStateOf<String?>(null) }
    var readerPageIndex by remember { mutableStateOf(0) }
    var verifiedMcqItem by remember { mutableStateOf<McqItem?>(null) }

    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LaunchedEffect(Unit) {
        tracks = mcqRepository.loadTracks()
    }

    // a study plan reminder was tapped: open that test (PastPrepScreen then goes to where the student left off)
    LaunchedEffect(StudyPlans.pendingOpen, tracks) {
        val want = StudyPlans.pendingOpen ?: return@LaunchedEffect
        if (tracks.any { it.id == want }) { StudyPlans.pendingOpen = null; StudyPlans.pendingResume = want; openTest = want }
    }
    // Home: "Class 9 tests" / "Past papers" open the first test straight on that section
    LaunchedEffect(StudyPlans.pendingSection, tracks) {
        if (StudyPlans.pendingSection == null || StudyPlans.pendingOpen != null || tracks.isEmpty()) return@LaunchedEffect
        openTest = (tracks.firstOrNull { it.id == "pst" } ?: tracks.first()).id
    }
    // the workspace the student was in comes back after the app was closed (All tests clears it)
    LaunchedEffect(tracks) { if (openTest == null) WsState.test(context)?.let { id -> if (tracks.any { it.id == id }) openTest = id } }
    LaunchedEffect(openTest) { openTest?.let { WsState.saveTest(context, it) } }
    val pastTrack = openTest?.let { id -> tracks.firstOrNull { it.id == id } }
    if (pastTrack != null) {
        PastPrepScreen(pastVm, pastTrack, tracks = tracks, onSwitch = { openTest = it }, onBack = { WsState.clear(context); pastVm.close(); openTest = null }, onOpenBook = onOpenBook, wordBank = wordBank)
        return
    }

    // Native Back Handling
    BackHandler(enabled = true) {
        when {
            readingBookTitle != null -> {
                readingBookTitle = null
                verifiedMcqItem = null
            }
            isExamActive -> isExamActive = false
            onBack != null -> onBack()
        }
    }

    // the list of tests is drawn on navy (TestsPrepsLook.kt): its top bar goes navy with it
    val gridView = readingBookTitle == null && !isExamActive
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (gridView) tc(0xFF071640) else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            readingBookTitle != null -> readingBookTitle!!
                            isExamActive -> "${selectedExamTrack?.title} Practice"
                            else -> "Test Preparation"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = if (gridView) tf(Color.White) else tx(0xFF0B2056)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            readingBookTitle != null -> {
                                readingBookTitle = null
                                verifiedMcqItem = null
                            }
                            isExamActive -> isExamActive = false
                            onBack != null -> onBack()
                        }
                    }) {
                        Icon(SbIcons.Back, contentDescription = "Back")
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (gridView) tc(0x2934D399) else tc(0xFFECFDF5))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("100% Offline", color = if (gridView) tx(0xFF86EFAC) else tx(0xFF065F46), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = if (gridView) TopAppBarDefaults.topAppBarColors(containerColor = tc(0xFF071640), navigationIconContentColor = tf(Color.White), titleContentColor = tf(Color.White))
                    else TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (gridView) tc(0xFF071640) else tc(0xFFF8FAFC))
        ) {
            when {
                // BOOK READER (Exact Page View)
                readingBookTitle != null -> {
                    ExactPageViewReader(
                        title = readingBookTitle!!,
                        pageIndex = readerPageIndex,
                        mcqItem = verifiedMcqItem,
                        onPrev = { if (readerPageIndex > 0) readerPageIndex-- },
                        onNext = { if (readerPageIndex < 8) readerPageIndex++ },
                        onClose = {
                            readingBookTitle = null
                            verifiedMcqItem = null
                        }
                    )
                }

                // ACTIVE EXAM (10 MCQs Per Page)
                isExamActive -> {
                    ExamTenMcqsView(
                        questions = examQuestions,
                        currentPage = examPage,
                        userAnswers = userExamAnswers,
                        onAnswer = { qIdx, optIdx ->
                            val firstAnswer = !userExamAnswers.containsKey(qIdx)
                            val updated = userExamAnswers.toMutableMap()
                            updated[qIdx] = optIdx
                            userExamAnswers = updated

                            val q = examQuestions[qIdx]
                            if (firstAnswer) pastVm.playAnswer(optIdx == q.answer)
                            scope.launch {
                                database.testPrepDao().recordAttempt(
                                    TpQuestionAttempt(
                                        mcqId = "mcq_${q.id}",
                                        track = selectedExamTrack?.id ?: "pst",
                                        subject = q.category,
                                        correctAnswer = q.answer,
                                        selectedAnswer = optIdx,
                                        isCorrect = (optIdx == q.answer),
                                        attemptDate = todayDate
                                    )
                                )
                            }
                        },
                        onVerify = { q ->
                            readingBookTitle = "Class ${q.cls} • ${q.subject.ifEmpty { q.category.uppercase() }} (Page ${q.page})"
                            readerPageIndex = q.page - 1
                            verifiedMcqItem = q
                        },
                        onPrevPage = { if (examPage > 0) examPage-- },
                        onNextPage = {
                            val maxPage = (examQuestions.size - 1) / 10
                            if (examPage < maxPage) examPage++
                            else {
                                isExamActive = false
                            }
                        }
                    )
                }

                // PREPARATION VIEW (Grid of Cadre Tests)
                else -> {
                    PreparationGridView(tracks = tracks) { track -> openTest = track.id }
                }
            }

            // Test Style Configuration Modal with Official Government Syllabus Defaults
            if (isExamConfigOpen && selectedExamTrack != null) {
                TestConfigDialog(
                    track = selectedExamTrack!!,
                    onDismiss = { isExamConfigOpen = false },
                    onStart = { diff, dailyLimit, chosenSubjects, includeStory ->
                        isExamConfigOpen = false
                        scope.launch {
                            val count = if (dailyLimit == "4000" || dailyLimit == "All") 4000 else dailyLimit.toIntOrNull() ?: 30
                            val pool = mcqRepository.getQuestionsForTrack(
                                trackId = selectedExamTrack!!.id,
                                count = count,
                                selectedSubjects = chosenSubjects,
                                difficulty = diff,
                                includeStory = includeStory
                            )
                            examQuestions = pool
                            examPage = 0
                            userExamAnswers = emptyMap()
                            isExamActive = true
                        }
                    }
                )
            }
        }
    }
}
