package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * The Tests screen opened by a deep link (domain TestLink, route "test-focus/{test}/{section}?paper={paper}"): ONE section (REAL or PRAC) of ONE test,
 * with the named paper already chosen, and nothing else (no workspace tabs, no test list). Back goes to whoever opened it (the Prep path). Its state is
 * separate from the full Tests screen, so the workspace the learner left there (test, section) is not changed.
 */
@Composable
fun TestFocusScreen(
    test: String, section: String, paper: String, onBack: () -> Unit,
    onOpenBook: (subjectId: String, chapter: Int) -> Unit = { _, _ -> },
) {
    val vm: PastPrepViewModel = hiltViewModel()
    val context = LocalContext.current
    var tracks by remember { mutableStateOf<List<TestTrack>?>(null) }
    LaunchedEffect(Unit) { tracks = runCatching { OfflineMcqRepository(context).loadTracks() }.getOrDefault(emptyList()) }
    val list = tracks
    val track = list?.firstOrNull { it.id == test }
    val leave: () -> Unit = { vm.close(); onBack() }
    when {
        list == null -> Box(Modifier.fillMaxSize().background(PageBg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        track == null -> Column(Modifier.fillMaxSize().background(PageBg).statusBarsPadding().padding(16.dp)) {
            BackPill(" Back", leave)
            Text("This test could not be opened. Go back and try again.", color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 16.dp))
        }
        else -> PastPrepScreen(vm, track, tracks = list, onBack = leave, onOpenBook = onOpenBook, deepLink = TestFocus(section, paper))
    }
}
