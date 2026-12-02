package pk.wantuch.spacebook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import pk.wantuch.spacebook.domain.model.QuestionText
import pk.wantuch.spacebook.domain.model.SentKey
import pk.wantuch.spacebook.domain.model.cleanTab
import pk.wantuch.spacebook.domain.model.prettyClass
import pk.wantuch.spacebook.domain.model.splitTitle

/** Small pure rules that used to live in the data layer, now in the domain: no Android needed. */
class DomainHelpersTest {
    @Test fun aTabIsStoredAsTheWebsiteStoresIt() {
        assertEquals("Lessons", cleanTab("📖 Lessons"))
        assertEquals("Exercises 2_a-b", cleanTab("  Exercises 2_a-b!!  "))
        assertEquals(30, cleanTab("x".repeat(80)).length)
        assertEquals("", cleanTab("🎯🎯"))
    }

    @Test fun aQuestionLosesTheOptionsThatWereRepeatedInIt() {
        assertEquals("What is 2 + 2?", QuestionText.stem("What is 2 + 2? ○ 3 ○ 4"))
        assertEquals("No options here", QuestionText.stem("No options here"))
        assertEquals("", QuestionText.stem(null))
    }

    @Test fun aSentenceKeyIgnoresCaseSpacesAndPunctuationButNotWords() {
        assertEquals(SentKey.key("Hello, World!"), SentKey.key("hello   world"))
        assertNotEquals(SentKey.key("hello world"), SentKey.key("hello there"))
        assertEquals("", SentKey.key("   "))
        assertEquals("", SentKey.key(null))
    }

    @Test fun titlesAndClassNamesAreReadableWithoutAScreen() {
        assertEquals("Class 9", prettyClass("cls9"))
        val t = splitTitle("3 Fractions")
        assertEquals("3", t.number)
        assertEquals("Fractions", t.english)
        assertEquals("", t.local)
    }
}
