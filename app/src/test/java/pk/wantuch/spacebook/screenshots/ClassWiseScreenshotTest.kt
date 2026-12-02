package pk.wantuch.spacebook.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pk.wantuch.spacebook.access.OwnerPass
import pk.wantuch.spacebook.data.Prefs
import pk.wantuch.spacebook.data.prep.PrepReaderImpl
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.Endpoint
import pk.wantuch.spacebook.data.repo.EntitlementsRepositoryImpl
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepScreen
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel
import pk.wantuch.spacebook.ui.practice.testprep.TestTrack
import pk.wantuch.spacebook.ui.theme.SpaceBookTheme
import retrofit2.Retrofit
import java.io.File

/** The Tests Preps page's three tabs, drawn on the PC into app/build/screenshots/ (Subject wise test, the new Class wise Test, Past Paper). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1400dp-xxhdpi")
class ClassWiseScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val tracks: List<TestTrack> = json.decodeFromString(File("src/main/assets/prep_tests.json").readText())

    private fun vm(): PastPrepViewModel {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = Prefs(ctx, json)
        val api = Retrofit.Builder().baseUrl(Endpoint.DEFAULT).build().create(ApiService::class.java)
        return PastPrepViewModel(ctx, PrepReaderImpl(ctx, Endpoint(), json), prefs, EntitlementsRepositoryImpl(ctx, api, prefs, json), OwnerPass(ctx), api, json, pk.wantuch.spacebook.support.FakePlayStore())
    }

    private fun idle() = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

    private fun shoot(test: String, cls: Int, tab: PastPrepViewModel.Tab, name: String, act: (PastPrepViewModel) -> Unit = {}) {
        val vm = vm()
        val track = tracks.first { it.id == test }
        rule.setContent { SpaceBookTheme(themeMode = 1, fontScalePercent = 100) { PastPrepScreen(vm, track, onBack = {}, onOpenBook = { _, _ -> }) } }
        rule.waitUntil(20_000) { idle(); vm.testId != null }
        vm.selectClass(cls)
        vm.selectTab(tab)
        rule.waitUntil(30_000) { idle(); Thread.sleep(50); !vm.loading }
        act(vm)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun classWisePst9() = shoot("pst", 9, PastPrepViewModel.Tab.CLASS, "classwise-pst-9") { vm ->
        vm.cwAnswer(1, 0); vm.cwChange(2)
    }
    @Test fun classWiseMdcat1() = shoot("mdcat", 1, PastPrepViewModel.Tab.CLASS, "classwise-mdcat-1")
    @Test fun subjectWise() = shoot("pst", 9, PastPrepViewModel.Tab.SUBJECT, "subjectwise-pst-9")
}
