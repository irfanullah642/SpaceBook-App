package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.platform.ClassTests
import pk.wantuch.spacebook.domain.model.CtBook
import pk.wantuch.spacebook.domain.model.CtBookRef
import pk.wantuch.spacebook.domain.model.CtIndex
import pk.wantuch.spacebook.domain.model.CtItem

class ClassTestsTest {

    @Test
    fun pagingCalculatesCorrectPageCountAndRanges() {
        assertEquals(0, ClassTests.pages(0))
        assertEquals(1, ClassTests.pages(1))
        assertEquals(1, ClassTests.pages(4))
        assertEquals(1, ClassTests.pages(10))
        assertEquals(2, ClassTests.pages(11))
        assertEquals(10, ClassTests.pages(100))
        assertEquals(11, ClassTests.pages(105))

        assertEquals(1..4, ClassTests.pageNumbers(4, 0))
        assertEquals(1..10, ClassTests.pageNumbers(100, 0))
        assertEquals(11..20, ClassTests.pageNumbers(100, 1))
        assertEquals(91..100, ClassTests.pageNumbers(100, 9))
        assertEquals(21..25, ClassTests.pageNumbers(25, 2))
    }

    @Test
    fun defaultBookKeepsPreferredOrPicksFullest() {
        val books = listOf(
            CtBookRef(s = "bio", name = "Biology", n = 40),
            CtBookRef(s = "phy", name = "Physics", n = 100),
            CtBookRef(s = "chem", name = "Chemistry", n = 80)
        )
        // Preferred book is present -> keep it
        assertEquals("bio", ClassTests.defaultBook(books, "bio"))
        assertEquals("chem", ClassTests.defaultBook(books, "chem"))
        // Preferred book is missing or null -> pick fullest book (phy with n=100)
        assertEquals("phy", ClassTests.defaultBook(books, "math"))
        assertEquals("phy", ClassTests.defaultBook(books, null))
        // Empty books list
        assertEquals(null, ClassTests.defaultBook(emptyList(), "bio"))
    }

    @Test
    fun alternativesListAndOrder() {
        val book = CtBook(
            cls = 9,
            s = "phy",
            name = "Physics",
            qs = listOf("q1", "q2"),
            alt = mapOf(
                "q1" to listOf("q1_alt1", "q1_alt2", "q1_alt3"),
                "q2" to emptyList()
            ),
            items = mapOf(
                "q1" to CtItem(q = "What is speed?", a = 0),
                "q1_alt1" to CtItem(q = "What is velocity?", a = 1),
                "q1_alt2" to CtItem(q = "What is acceleration?", a = 2),
                "q1_alt3" to CtItem(q = "What is force?", a = 3),
                "q2" to CtItem(q = "Unit of mass?", a = 1)
            )
        )

        // ids for question 1 (1-based)
        assertEquals(listOf("q1", "q1_alt1", "q1_alt2", "q1_alt3"), ClassTests.ids(book, 1))
        // ids for question 2 (no alternatives)
        assertEquals(listOf("q2"), ClassTests.ids(book, 2))
        // invalid index
        assertEquals(emptyList<String>(), ClassTests.ids(book, 0))
        assertEquals(emptyList<String>(), ClassTests.ids(book, 3))

        // order always starts with 0 (the primary question), followed by shuffled alternatives
        val order = ClassTests.order(4)
        assertEquals(4, order.size)
        assertEquals(0, order[0])
        assertEquals(setOf(0, 1, 2, 3), order.toSet())
    }

    @Test
    fun answerKeyFormatting() {
        val book = CtBook(
            items = mapOf(
                "i1" to CtItem(a = 0), // A
                "i2" to CtItem(a = 1), // B
                "i3" to CtItem(a = 2), // C
                "i4" to CtItem(a = 3), // D
                "i5" to CtItem(a = 0)  // A
            )
        )
        val key = ClassTests.answerKey(book, listOf("i1", "i2", "i3", "i4", "i5"))
        assertEquals(listOf("1. A", "2. B", "3. C", "4. D", "5. A"), key)
    }

    @Test
    fun downloadIdsRespectFreeAndPaidLimits() {
        val qs = (1..150).map { "q$it" }
        val alt = mapOf(
            "q1" to listOf("q1_alt1", "q1_alt2"),
            "q2" to listOf("q2_alt1")
        )
        val book = CtBook(cls = 9, s = "phy", qs = qs, alt = alt)

        // Free plan: limited to at most ClassTests.FREE_DL MCQs, even if requested with all = true
        val freeDlAll = ClassTests.downloadIds(book, all = true, paid = false)
        assertEquals(ClassTests.FREE_DL, freeDlAll.size)
        assertEquals((1..ClassTests.FREE_DL).map { "q$it" }, freeDlAll)

        val freeDlPaper = ClassTests.downloadIds(book, all = false, paid = false)
        assertEquals(ClassTests.FREE_DL, freeDlPaper.size)
        assertEquals((1..ClassTests.FREE_DL).map { "q$it" }, freeDlPaper)

        // Paid plan, paper only: gets all 150 questions of the paper without capping
        val paidPaper = ClassTests.downloadIds(book, all = false, paid = true)
        assertEquals(150, paidPaper.size)
        assertEquals(qs, paidPaper)

        // Paid plan, paper + all alternatives: gets 150 questions + 3 alternatives = 153 MCQs
        val paidAll = ClassTests.downloadIds(book, all = true, paid = true)
        assertEquals(153, paidAll.size)
        assertTrue(paidAll.contains("q1_alt1"))
        assertTrue(paidAll.contains("q1_alt2"))
        assertTrue(paidAll.contains("q2_alt1"))
    }

    @Test
    fun answerTrackingAndRetake() {
        val k1 = ClassTests.key("phy", 1, "item1")
        val k2 = ClassTests.key("phy", 2, "item2")
        val k3 = ClassTests.key("chem", 1, "item3")

        assertEquals("k:phy:1:item1", k1)

        val answers = mutableMapOf(k1 to 0, k2 to 1, k3 to 2)

        // Answered for phy should be 2
        assertEquals(2, ClassTests.answered(answers.keys, "phy"))
        // Answered for chem should be 1
        assertEquals(1, ClassTests.answered(answers.keys, "chem"))
        // Answered for bio should be 0
        assertEquals(0, ClassTests.answered(answers.keys, "bio"))

        // Answering another alternative for question 1 shouldn't increase answered count
        val k1Alt = ClassTests.key("phy", 1, "item1_alt")
        answers[k1Alt] = 2
        assertEquals(2, ClassTests.answered(answers.keys, "phy"))

        // Retake keys for phy: only phy keys
        val retakePhy = ClassTests.retakeKeys(answers.keys, "phy")
        assertEquals(setOf(k1, k2, k1Alt), retakePhy.toSet())
        assertFalse(retakePhy.contains(k3))
    }

    @Test
    fun printableHtmlOutputStructure() {
        val book = CtBook(
            cls = 9,
            s = "phy",
            name = "Physics",
            qs = listOf("q1"),
            items = mapOf(
                "q1" to CtItem(
                    q = "What is the unit of force?",
                    o = listOf("Newton", "Joule", "Watt", "Pascal"),
                    a = 0,
                    t = "Dynamics"
                )
            )
        )
        val htmlFree = ClassTests.printableHtml(book, listOf("q1"), paid = false)
        assertTrue(htmlFree.contains("<!doctype html>"))
        assertTrue(htmlFree.contains("Class 9 · Physics · 1 MCQs"))
        assertTrue(htmlFree.contains("Free plan: up to ${ClassTests.FREE_DL} MCQs per download"))
        assertTrue(htmlFree.contains("What is the unit of force?"))
        assertTrue(htmlFree.contains("Newton"))
        assertTrue(htmlFree.contains("<h2>Answer key</h2>"))
        assertTrue(htmlFree.contains("<span>1. A</span>"))

        val htmlPaid = ClassTests.printableHtml(book, listOf("q1"), paid = true)
        assertFalse(htmlPaid.contains("Free plan"))
    }
}
