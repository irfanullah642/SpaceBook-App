package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import pk.wantuch.spacebook.domain.model.CourseMcq
import pk.wantuch.spacebook.domain.model.PastPaper
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.domain.model.PastQuestion
import pk.wantuch.spacebook.domain.model.PoolMcq
import pk.wantuch.spacebook.platform.PrepText
import pk.wantuch.spacebook.domain.model.SentKey

/** The past-paper page's text helpers: the sentence key must equal the website's SBSentKey.key (keys taken from public/content/pastpapers/ur.json). */
class PastPrepTextTest {
    @Test fun sentenceKeysMatchTheWebsite() {
        assertEquals("x8hu38pzr9", SentKey.key("He is angry _____ me."))
        assertEquals("m75jgq7rg3", SentKey.key("I invited him _____ the dinner."))
        assertEquals("arun24uxxg", SentKey.key("3(2x - 5) + 2 = _____?"))
        assertEquals("fkec92b958", SentKey.key("Good study habits can help us to become ______ students."))
        assertEquals("28ja7q0qsix", SentKey.key("Miss Hina asked students to make a ______."))
        assertEquals("1yrtko9m06y", SentKey.key("We should make a ______ for studying."))
        assertEquals("", SentKey.key("؟ ۔"))
    }

    @Test fun mathsBecomesReadableUnicode() {
        assertEquals("If 2x/5 = 3, x = ______.", PrepText.flat("If \$\\frac{2x}{5} = 3\$, \$x\$ = ______."))
        assertEquals("4.5 × 10⁻⁸ kg", PrepText.flat("\$4.5 \\times 10^{-8}\\text{ kg}\$"))
        assertEquals("√(x² + 1)", PrepText.flat("\$\\sqrt{x^2 + 1}\$"))
        assertEquals("sec⁻¹(x)", PrepText.flat("\$\\sec^{-1}(x)\$"))
        assertEquals("A⃗", PrepText.flat("\\(\\vec A\\)"))
        assertEquals("Force is bold", PrepText.flat("**Force** is bold"))
    }

    @Test fun urduIsWhereArabicScriptLettersAreAtLeastTheEnglishOnes() {
        assertTrue(PastPapers.isUrdu("OIC \u06a9\u06cc \u0633\u0631\u0628\u0631\u0627\u06c1 \u06a9\u0627\u0646\u0641\u0631\u0646\u0633 \u06a9\u062a\u0646\u06d2 \u0633\u0627\u0644 \u0628\u0639\u062f \u0645\u0646\u0639\u0642\u062f \u06c1\u0648\u062a\u06cc \u06c1\u06d2\u061f"))
        assertFalse(PastPapers.isUrdu("What is the meaning of \u201c\u0642\u0631\u0627\u0621\u062a\u201d in English?"))
        assertFalse(PastPapers.isUrdu("How many Countries are members of OIC?"))
        // as on the website, any Arabic-script character counts (the Urdu question mark too)
        assertTrue(PastPapers.isUrdu("\u061f 12"))
        assertFalse(PastPapers.isUrdu("12 + 3"))
    }

    private fun paper() = PastPaper(
        id = "p", bank = (1..8).associate { "b$it" to CourseMcq(i = "b$it", c = 9, q = "Course $it") },
        pool = mapOf(
            "u1" to PoolMcq(q = "\u0627\u0631\u062f\u0648", lang = "ur", c = 9), "e1" to PoolMcq(q = "English one", lang = "en", c = 5),
            "e2" to PoolMcq(q = "English two", lang = "en"),
        ),
    )

    @Test fun pastTabShowsPoolFirstInThePapersLanguageThenStrongCourseMatches() {
        val q = PastQuestion(n = 1, q = "An English question?", m = listOf("b1", "b2", "zz"), w = 0.3, x = listOf("u1", "e1", "missing", "e2"))
        assertEquals(listOf("x:e1", "x:e2", "x:u1", "b1", "b2"), PastPapers.choices(q, paper(), false, 9) { true })
    }

    @Test fun pastTabDropsWeakCourseMatchesAndCapsAtTen() {
        val weak = PastQuestion(n = 1, q = "Q?", m = listOf("b1", "b2"), w = 0.1)
        assertEquals(emptyList<String>(), PastPapers.choices(weak, paper(), false, 9) { true })
        val many = PastQuestion(n = 2, q = "Q?", m = (1..8).map { "b$it" } + (1..8).map { "b$it" }, w = 0.5)
        assertEquals(10, PastPapers.choices(many, paper(), false, 9) { true }.size)
        // five or more pool items: no course questions at all
        val bigPool = paper().copy(pool = (1..6).associate { "p$it" to PoolMcq(q = "P$it", lang = "en") })
        val q = PastQuestion(n = 3, q = "Q?", m = listOf("b1"), w = 0.9, x = (1..6).map { "p$it" })
        assertEquals((1..6).map { "x:p$it" }, PastPapers.choices(q, bigPool, false, 9) { true })
    }

    @Test fun classWiseUsesThatClassOnlyAndNothingWhenTheMatchIsWeak() {
        val q = PastQuestion(n = 1, q = "Q?", c = mapOf("9" to listOf("k1", "k2", "gone")), cw = mapOf("9" to 0.4, "5" to 0.1), x = listOf("u1", "e1"))
        assertEquals(listOf("k1", "k2", "x:u1"), PastPapers.choices(q, paper(), true, 9) { it != "gone" })
        // class 5: the course match is weak, only the pool item from Class 5's book
        assertEquals(listOf("x:e1"), PastPapers.choices(q, paper(), true, 5) { true })
    }

    @Test fun urduLookupUsesExactTextWhenItHasUrduLetters() {
        val map = mapOf(SentKey.key("He is angry _____ me.") to "U1", "=What is the meaning of \u201c\u0642\u0631\u0627\u0621\u062a\u201d in English?" to "U2")
        assertEquals("U1", PastPapers.urduLookup("He is angry _____ me.", null, map))
        assertEquals("U2", PastPapers.urduLookup("  What is the meaning of \u201c\u0642\u0631\u0627\u0621\u062a\u201d in English?  ", null, map))
        // a different Urdu word in the same English frame must not take U2 (the hash key alone would)
        assertEquals("", PastPapers.urduLookup("What is the meaning of \u201c\u06a9\u062a\u0627\u0628\u201d in English?", null, map))
        assertEquals("given", PastPapers.urduLookup("He is angry _____ me.", "given", map))
        assertEquals("", PastPapers.urduLookup("\u06a9\u062a\u0627\u0628", null, map))
    }
}
