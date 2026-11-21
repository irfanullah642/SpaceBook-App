package pk.wantuch.spacebook.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pk.wantuch.spacebook.data.prep.PrepSnapshot
import pk.wantuch.spacebook.data.prep.ProjectWords
import pk.wantuch.spacebook.data.remote.Catalog
import pk.wantuch.spacebook.ui.feed.CommentsState
import pk.wantuch.spacebook.ui.feed.FeedCallbacks
import pk.wantuch.spacebook.ui.feed.FeedContent
import pk.wantuch.spacebook.ui.feed.FeedState
import pk.wantuch.spacebook.ui.home.AccountInfo
import pk.wantuch.spacebook.ui.home.FbTopBar
import pk.wantuch.spacebook.ui.home.HomeActions
import pk.wantuch.spacebook.ui.home.HomeContent
import pk.wantuch.spacebook.ui.home.TAB_FEED
import pk.wantuch.spacebook.ui.home.TAB_STATS
import pk.wantuch.spacebook.ui.practice.testprep.REMOVED_TRACKS
import pk.wantuch.spacebook.ui.practice.testprep.TestTrack
import pk.wantuch.spacebook.ui.practice.testprep.TestsPrepsLook
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme
import java.io.File

/** The new Home (header, Stories, News Feed with Project Stats, My Stats) and the new Tests Preps, drawn on the PC into app/build/screenshots/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi")
class FbHomeScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val catalog: Catalog = json.decodeFromString(File("src/main/assets/app_catalog.json").readText())
    private val sample: PrepSnapshot = json.decodeFromString(File("src/test/resources/prep_sample.json").readText())
    private val project: ProjectWords = ProjectWords.parse(File("src/main/assets/site/js/word_stats_summary.js").readText())!!
    private val tracks: List<TestTrack> = json.decodeFromString<List<TestTrack>>(File("src/main/assets/prep_tests.json").readText()).filter { it.id !in REMOVED_TRACKS }
    private val now = 1_792_735_000_000L
    private val student = AccountInfo(name = "Ayesha Khan", subtitle = "Student", signedIn = true, planId = "free", coins = 1280)

    private fun home(name: String, tab: Int) {
        rule.setContent {
            SpaceBookTheme(themeMode = 1, fontScalePercent = 100) {
                Column(Modifier.fillMaxSize()) {
                    FbTopBar("home", "Ayesha Khan", {}, {}, {})
                    HomeContent(tab, {}, sample, project, catalog, student, HomeActions(), nowMillis = now, feedContent = { slot ->
                        FeedContent(FeedState(), CommentsState(), null, sample, 1280, catalog, "cls6", SnackbarHostState(), FeedCallbacks(), nowMillis = now, home = slot)
                    })
                }
            }
        }
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private fun preps(name: String) {
        rule.setContent { SpaceBookTheme(themeMode = 1, fontScalePercent = 100) { TestsPrepsLook(tracks) {} } }
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun homeFeedPhone() = home("home-fb-feed-phone", TAB_FEED)
    @Test fun homeMyStatsPhone() = home("home-fb-mystats-phone", TAB_STATS)
    @Test fun testsPrepsPhone() = preps("tests-preps-phone")

    @Config(qualifiers = "w1280dp-h900dp-mdpi")
    @Test fun homeFeedTablet() = home("home-fb-feed-tablet", TAB_FEED)

    @Config(qualifiers = "w1280dp-h900dp-mdpi")
    @Test fun testsPrepsTablet() = preps("tests-preps-tablet")
}
