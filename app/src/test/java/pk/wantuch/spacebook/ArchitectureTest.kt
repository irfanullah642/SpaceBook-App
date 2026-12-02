package pk.wantuch.spacebook

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The dependency rule of the app, checked from the source files (no Android needed):
 *
 *     ui  ->  domain  <-  data          (di wires them together)
 *
 *  - domain (pure Kotlin: models, repository interfaces, use-cases) imports nothing from ui, data, di or Android.
 *  - ui must not reach into data. Some screens still do (the migration to domain interfaces is going feature by feature, see
 *    docs/ARCHITECTURE.md "Clean architecture"): they are listed in test/resources/architecture/ui-imports-data.txt. The list may only
 *    shrink: a new file in ui that imports data fails this test; when a screen is moved to the domain, delete its line.
 */
class ArchitectureTest {
    private val root = File("src/main/java/pk/wantuch/spacebook")

    private fun kotlinFiles(dir: String): List<File> = File(root, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun imports(f: File): List<String> = f.readLines().map { it.trim() }.filter { it.startsWith("import ") }.map { it.removePrefix("import ") }

    @Test fun domainDependsOnNothingButKotlinAndInject() {
        val files = kotlinFiles("domain")
        assertTrue("the domain layer is missing", files.isNotEmpty())
        val bad = files.flatMap { f ->
            imports(f).filter { i ->
                i.startsWith("pk.wantuch.spacebook.data") || i.startsWith("pk.wantuch.spacebook.ui") || i.startsWith("pk.wantuch.spacebook.di") ||
                    i.startsWith("android.") || i.startsWith("androidx.") || i.startsWith("dagger.hilt") || i.startsWith("retrofit2") || i.startsWith("okhttp3")
            }.map { "${f.relativeTo(root).path.replace('\\', '/')}: $it" }
        }
        assertTrue("domain must not import ui, data, di or Android:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun dataAndDomainNeverImportTheScreens() {
        val bad = (kotlinFiles("data") + kotlinFiles("domain")).filter { f -> imports(f).any { it.startsWith("pk.wantuch.spacebook.ui") } }
            .map { it.relativeTo(root).path.replace('\\', '/') }
        assertTrue("data and domain must not import ui:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun noNewScreenReachesIntoTheDataLayer() {
        val allowed = File("src/test/resources/architecture/ui-imports-data.txt").readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val now = kotlinFiles("ui").filter { f -> imports(f).any { it.startsWith("pk.wantuch.spacebook.data.") } }
            .map { it.relativeTo(root).path.replace('\\', '/') }.toSet()
        val added = (now - allowed).sorted()
        assertTrue(
            "These screens import the data layer directly. Use a domain interface / use-case instead (docs/ARCHITECTURE.md):\n" + added.joinToString("\n"),
            added.isEmpty(),
        )
    }
}
