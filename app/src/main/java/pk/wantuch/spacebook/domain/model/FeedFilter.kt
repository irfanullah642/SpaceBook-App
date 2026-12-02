package pk.wantuch.spacebook.domain.model


/** Which posts the feed lists. */
enum class FeedFilter(val kind: String?, val mine: Boolean) {
    ALL(null, false), QUESTIONS("question", false), MINE(null, true)
}
