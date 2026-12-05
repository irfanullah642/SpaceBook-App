package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.ChapterFetch
import pk.wantuch.spacebook.domain.model.Net
import pk.wantuch.spacebook.domain.model.ReaderFetch

/** When a chapter is fetched by itself, when the next one is prepared, when a class is prepared, and what happens on errors. */
class ChapterFetchTest {
    private fun d(missing: Long?, net: Net = Net.WIFI, running: Boolean = false, failed: Boolean = false, tries: Int = 0, ok: Boolean = false, mobileOk: Boolean = false) =
        ChapterFetch.readerDecision(missing, net, running, failed, tries, ok, mobileOk)

    @Test fun unknownSizeIsStillChecking() = assertEquals(ReaderFetch.Checking, d(null))
    @Test fun storedChapterOpens() { assertEquals(ReaderFetch.Open, d(0)); assertEquals(ReaderFetch.Open, d(0, Net.OFFLINE)) }
    @Test fun missingChapterOnWifiFetchesByItself() = assertEquals(ReaderFetch.Fetch, d(800_000))
    @Test fun runningDownloadShowsProgressNotAnotherStart() = assertEquals(ReaderFetch.Fetching, d(800_000, running = true))
    @Test fun smallChapterOnMobileDataFetchesWithoutAsking() = assertEquals(ReaderFetch.Fetch, d(2_000_000, Net.MOBILE))
    @Test fun bigDownloadOnMobileDataAsksFirst() = assertEquals(ReaderFetch.AskMobile, d(40_000_000, Net.MOBILE))
    @Test fun mobileYesStartsIt() = assertEquals(ReaderFetch.Fetch, d(40_000_000, Net.MOBILE, mobileOk = true))
    @Test fun bigDownloadOnWifiNeverAsks() = assertEquals(ReaderFetch.Fetch, d(400_000_000, Net.WIFI))
    @Test fun offlineSaysSoAndDoesNotStart() = assertEquals(ReaderFetch.Offline, d(800_000, Net.OFFLINE))
    @Test fun failedDownloadOffersTryAgain() = assertEquals(ReaderFetch.Failed, d(800_000, failed = true))
    @Test fun repeatedTriesStopTheAutomaticLoop() { assertEquals(ReaderFetch.Fetch, d(800_000, tries = 2)); assertEquals(ReaderFetch.Failed, d(800_000, tries = ChapterFetch.MAX_TRIES)) }
    @Test fun justFinishedIsNotStartedTwice() = assertEquals(ReaderFetch.Fetching, d(800_000, ok = true))
    @Test fun failureWinsOverOffline() = assertEquals(ReaderFetch.Failed, d(800_000, Net.OFFLINE, failed = true))
    @Test fun panelShowsForEveryWaitingState() {
        listOf(ReaderFetch.Fetching, ReaderFetch.Fetch, ReaderFetch.AskMobile, ReaderFetch.Offline, ReaderFetch.Failed).forEach { assertTrue(ChapterFetch.showsPanel(it)) }
        listOf(ReaderFetch.Open, ReaderFetch.Checking).forEach { assertFalse(ChapterFetch.showsPanel(it)) }
    }

    // ---- the next chapter while reading
    @Test fun nextChapterPreparedOnWifi() = assertTrue(ChapterFetch.prefetchNext(5_000_000, Net.WIFI, hasNext = true, autoOn = true))
    @Test fun nextChapterOnMobileOnlyWhenSmall() {
        assertTrue(ChapterFetch.prefetchNext(1_000_000, Net.MOBILE, true, true))
        assertFalse(ChapterFetch.prefetchNext(5_000_000, Net.MOBILE, true, true))
    }
    @Test fun nextChapterNotWhenOfflineThereOrOptedOut() {
        assertFalse(ChapterFetch.prefetchNext(1_000, Net.OFFLINE, true, true))
        assertFalse(ChapterFetch.prefetchNext(0, Net.WIFI, true, true))
        assertFalse(ChapterFetch.prefetchNext(null, Net.WIFI, true, true))
        assertFalse(ChapterFetch.prefetchNext(1_000, Net.WIFI, false, true))
        assertFalse(ChapterFetch.prefetchNext(1_000, Net.WIFI, true, false))
    }

    // ---- the learner's class in the background
    @Test fun classPreparedWhenThereIsRoomToSpare() = assertTrue(ChapterFetch.classPrefetchFits(true, "cls9", 200_000_000, 1_000_000_000))
    @Test fun classNotPreparedWhenItWouldFillThePhone() = assertFalse(ChapterFetch.classPrefetchFits(true, "cls9", 200_000_000, 400_000_000))
    @Test fun classNotPreparedWhenOptedOutOrNoClassOrNothingMissing() {
        assertFalse(ChapterFetch.classPrefetchFits(false, "cls9", 1, 9_000_000_000))
        assertFalse(ChapterFetch.classPrefetchFits(true, " ", 1, 9_000_000_000))
        assertFalse(ChapterFetch.classPrefetchFits(true, "cls9", 0, 9_000_000_000))
    }

    // ---- which chapter of the book a page call means
    @Test fun chapterNumberFromTheCalls() {
        assertEquals(4, ChapterFetch.bookChapterOf("selectSubjectChapter('urdu', 4, 'cls9')", 0))
        assertEquals(3, ChapterFetch.bookChapterOf("selectMathChapter(3)", 0))
        assertEquals(7, ChapterFetch.bookChapterOf("", 7))
    }
}
