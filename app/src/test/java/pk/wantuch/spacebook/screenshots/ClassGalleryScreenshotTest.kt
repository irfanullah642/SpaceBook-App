package pk.wantuch.spacebook.screenshots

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
import pk.wantuch.spacebook.data.remote.AccessDto
import pk.wantuch.spacebook.data.remote.Catalog
import pk.wantuch.spacebook.data.remote.EntitlementsDto
import pk.wantuch.spacebook.ui.library.ClassGallery
import pk.wantuch.spacebook.ui.library.GalleryAccess
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme
import java.io.File

/** The class selection page (ui/library/ClassGallery.kt) on a phone and a tablet, with a Student plan for Class 9 (app/build/screenshots/). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h2200dp-xxhdpi")
class ClassGalleryScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val catalog: Catalog = Json { ignoreUnknownKeys = true }.decodeFromString(File("src/main/assets/app_catalog.json").readText())
    private val access = GalleryAccess(AccessDto(readClasses = listOf("cls9"), readSubjects = listOf("cls10-phy")), owner = false, free = 2, entitlements = EntitlementsDto(), signedIn = true)

    private fun shot(name: String) {
        rule.setContent { SpaceBookTheme(themeMode = 1, fontScalePercent = 100) { ClassGallery(catalog.classes, access, onOpen = {}, onBuy = {}) } }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun classesPhone() = shot("classes_phone")

    @Config(qualifiers = "w1280dp-h1100dp-mdpi")
    @Test fun classesTablet() = shot("classes_tablet")
}
