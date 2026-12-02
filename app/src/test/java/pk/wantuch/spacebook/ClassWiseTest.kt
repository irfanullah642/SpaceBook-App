package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.platform.ClassTests
import pk.wantuch.spacebook.domain.model.CtBook
import pk.wantuch.spacebook.domain.model.CtClassFile
import pk.wantuch.spacebook.domain.model.CtItem
import pk.wantuch.spacebook.domain.model.CwClass
import pk.wantuch.spacebook.domain.model.CwFile
import java.io.File

/** The Class wise Test (one paper per class, fitted to the test): sizes, change limits, slots, answers, downloads, and the bundled data. */
class ClassWiseTest {
    private fun item(a: Int) = CtItem(q = "Question $a?", o = listOf("w", "x", "y", "z"), a = a)
    private val books = mapOf(
        "cls3-eng" to CtBook(cls = 3, s = "cls3-eng", items = mapOf("e1" to item(0), "e2" to item(1), "e3" to item(2))),
        "cls3-math" to CtBook(cls = 3, s = "cls3-math", items = mapOf("m1" to item(3), "m2" to item(0))),
    )
    private val c3 = CwClass(b = listOf("cls3-eng", "cls3-math"), target = 300, ch = 2, n = 2, sl = listOf("0:e1|1:m2|0:e3|0:e2", "1:m1"))

    @Test fun sizesAndChangesFollowTheClass() {
        assertEquals(100, ClassTests.cwTarget(1)); assertEquals(1200, ClassTests.cwTarget(12))
        assertEquals(0, ClassTests.cwChanges(1)); assertEquals(1, ClassTests.cwChanges(2)); assertEquals(11, ClassTests.cwChanges(12))
    }

    @Test fun aSlotNeverOffersMoreThanItsChanges() {
        assertEquals(listOf("0:e1", "1:m2", "0:e3"), ClassTests.cwSlot(c3, 1))   // the question + 2 changes, the 4th entry is cut
        assertEquals(listOf("1:m1"), ClassTests.cwSlot(c3, 2))
        assertTrue(ClassTests.cwSlot(c3, 3).isEmpty())
    }

    @Test fun refsResolveToTheirBook() {
        val r = ClassTests.cwResolve(c3, books, "1:m2")!!
        assertEquals("cls3-math", r.s); assertEquals("m2", r.id); assertEquals(0, r.item.a)
        assertNull(ClassTests.cwResolve(c3, books, "5:m2"))
        assertNull(ClassTests.cwResolve(c3, books, "0:nope"))
    }

    @Test fun answersAndRetakeStayInTheirClass() {
        val r = ClassTests.cwResolve(c3, books, "0:e1")!!
        assertEquals("w:3:1:cls3-eng/e1", ClassTests.cwKey(3, 1, r))
        val keys = listOf("w:3:1:cls3-eng/e1", "w:3:1:cls3-math/m2", "w:3:2:cls3-math/m1", "w:4:1:cls4-eng/x", "k:cls3-eng:1:e1")
        assertEquals(2, ClassTests.cwAnswered(keys, 3))
        assertEquals(listOf("w:3:1:cls3-eng/e1", "w:3:1:cls3-math/m2", "w:3:2:cls3-math/m1"), ClassTests.cwRetakeKeys(keys, 3))
    }

    @Test fun downloadsFollowThePlan() {
        assertEquals(listOf("0:e1", "1:m1"), ClassTests.cwDownloadRefs(c3, all = true, paid = false))
        assertEquals(listOf("0:e1", "1:m1", "1:m2", "0:e3"), ClassTests.cwDownloadRefs(c3, all = true, paid = true))
        val big = CwClass(b = listOf("cls3-eng"), target = 300, ch = 2, n = 150, sl = List(150) { "0:e1" })
        assertEquals(ClassTests.FREE_DL, ClassTests.cwDownloadRefs(big, all = false, paid = false).size)
        assertEquals(150, ClassTests.cwDownloadRefs(big, all = false, paid = true).size)
        val html = ClassTests.cwPrintableHtml(3, "PST", listOf(item(1), item(2)), paid = false)
        assertTrue(html.contains("1. B") && html.contains("2. C") && html.contains("Free plan"))
    }

    /** every bundled test: no class larger than N x 100, no slot with more than N-1 changes, every ref found in that class's books */
    @Test fun bundledDataIsConsistent() {
        val assets = File("src/main/assets")
        val dir = File(assets, "classwise")
        if (!dir.isDirectory) return
        val json = Json { ignoreUnknownKeys = true }
        val classFiles = (1..12).associateWith { json.decodeFromString<CtClassFile>(File(assets, "classtests/cls$it.json").readText()).books }
        val tests = dir.listFiles { f -> f.name.endsWith(".json") && f.name != "index.json" }!!
        assertTrue(tests.size >= 27)
        for (f in tests) {
            val t = json.decodeFromString<CwFile>(f.readText())
            for ((k, c) in t.classes) {
                val cls = k.toInt()
                assertEquals(f.name, 100 * cls, c.target)
                assertEquals(f.name, cls - 1, c.ch)
                assertTrue(f.name, c.n <= c.target && c.n == c.sl.size)
                val seen = HashSet<String>()
                for (n in 1..c.n) {
                    val raw = c.sl[n - 1].split('|')
                    assertTrue("${f.name} class $cls q$n", raw.size <= cls)
                    for (ref in raw) {
                        assertTrue("${f.name} $cls $ref", ClassTests.cwResolve(c, classFiles.getValue(cls), ref) != null)
                        assertTrue("${f.name} $cls duplicate $ref", seen.add(ref))
                    }
                }
            }
        }
    }
}
