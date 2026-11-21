package pk.wantuch.spacebook.ui

/**
 * Parts of the app switched off for now (Irfan, 2026-11-20: Papers and Games come back later). Their code stays; an off part has no
 * header tab, Home shortcut, feed post, reader tab or route. The website pages inside the app get the same switches through
 * assets/sb-modules.js (a copy of the website's public/sb-modules.js). Set one to true to bring it back.
 */
object Features {
    const val PAPERS = false
    const val GAMES = false

    /** false for a part that is switched off, by the website's page name ("papers", "games"); true for every other part */
    fun on(key: String): Boolean = when (key) {
        "papers" -> PAPERS
        "games" -> GAMES
        else -> true
    }

    /** the same switches for the website's own pages (window.SB_FEATURES, read by sb-modules.js) */
    val js: String get() = "{papers:$PAPERS,games:$GAMES}"
}
