package pk.wantuch.spacebook.ui.web

/**
 * 2026-11-22: a WebView page scrolled (y = its scroll position, dy = the change). A native screen that shows a page under its own
 * head (Tests Preps > Word Bank) sets [listener] while it is on screen to slide its head away on the way down and back on the way up.
 */
object WebScrollSignal {
    @Volatile var listener: ((y: Int, dy: Int) -> Unit)? = null
}
