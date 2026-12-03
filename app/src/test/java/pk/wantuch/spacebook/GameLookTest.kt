package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.data.play.IdCache
import pk.wantuch.spacebook.domain.model.PrepPolicy
import pk.wantuch.spacebook.ui.prep.clearedLevels
import pk.wantuch.spacebook.ui.prep.subjectLook
import pk.wantuch.spacebook.ui.prep.worldLook
import java.io.File

/** The game look of the Prep and Learn maps (world cards, book covers, cleared levels) and the small file that makes the Prep path open fast. */
class GameLookTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val policy: PrepPolicy = json.decodeFromString(File("src/main/assets/prep/policy.json").readText())

    @Test fun every_test_of_the_policy_has_its_own_world_look() {
        val looks = policy.tests.map { worldLook(it.key) }
        assertEquals("each test its own colour", policy.tests.size, looks.map { it.top }.toSet().size)
        assertEquals("each test its own emblem", policy.tests.size, looks.map { it.emoji }.toSet().size)
        assertEquals("🚀", worldLook("unknown-test").emoji)
    }

    @Test fun a_subject_gets_its_book_cover_from_its_name() {
        assertEquals("📘", subjectLook("English").emoji)
        assertEquals("📕", subjectLook("Mathematics").emoji)
        assertEquals("📕", subjectLook("Maths").emoji)
        assertEquals("📗", subjectLook("General Science").emoji)
        assertEquals("📗", subjectLook("Biology + Chemistry").emoji)
        assertEquals("⚽", subjectLook("Physical Education").emoji)
        assertEquals("🎓", subjectLook("Pedagogy").emoji)
        assertEquals("🌍", subjectLook("Social Studies").emoji)
        assertEquals("🕌", subjectLook("Islamiyat").emoji)
        assertEquals("💻", subjectLook("IT / Computer Science").emoji)
        assertEquals("🧭", subjectLook("GK (Pakistan Studies + Islamiyat)").emoji)
        assertEquals("📕", subjectLook("Mathematics + Physics (/Statistics)").emoji)
        assertEquals("📚", subjectLook("Something else").emoji)
        assertNotEquals(subjectLook("English").color, subjectLook("Mathematics").color)
    }

    @Test fun every_subject_of_every_test_has_a_cover_that_is_not_the_fallback_except_a_few() {
        val names = policy.tests.flatMap { t -> t.steps.map { it.name.substringBefore(" · ") } }.toSet()
        val fallback = names.filter { subjectLook(it).emoji == "📚" }
        assertTrue("these fall back to the plain book: $fallback", fallback.size <= 3)
    }

    @Test fun cleared_levels_count_the_levels_before_the_current_one() {
        assertEquals(0, clearedLevels(0, 1, 12))
        assertEquals(3, clearedLevels(40, 4, 12))
        assertEquals(12, clearedLevels(100, 12, 12))
        assertEquals(11, clearedLevels(97, 12, 12))
        assertEquals(0, clearedLevels(0, 0, 12))
    }

    @Test fun the_id_file_round_trips_and_a_cut_file_is_not_trusted() {
        val m = linkedMapOf("cls1-eng" to listOf(1, 5, 9), "cls2-math" to listOf(40000, 3))
        assertEquals(m, IdCache.decode(IdCache.encode(m)))
        assertNull(IdCache.decode(IdCache.encode(m).removeSuffix("#end\n")))
        assertNull(IdCache.decode("cls1-eng\t1,x\n#end\n"))
        assertNull(IdCache.decode("#end\n"))
        assertNotNull(IdCache.decode("cls1-eng\t\n#end\n"))
    }

    @Test fun the_id_file_is_written_whole_and_read_back() {
        val dir = File(System.getProperty("java.io.tmpdir"), "sb_idcache_test").apply { mkdirs() }
        val f = File(dir, "prep_ids_1.txt")
        val m = mapOf("a" to listOf(3, 2, 1))
        IdCache.write(f, m)
        assertEquals(m, IdCache.read(f))
        assertNull(IdCache.read(File(dir, "missing.txt")))
        f.delete(); File(dir, "prep_ids_1.txt.tmp").delete()
    }
}
