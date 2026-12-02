package pk.wantuch.spacebook.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pk.wantuch.spacebook.domain.model.ProjectWords
import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.ui.library.LibraryContent
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme
import java.io.File

/** The Book Selection page (ui/library/BookSelection.kt), drawn on the PC with the real catalog and word counts (app/build/screenshots/). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h2400dp-xxhdpi")
class BookSelectionScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val catalog: Catalog = Json { ignoreUnknownKeys = true }.decodeFromString(File("src/main/assets/app_catalog.json").readText())
    private val words = ProjectWords.parse(File("src/main/assets/site/js/word_stats_summary.js").readText())

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent {
            SpaceBookTheme(themeMode = 1, fontScalePercent = 100) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
        assertTrue(File("build/screenshots/$name.png").length() > 5_000)
    }

    @Ignore("These Content composables now build Hilt ViewModels inside (offline download buttons); hoist them out or run as a @HiltAndroidTest, then remove this line.")
    @Test fun class9Locked() = shot("books_cls9_locked") {
        LibraryContent(catalog.classes, "cls9", emptyMap(), {}, {}, {}, myClassId = "cls5", fullAccess = { false }, freeChapters = 2, words = words?.classes?.get("cls9"))
    }

    @Ignore("These Content composables now build Hilt ViewModels inside (offline download buttons); hoist them out or run as a @HiltAndroidTest, then remove this line.")
    @Test fun class9Mine() = shot("books_cls9_mine") {
        LibraryContent(catalog.classes, "cls9", emptyMap(), {}, {}, {}, myClassId = "cls9", fullAccess = { true }, words = words?.classes?.get("cls9"))
    }
}
