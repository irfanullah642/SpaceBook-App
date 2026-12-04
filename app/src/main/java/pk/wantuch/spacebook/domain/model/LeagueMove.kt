package pk.wantuch.spacebook.domain.model

/** How the learner's place in the league group changed between two looks: places gained, and who was passed or passed me. Nicknames only. */
data class LeagueMove(val places: Int, val passed: List<String>, val passedBy: List<String>) {
    val any get() = places != 0 || passed.isNotEmpty() || passedBy.isNotEmpty()

    companion object {
        /** [before]: the nicknames of the group in rank order at the earlier look (week [beforeWeek]); null when the weeks differ or [me] was not in it */
        fun between(before: List<String>, beforeWeek: Int, now: LeagueStanding): LeagueMove? {
            val me = now.members.firstOrNull { it.me }?.nickname ?: return null
            val oldMe = before.indexOf(me)
            if (beforeWeek != now.week || oldMe < 0) return null
            val order = now.members.sortedBy { it.rank }.map { it.nickname }
            val newMe = order.indexOf(me)
            val common = before.filter { it in order && it != me }
            val passed = common.filter { before.indexOf(it) < oldMe && order.indexOf(it) > newMe }
            val passedBy = common.filter { before.indexOf(it) > oldMe && order.indexOf(it) < newMe }
            return LeagueMove(oldMe - newMe, passed, passedBy)
        }
    }
}
