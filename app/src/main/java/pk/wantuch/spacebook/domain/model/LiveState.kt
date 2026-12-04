package pk.wantuch.spacebook.domain.model

/** Where a live game is (server: app/Domain/Live/Live.php). The server's clock decides; the phone only shows it. */
enum class LivePhase { WAITING, COUNTDOWN, QUESTION, REVEAL, DONE, EXPIRED;
    companion object { fun of(s: String) = entries.firstOrNull { it.name.equals(s, true) } ?: WAITING }
}

data class LivePlayer(val nickname: String, val bot: Boolean, val score: Int, val right: Int, val answered: Boolean, val me: Boolean, val rank: Int)

data class LiveQuestion(val q: String, val options: List<String>, val rtl: Boolean, val urdu: String, val subject: String)

data class LiveState(
    val code: String, val kind: String, val phase: LivePhase, val host: Boolean, val nQ: Int, val qMs: Int, val index: Int, val remainingMs: Int,
    val players: List<LivePlayer>, val question: LiveQuestion?, val myChoice: Int?, val answer: Int?, val explanation: String,
) {
    val me: LivePlayer? get() = players.firstOrNull { it.me }
    val isDuel get() = kind == "duel"
    /** the other player of a duel */
    val rival: LivePlayer? get() = players.firstOrNull { !it.me }
}
