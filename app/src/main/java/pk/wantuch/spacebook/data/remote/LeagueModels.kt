package pk.wantuch.spacebook.data.remote

import kotlinx.serialization.Serializable

/** api/v2/league.php: this week's group of the signed-in learner (server: app/Domain/League/League.php). Nicknames only, never a real name. */
@Serializable
data class LeagueDto(
    val ok: Boolean = false,
    val week: Int = 0,
    /** when the week ends, ISO 8601 with the time zone */
    val endsAt: String = "",
    val tier: Int = 0,
    val tierName: String = "",
    val rank: Int = 0,
    val size: Int = 0,
    /** the top this many move up next week (0: the group is too small for it yet) */
    val promoteTop: Int = 0,
    /** the bottom this many move down (0: not in a big enough group, or already in Bronze) */
    val demoteBottom: Int = 0,
    val members: List<LeagueMemberDto> = emptyList(),
)

@Serializable
data class LeagueMemberDto(val rank: Int = 0, val nickname: String = "", val xp: Int = 0, val me: Boolean = false)

fun LeagueDto.toDomain() = pk.wantuch.spacebook.domain.model.LeagueStanding(
    week, endsAt, tier, tierName, rank, size, promoteTop, demoteBottom,
    members.map { pk.wantuch.spacebook.domain.model.LeagueMember(it.rank, it.nickname, it.xp, it.me) },
)
