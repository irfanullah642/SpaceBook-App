package pk.wantuch.spacebook.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import pk.wantuch.spacebook.domain.model.PastPaperIndex
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.ui.home.FbTopBar
import pk.wantuch.spacebook.ui.home.HubActions
import pk.wantuch.spacebook.ui.home.HubContent
import pk.wantuch.spacebook.ui.home.MyNumbers
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme
import java.io.File

/** Home = the Study & Test Hub (HubScreen.kt), drawn on the PC into app/build/screenshots/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h2000dp-xxhdpi")
class HubScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val catalog: Catalog = json.decodeFromString(File("src/main/assets/app_catalog.json").readText())
    private val sample: PrepSnapshot = json.decodeFromString(File("src/test/resources/prep_sample.json").readText())
    private val index: PastPaperIndex = json.decodeFromString(File("src/main/assets/pastpapers/index.json").readText())

    @Test fun hub() {
        val papers = index.folders.flatMap { (f, l) -> l.map { f to it } }
        rule.setContent {
            SpaceBookTheme(themeMode = 1, fontScalePercent = 100) {
                Column(Modifier.fillMaxSize()) {
                    FbTopBar("hub", {}, {})
                    HubContent(MyNumbers.of(sample), papers, HubActions({}, {}, {}, {}))
                }
            }
        }
        rule.onRoot().captureRoboImage("build/screenshots/hub_phone.png")
    }

    @Config(qualifiers = "w1280dp-h1000dp-mdpi")
    @Test fun hubTablet() {
        val papers = index.folders.flatMap { (f, l) -> l.map { f to it } }
        rule.setContent {
            SpaceBookTheme(themeMode = 1, fontScalePercent = 100) {
                Column(Modifier.fillMaxSize()) {
                    FbTopBar("hub", {}, {})
                    HubContent(MyNumbers.of(sample), papers, HubActions({}, {}, {}, {}))
                }
            }
        }
        rule.onRoot().captureRoboImage("build/screenshots/hub_tablet.png")
    }
}
