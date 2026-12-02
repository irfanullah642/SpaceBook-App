package pk.wantuch.spacebook

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The dependency rule of the app, checked from the source files (no Android needed):
 *
 *     ui  ->  domain  <-  data          (di wires them together; platform = small Android helpers)
 *     ui  ->  platform  ->  domain
 *
 *  - domain (pure Kotlin: models, repository interfaces, use-cases) imports nothing from ui, data, platform, di or Android.
 *  - platform (Android adapters such as the asset readers and notifications) imports the domain only.
 *  - data and domain never import ui.
 *  - ui must not reach into data. The few screens that still do are the WebView / HTTP adapters (SbWebView, WebPool, ReaderViewModel,
 *    ReportRepository, AppViewModel's session token): they are listed, with the reason, in test/resources/architecture/ui-imports-data.txt.
 *    The list may only shrink: a new file in ui that imports data fails this test.
 */
class ArchitectureTest {
    private val root = File("src/main/java/pk/wantuch/spacebook")

    private fun kotlinFiles(dir: String): List<File> = File(root, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun imports(f: File): List<String> = f.readLines().map { it.trim() }.filter { it.startsWith("import ") }.map { it.removePrefix("import ") }

    private fun rel(f: File) = f.relativeTo(root).path.replace('\\', '/')

    @Test fun domainDependsOnNothingButKotlinAndInject() {
        val files = kotlinFiles("domain")
        assertTrue("the domain layer is missing", files.isNotEmpty())
        val bad = files.flatMap { f ->
            imports(f).filter { i ->
                i.startsWith("pk.wantuch.spacebook.data") || i.startsWith("pk.wantuch.spacebook.ui") || i.startsWith("pk.wantuch.spacebook.di") ||
                    i.startsWith("pk.wantuch.spacebook.platform") || i.startsWith("android.") || i.startsWith("androidx.") ||
                    i.startsWith("dagger.hilt") || i.startsWith("retrofit2") || i.startsWith("okhttp3")
            }.map { "${rel(f)}: $it" }
        }
        assertTrue("domain must not import ui, data, platform, di or Android:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun platformDependsOnTheDomainOnly() {
        val bad = kotlinFiles("platform").flatMap { f ->
            imports(f).filter { it.startsWith("pk.wantuch.spacebook.data") || it.startsWith("pk.wantuch.spacebook.ui") || it.startsWith("pk.wantuch.spacebook.di") }
                .map { "${rel(f)}: $it" }
        }
        assertTrue("platform may import the domain (and Android), not data, ui or di:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun dataAndDomainNeverImportTheScreens() {
        val bad = (kotlinFiles("data") + kotlinFiles("domain")).filter { f -> imports(f).any { it.startsWith("pk.wantuch.spacebook.ui") } }.map { rel(it) }
        assertTrue("data and domain must not import ui:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun noNewScreenReachesIntoTheDataLayer() {
        val allowed = File("src/test/resources/architecture/ui-imports-data.txt").readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()
        val now = kotlinFiles("ui").filter { f -> imports(f).any { it.startsWith("pk.wantuch.spacebook.data.") } }.map { rel(it) }.toSet()
        val added = (now - allowed).sorted()
        assertTrue(
            "These screens import the data layer directly. Use a domain interface / use-case instead (docs/ARCHITECTURE.md):\n" + added.joinToString("\n"),
            added.isEmpty(),
        )
    }
}
