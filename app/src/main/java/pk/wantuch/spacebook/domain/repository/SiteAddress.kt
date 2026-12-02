package pk.wantuch.spacebook.domain.repository

/** Where the site is and who this phone is to it: the address every request and the WebView use, the device token and the visitor id. */
interface SiteAddress {
    /** the device token sent with every request (empty when nobody is signed in) */
    var token: String

    /** this install's random id (32 hex), sent as X-SB-Visitor: the server counts the free allowance of a person with no account by it */
    var visitor: String

    /** the host of the current address */
    val host: String

    /** Uses [raw] as the site's address (a developer's PC, typed in Settings); a blank one goes back to the default. @return false and keeps the current address when it is not usable. */
    fun override(raw: String): Boolean

    /** Would [override] accept [raw]? Changes nothing. */
    fun isUsable(raw: String): Boolean

    /** Absolute address of a file on the site, for the WebView and for images. */
    fun absolute(path: String): String
}
