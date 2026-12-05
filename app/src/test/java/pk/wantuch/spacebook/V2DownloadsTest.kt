package pk.wantuch.spacebook

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import pk.wantuch.spacebook.data.downloads.PrivateFileStoreImpl
import pk.wantuch.spacebook.data.offline.FixedKeyProvider
import pk.wantuch.spacebook.data.offline.SiteVault
import pk.wantuch.spacebook.domain.model.DownloadRules
import pk.wantuch.spacebook.domain.model.DrawerKey
import pk.wantuch.spacebook.domain.model.DrawerPlan
import pk.wantuch.spacebook.domain.model.TestLink
import pk.wantuch.spacebook.domain.repository.PrivateFile
import pk.wantuch.spacebook.domain.repository.PrivateKind
import java.io.File

/** SpaceBook 2.0: the drawer's rows and order, the Tests deep-link scheme, and the private (never public) downloads. */
class V2DownloadsTest {
    @get:Rule val tmp = TemporaryFolder()

    // ---- drawer
    @Test fun drawerOrderIsTheApprovedMock() {
        val g = DrawerPlan.groups(paperStudio = true, games = true)
        assertEquals(listOf("Study", "Practice", "My progress", "My stuff", "Account", "Help"), g.map { it.title })
        assertEquals(listOf(DrawerKey.LIBRARY, DrawerKey.STUDY_PLAN, DrawerKey.JOBS), g[0].keys)
        assertEquals(listOf(DrawerKey.TESTS, DrawerKey.PAPER_STUDIO, DrawerKey.GAMES), g[1].keys)
        assertEquals(listOf(DrawerKey.MY_STATS, DrawerKey.GRAMMAR, DrawerKey.WORD_BANK), g[2].keys)
        assertEquals(listOf(DrawerKey.SAVED, DrawerKey.DOWNLOADS), g[3].keys)
        assertEquals("Plans", DrawerKey.PLANS.label)
    }

    @Test fun switchedOffPartsAreNotInTheDrawer() {
        val keys = DrawerPlan.groups(paperStudio = false, games = false).flatMap { it.keys }
        assertFalse(DrawerKey.GAMES in keys); assertFalse(DrawerKey.PAPER_STUDIO in keys)
        assertTrue(DrawerKey.DOWNLOADS in keys)
    }

    @Test fun noRowTwiceAndNoBottomTabInTheDrawer() {
        val keys = DrawerPlan.groups(true, true).flatMap { it.keys }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(DrawerKey.values().toSet(), keys.toSet())
        val bottom = setOf("home", "learn", "prep", "league", "ask ai")
        assertTrue(keys.none { it.label.lowercase() in bottom })
    }

    // ---- deep link
    @Test fun focusRouteHasTheTestSectionAndPaper() {
        assertEquals("test-focus/pst/REAL?paper=model-pst-2012", TestLink.route("pst", "REAL", "model-pst-2012"))
        assertEquals("test-focus/sst-gen/PRAC?paper=", TestLink.route("sst-gen", "PRAC"))
    }

    @Test fun focusRouteRefusesWhatTheSchemeDoesNotAllow() {
        assertNull(TestLink.route("pst", "CLASS"))            // only REAL and PRAC are sections of a focused paper
        assertNull(TestLink.route("PST", "REAL"))
        assertNull(TestLink.route("pst/../x", "REAL"))
        assertNull(TestLink.route("", "REAL"))
        assertNull(TestLink.route("pst", "REAL", "a b"))
    }

    @Test fun focusPaperIndexFindsThePaperOrTheNewest() {
        val ids = listOf("etea-pst-2025", "model-pst-2012", "nts-pst-2016")
        assertEquals(1, TestLink.paperIndex(ids, "model-pst-2012"))
        assertEquals(0, TestLink.paperIndex(ids, ""))
        assertEquals(0, TestLink.paperIndex(ids, "unknown"))
    }

    @Test fun everyPolicyPaperIdIsAllowedInTheRoute() {
        val policy = File("src/main/assets/prep/policy.json").readText()
        val ids = Regex("\"((?:model|nts|etea)-[a-z0-9-]+)\"").findAll(policy).map { it.groupValues[1] }.toSet()
        assertTrue(ids.size > 100)
        assertTrue(ids.filterNot { TestLink.valid("pst", "REAL", it) }.toString(), ids.all { TestLink.valid("pst", "REAL", it) })
    }

    // ---- file naming and listing rules
    @Test fun titlesAreCleanedForTheList() {
        assertEquals("PST Real Past Paper 2019", DownloadRules.cleanTitle("PST: Real/Past*Paper  2019.pdf"))
        assertEquals("SpaceBook paper", DownloadRules.cleanTitle("   .pdf "))
        assertEquals(120, DownloadRules.cleanTitle("a".repeat(300)).length)
    }

    @Test fun theSameTitleGivesTheSameIdAndIdsAreSafeFileNames() {
        val a = DownloadRules.idOf("PST Past Paper 2019", PrivateKind.PAPER)
        assertEquals(a, DownloadRules.idOf("PST Past Paper 2019.pdf", PrivateKind.PAPER))
        assertNotEquals(a, DownloadRules.idOf("PST Past Paper 2020", PrivateKind.PAPER))
        assertNotEquals(a, DownloadRules.idOf("PST Past Paper 2019", PrivateKind.CHAPTER))
        assertTrue(DownloadRules.validId(a))
        assertTrue(DownloadRules.validId(DownloadRules.idOf("اردو ٹیسٹ", PrivateKind.PAPER)))
        for (bad in listOf("", "../x", "a/b", "a.b", "A", "a b", "x".repeat(101))) assertFalse(bad, DownloadRules.validId(bad))
    }

    @Test fun listsAreNewestFirstAndSplitByKind() {
        val f = listOf(
            PrivateFile("a", "A", PrivateKind.PAPER, 10, 1), PrivateFile("b", "B", PrivateKind.CHAPTER, 20, 3), PrivateFile("c", "C", PrivateKind.PAPER, 30, 2),
        )
        assertEquals(listOf("b", "c", "a"), DownloadRules.ordered(f).map { it.id })
        assertEquals(listOf("c", "a"), DownloadRules.papers(f).map { it.id })
        assertEquals(listOf("b"), DownloadRules.chapters(f).map { it.id })
        assertEquals(60L, DownloadRules.totalBytes(f))
    }

    @Test fun sizesReadNaturally() {
        assertEquals("999 B", DownloadRules.sizeText(999)); assertEquals("850 KB", DownloadRules.sizeText(850_000))
        assertEquals("1.2 MB", DownloadRules.sizeText(1_200_000)); assertEquals("18 MB", DownloadRules.sizeText(18_000_000))
    }

    // ---- the private store (encrypted, nothing public)
    private fun store() = PrivateFileStoreImpl(tmp.newFolder("files"), tmp.newFolder("view"), SiteVault(FixedKeyProvider(ByteArray(32) { (it * 5).toByte() })))
    private val pdf = "%PDF-1.4 a paper with a secret question".toByteArray() + ByteArray(5000) { it.toByte() }

    @Test fun savedFilesAreEncryptedOnDiskAndComeBackIdentical() {
        val s = store()
        val saved = s.save("PST Past Paper 2019", PrivateKind.PAPER, pdf)
        val raw = File(tmp.root, "files/${saved.id}.sbv").readBytes()
        assertFalse("stored as plain text", String(raw, Charsets.ISO_8859_1).contains("%PDF"))
        assertArrayEquals(pdf, s.openTemp(saved.id)!!.readBytes())
        assertEquals(listOf(saved.id), s.list().map { it.id })
        assertEquals(pdf.size.toLong(), s.list().single().bytes)
    }

    @Test fun savingTheSameTitleReplacesAndDeleteRemoves() {
        val s = store()
        s.save("Paper", PrivateKind.PAPER, pdf); val second = s.save("Paper", PrivateKind.PAPER, pdf.copyOf(100))
        assertEquals(1, s.list().size); assertEquals(100L, s.list().single().bytes)
        s.delete(second.id)
        assertTrue(s.list().isEmpty()); assertNull(s.openTemp(second.id))
    }

    @Test fun anIdThatIsNotOurOwnIsNeverOpenedOrDeleted() {
        val s = store()
        val outside = tmp.newFile("secret.sbv")
        assertNull(s.openTemp("../secret")); s.delete("../secret"); assertTrue(outside.exists())
    }

    @Test fun theViewerCopyIsClearedAndDeleteAllEmptiesTheStore() {
        val s = store()
        val a = s.save("One", PrivateKind.PAPER, pdf); s.save("Two", PrivateKind.CHAPTER, pdf)
        val t = s.openTemp(a.id)!!; assertTrue(t.exists())
        s.clearTemp(); assertFalse(t.exists())
        s.deleteAll(); assertTrue(s.list().isEmpty())
    }

    @Test fun aFileFromAnotherPhoneKeyCannotBeRead() {
        val dir = tmp.newFolder("shared"); val view = tmp.newFolder("v2")
        val saved = PrivateFileStoreImpl(dir, view, SiteVault(FixedKeyProvider(ByteArray(32) { 1 }))).save("Paper", PrivateKind.PAPER, pdf)
        assertNull(PrivateFileStoreImpl(dir, view, SiteVault(FixedKeyProvider(ByteArray(32) { 2 }))).openTemp(saved.id))
    }
}
