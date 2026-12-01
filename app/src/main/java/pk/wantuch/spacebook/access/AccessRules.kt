package pk.wantuch.spacebook.access

import pk.wantuch.spacebook.data.remote.AccessDto
import pk.wantuch.spacebook.data.remote.EntitlementsDto
import pk.wantuch.spacebook.data.remote.PlanEntDto
import java.time.Instant

/**
 * What a person may open, decided by the one rule set of the server (api/lib/billing.php) and applied here and on the website (js/sb_access.js)
 * in the same way: Chapters 1 and 2 of every subject are free; later chapters need a class level pack (or the Full Prep Plan) that covers the class;
 * the free allowance of questions and the paper is counted by the server. tests/parity/access_contract.json holds the cases all three share.
 */
object AccessRules {
    /** A free account: Chapters 1 and 2 (index 0 and 1) of every subject (config spacebook.free_chapters, js/sb_access.js). */
    const val FREE_CHAPTERS = 2

    /** A demo user (no account): Chapter 1 only (config spacebook.demo_chapters). */
    const val DEMO_CHAPTERS = 1

    /** [owner]: the owner's pass is on (OwnerPass), everything is open. [freeChapters]: the server's number for this person. */
    fun canRead(access: AccessDto, cls: String, subject: String, chapterIdx: Int, owner: Boolean = false, freeChapters: Int = FREE_CHAPTERS): Boolean =
        owner || chapterIdx < freeChapters || access.readAll || cls in access.readClasses

    /** @param metric prep_q | plan_q | paper */
    fun unlimited(access: AccessDto, metric: String, cls: String = "", subject: String = "", owner: Boolean = false): Boolean = owner || when (metric) {
        "prep_q" -> access.prep   // the Test Prep Plan (or the Full Prep Plan); a class pack does not open the tests (2026-11-28)
        "plan_q" -> access.studyAll || (cls.isNotEmpty() && cls in access.planClasses)
        "paper" -> access.paperAll || (subject.isNotEmpty() && subject in access.paperSubjects)
        else -> false
    }

    /**
     * The access worked out again from the saved plans with this phone's clock, so an answer kept for offline use never outlives a plan's end date.
     * Only active plans that have not ended count; a suspended or ended plan opens nothing.
     */
    fun fromSubscriptions(dto: EntitlementsDto, nowMs: Long): AccessDto {
        val classes = sortedSetOf<String>(); val plan = sortedSetOf<String>()
        var prep = false
        var readAll = false; var studyAll = false; var paperAll = false
        if (dto.access.deviceBlocked) return dto.access // this phone is not one of the account's two devices
        for (s in dto.subscriptions) {
            val end = s.expiresAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: continue
            if (s.status != "active" || end <= nowMs) continue
            // what the plan opens: sent with each plan (read / study / paper = level | all | none; a level pack names its classes); the paper subjects of a
            // level pack come from the server when online
            val e = s.ent ?: PlanEntDto()
            when (e.read) { "all" -> readAll = true; "level" -> classes += e.classes }
            when (e.study) { "all" -> studyAll = true; "level" -> plan += e.classes }
            if (e.paper == "all") paperAll = true
            if (e.prep) prep = true
        }
        return AccessDto(classes.toList(), plan.toList(), dto.access.paperSubjects, prep, readAll, studyAll, paperAll, readAll && studyAll && paperAll && prep)
    }
}
