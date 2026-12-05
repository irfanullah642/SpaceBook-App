package pk.wantuch.spacebook.domain.model

/** What kind of connection the phone has right now. */
enum class Net { OFFLINE, WIFI, MOBILE }

/** What the reader should do about a chapter that may not be on the phone yet. */
enum class ReaderFetch {
    /** the book list is still being checked: a short spinner, no panel */
    Checking,
    /** everything is on the phone: open it */
    Open,
    /** a download is running (or about to start by itself): show the friendly loading panel with progress */
    Fetching,
    /** start the download now (the reader does it by itself, the learner taps nothing) */
    Fetch,
    /** mobile data and a big download: ask first and show the size */
    AskMobile,
    /** no connection: say so plainly; it starts by itself when the connection is back */
    Offline,
    /** it did not work: say so and offer Try again */
    Failed,
}

/**
 * The pure rules of "this chapter is not stored yet" (kept apart from Android so they are unit-tested):
 * when a chapter is fetched by itself, when the next one is prepared early, when a whole class is prepared on Wi-Fi.
 * Who may READ what (free chapters, plans) is not decided here: the page still does that after the files are on the phone.
 */
object ChapterFetch {
    /** on mobile data a download above this is asked about first (a chapter is normally well below it) */
    const val MOBILE_AUTO_LIMIT = 6_000_000L

    /** the next chapter is prepared early on mobile data only when it is this small */
    const val MOBILE_PREFETCH_LIMIT = 1_500_000L

    /** the automatic tries per chapter on one screen before the learner is asked to tap Try again */
    const val MAX_TRIES = 3

    /** a whole class is prepared only if this much free space stays on the phone afterwards */
    const val STORAGE_RESERVE = 300_000_000L

    /**
     * @param missingBytes bytes the chapter still needs (null = not known yet, 0 or less = it is all here)
     * @param running a download for this book is in progress
     * @param failedNow the last download of this book ended with files that could not be fetched
     * @param tries how many downloads this screen already started for this chapter
     * @param mobileAllowed the learner said yes to using mobile data for this chapter
     */
    fun readerDecision(missingBytes: Long?, net: Net, running: Boolean, failedNow: Boolean, tries: Int, finishedOk: Boolean, mobileAllowed: Boolean): ReaderFetch = when {
        missingBytes == null -> ReaderFetch.Checking
        missingBytes <= 0 -> ReaderFetch.Open
        running -> ReaderFetch.Fetching
        failedNow || tries >= MAX_TRIES -> ReaderFetch.Failed
        net == Net.OFFLINE -> ReaderFetch.Offline
        net == Net.MOBILE && missingBytes > MOBILE_AUTO_LIMIT && !mobileAllowed -> ReaderFetch.AskMobile
        finishedOk -> ReaderFetch.Fetching       // it just finished; the screen is counting again, so do not start it twice
        else -> ReaderFetch.Fetch
    }

    /** true when the panel (not the spinner or the book) is what should be on screen */
    fun showsPanel(d: ReaderFetch) = d == ReaderFetch.Fetching || d == ReaderFetch.Fetch || d == ReaderFetch.AskMobile || d == ReaderFetch.Offline || d == ReaderFetch.Failed

    /** Prepare the next chapter while the learner reads this one? Wi-Fi: yes; mobile data: only a small one; offline or already there: no. */
    fun prefetchNext(nextMissingBytes: Long?, net: Net, hasNext: Boolean, autoOn: Boolean): Boolean {
        if (!autoOn || !hasNext || nextMissingBytes == null || nextMissingBytes <= 0) return false
        return when (net) {
            Net.OFFLINE -> false
            Net.WIFI -> true
            Net.MOBILE -> nextMissingBytes <= MOBILE_PREFETCH_LIMIT
        }
    }

    /** Prepare a whole class in the background? Needs the opt-out on, a class chosen, something missing, and free space to spare. */
    fun classPrefetchFits(autoOn: Boolean, classId: String, missingBytes: Long, freeBytes: Long): Boolean =
        autoOn && classId.isNotBlank() && missingBytes > 0 && freeBytes - missingBytes >= STORAGE_RESERVE

    /** the chapter's place in its book from the page's call ("selectSubjectChapter('urdu', 4, 'cls9')", "selectMathChapter(3)"); [fallback] when the call names none */
    fun bookChapterOf(call: String, fallback: Int): Int =
        (Regex("""selectSubjectChapter\(\s*'[^']*'\s*,\s*(\d+)""").find(call) ?: Regex("""selectMathChapter\(\s*(\d+)""").find(call))
            ?.groupValues?.get(1)?.toIntOrNull() ?: fallback

    /** "6 MB" style text for the mobile-data question */
    fun sizeText(bytes: Long): String = DownloadRules.sizeText(bytes)
}
