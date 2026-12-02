package pk.wantuch.spacebook.ui.practice

import pk.wantuch.spacebook.ui.theme.ti
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.R

private val Navy: Color get() = ti(0xFF0B2056)
private val Blue = Color(0xFF0785FF)
private val Green = Color(0xFF079F51)
private val Line = Color(0xFFD7E6F8)

/**
 * Practice tab: Test Preps and Study Plan options.
 * Shows "Create Plan" if not created, or "Start Practice" once created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    onOpen: (page: String, title: String) -> Unit,
    vm: PracticeViewModel = hiltViewModel(),
) {
    val prep by vm.prep.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = vm::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        PracticeContent(
            hasTestPrep = prep?.tests?.tests?.isNotEmpty() == true,
            hasStudyPlan = prep?.plans?.isNotEmpty() == true,
            onOpen = onOpen,
        )
    }
}

/** Pure rendering of the Practice Hub for both production and screenshot testing. */
@Composable
fun PracticeContent(
    hasTestPrep: Boolean,
    hasStudyPlan: Boolean,
    onOpen: (page: String, title: String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        Image(
            painterResource(R.drawable.sb_logo),
            "SpaceBook",
            Modifier.width(150.dp),
            contentScale = ContentScale.FillWidth,
        )
        Text(
            "Practice Hub",
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy,
            letterSpacing = (-1).sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            "Build your skills and get ready for success!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        TestPrepOptionCard(
            hasTestPrep = hasTestPrep,
            onClick = { onOpen("test-prep", "Test Preparation") },
        )

        Spacer(Modifier.height(16.dp))

        StudyPlanOptionCard(
            hasStudyPlan = hasStudyPlan,
            onClick = { onOpen("study-plan", "Study Plan") },
        )
    }
}

@Composable
private fun TestPrepOptionCard(hasTestPrep: Boolean, onClick: () -> Unit) {
    Surface(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Line),
        shadowElevation = 1.dp,
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(ti(0xFFDDEEFF), ti(0xFFF4FAFF))))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Image(
                    painterResource(R.drawable.pr_hero_left),
                    null,
                    Modifier.width(88.dp),
                    contentScale = ContentScale.FillWidth,
                )
                Column(Modifier.weight(1f).padding(start = 8.dp, end = 4.dp)) {
                    Text(
                        "TESTS PREP",
                        color = Blue,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = Navy)) {
                                append(if (hasTestPrep) "Start " else "Create ")
                            }
                            withStyle(SpanStyle(color = if (hasTestPrep) Green else Blue)) {
                                append(if (hasTestPrep) "Practice" else "Plan")
                            }
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    )
                    Text(
                        if (hasTestPrep)
                            "Practice MCQs, short questions and long questions from all subjects."
                        else
                            "Prepare for competitive exams and create your test prep plan.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Image(
                    painterResource(R.drawable.pr_hero_right),
                    null,
                    Modifier.width(58.dp),
                    contentScale = ContentScale.FillWidth,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (hasTestPrep)
                            Brush.verticalGradient(listOf(Color(0xFF14A85F), Color(0xFF0A8A47)))
                        else
                            Brush.verticalGradient(listOf(Color(0xFF0785FF), Color(0xFF0066CC)))
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(ti(0xFFFFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (hasTestPrep) "▶" else "+",
                        color = if (hasTestPrep) Green else Blue,
                        fontSize = if (hasTestPrep) 12.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    if (hasTestPrep) "Start Test Preps Practice" else "Create Plan",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun StudyPlanOptionCard(hasStudyPlan: Boolean, onClick: () -> Unit) {
    Surface(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Line),
        shadowElevation = 1.dp,
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(ti(0xFFE3F2FD), ti(0xFFF4FAFF))))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Image(
                    painterResource(R.drawable.pr_plan),
                    null,
                    Modifier
                        .size(72.dp)
                        .padding(top = 2.dp),
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        "STUDY PLAN",
                        color = Blue,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = Navy)) {
                                append(if (hasStudyPlan) "Start " else "Create ")
                            }
                            withStyle(SpanStyle(color = if (hasStudyPlan) Green else Blue)) {
                                append(if (hasStudyPlan) "Practice" else "Plan")
                            }
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    )
                    Text(
                        if (hasStudyPlan)
                            "Follow your plan, stay consistent and achieve your goals."
                        else
                            "Make a plan for a class, subjects or chapters to organize your daily study.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (hasStudyPlan)
                            Brush.verticalGradient(listOf(Color(0xFF14A85F), Color(0xFF0A8A47)))
                        else
                            Brush.verticalGradient(listOf(Color(0xFF0785FF), Color(0xFF0066CC)))
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(ti(0xFFFFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (hasStudyPlan) "▶" else "+",
                        color = if (hasStudyPlan) Green else Blue,
                        fontSize = if (hasStudyPlan) 12.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    if (hasStudyPlan) "Start Study Plan Practice" else "Create Plan",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White)
            }
        }
    }
}
