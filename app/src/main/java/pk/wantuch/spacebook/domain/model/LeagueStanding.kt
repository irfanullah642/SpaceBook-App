package pk.wantuch.spacebook.domain.model

/** This week's league group of the signed-in learner (server: app/Domain/League/League.php). Nicknames only, never a real name. */
data class LeagueStanding(
    val week: Int,
    /** when the week ends, ISO 8601 with the time zone */
    val endsAt: String,
    val tier: Int,
    val tierName: String,
    val rank: Int,
    val size: Int,
    /** the top this many move up next week (0: the group is too small for it yet) */
    val promoteTop: Int,
    /** the bottom this many move down (0: not in a big enough group, or already in Bronze) */
    val demoteBottom: Int,
    val members: List<LeagueMember>,
)

data class LeagueMember(val rank: Int, val nickname: String, val xp: Int, val me: Boolean)
