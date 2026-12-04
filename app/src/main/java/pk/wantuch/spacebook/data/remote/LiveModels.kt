package pk.wantuch.spacebook.data.remote

import kotlinx.serialization.Serializable
import pk.wantuch.spacebook.domain.model.LivePhase
import pk.wantuch.spacebook.domain.model.LivePlayer
import pk.wantuch.spacebook.domain.model.LiveQuestion
import pk.wantuch.spacebook.domain.model.LiveState

/** api/v2/live.php: one action per call (duel, room, join, start, state, answer). Fields not needed by an action stay null. */
@Serializable
data class LiveBody(val action: String, val code: String? = null, val `class`: Int? = null, val n: Int? = null, val q: Int? = null, val choice: Int? = null, val subject: String? = null)

@Serializable
data class LivePlayerDto(val nickname: String = "", val bot: Boolean = false, val score: Int = 0, val right: Int = 0, val answered: Boolean = false, val me: Boolean = false, val rank: Int = 0)

@Serializable
data class LiveQuestionDto(val q: String = "", val options: List<String> = emptyList(), val rtl: Boolean = false, val urdu: String = "", val subject: String = "")

@Serializable
data class LiveDto(
    val ok: Boolean = false, val error: String? = null, val code: String = "", val kind: String = "", val status: String = "waiting", val host: Boolean = false,
    val nQ: Int = 0, val qMs: Int = 0, val index: Int = 0, val remainingMs: Int = 0, val players: List<LivePlayerDto> = emptyList(),
    val question: LiveQuestionDto? = null, val myChoice: Int? = null, val answer: Int? = null, val explanation: String = "", val explanationLocked: Boolean = false,
)

fun LiveDto.toDomain() = LiveState(
    code, kind, LivePhase.of(status), host, nQ, qMs, index, remainingMs,
    players.map { LivePlayer(it.nickname, it.bot, it.score, it.right, it.answered, it.me, it.rank) },
    question?.let { LiveQuestion(it.q, it.options, it.rtl, it.urdu, it.subject) }, myChoice, answer, explanation, explanationLocked,
)

@Serializable
data class CupRowDto(val rank: Int = 0, val nickname: String = "", val points: Int = 0, val right: Int = 0, val me: Boolean = false)

@Serializable
data class CupDto(
    val ok: Boolean = false, val error: String? = null, @kotlinx.serialization.SerialName("class") val classNo: Int = 0, val endsAt: String = "", val participants: Int = 0,
    val top: List<CupRowDto> = emptyList(), val played: Boolean = false, val code: String = "", val myRank: Int = 0, val myPoints: Int = 0,
)

@Serializable
data class TrophyDto(val week: Int = 0, @kotlinx.serialization.SerialName("class") val classNo: Int = 0, val rank: Int = 0, val points: Int = 0)

@Serializable
data class TrophiesDto(val ok: Boolean = false, val error: String? = null, val trophies: List<TrophyDto> = emptyList())

fun CupDto.toDomain() = pk.wantuch.spacebook.domain.model.CupInfo(
    classNo, endsAt, participants, top.map { pk.wantuch.spacebook.domain.model.CupRow(it.rank, it.nickname, it.points, it.right, it.me) }, played, code, myRank, myPoints,
)

@Serializable
data class LevelDto(val name: String = "", val questions: Int = 10, val seconds: Int = 15, val speedBonus: Int = 100)

@Serializable
data class PerksDto(val detail: Boolean = false, val subjectCups: Boolean = false, val tips: Boolean = false, val prep: Boolean = false, val plan: String = "free")

@Serializable
data class SubjectCupDto(
    val id: String = "", val name: String = "", val questions: Int = 0, val open: Boolean = false, val played: Boolean = false, val code: String = "",
    val participants: Int = 0, val myRank: Int = 0, val myPoints: Int = 0,
)

@Serializable
data class CupsDto(
    val ok: Boolean = false, val error: String? = null, @kotlinx.serialization.SerialName("class") val classNo: Int = 0, val level: LevelDto = LevelDto(), val perks: PerksDto = PerksDto(),
    @kotlinx.serialization.SerialName("class_cup") val classCup: CupDto = CupDto(), val subjects: List<SubjectCupDto> = emptyList(),
)

fun CupsDto.toDomain() = pk.wantuch.spacebook.domain.model.LeagueCups(
    classNo, pk.wantuch.spacebook.domain.model.LeagueLevel(level.name, level.questions, level.seconds, level.speedBonus),
    pk.wantuch.spacebook.domain.model.LeaguePerks(perks.detail, perks.subjectCups, perks.tips, perks.prep, perks.plan), classCup.toDomain(),
    subjects.map { pk.wantuch.spacebook.domain.model.SubjectCup(it.id, it.name, it.questions, it.open, it.played, it.code, it.participants, it.myRank, it.myPoints) },
)

@Serializable
data class PreviewQDto(val q: String = "", val options: List<String> = emptyList(), val answer: Int = 0, val rtl: Boolean = false, val urdu: String = "")

@Serializable
data class PreviewDto(val ok: Boolean = false, val error: String? = null, val questions: List<PreviewQDto> = emptyList())
