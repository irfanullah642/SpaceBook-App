package pk.wantuch.spacebook.domain.model


/** Everything the app remembers between launches that is not a database row. */
data class AppState(
    val device: DeviceDto? = null,
    val user: UserDto? = null,
    val installId: String = "",
    val baseUrlOverride: String = "",
    val classId: String = "",
    /** 0 = follow the system, 1 = light, 2 = dark */
    val themeMode: Int = 2,
    /** percent, 100 = normal */
    val fontScale: Int = 100,
    val coins: Int = 0,
    val entitlementsJson: String = "",
    /** how far this phone has read the server's change log (api/v2/sync.php?since=) */
    val syncCursor: Long = 0,
    /** the owner's switch for client sync, as the server last published it (flags.syncV2 in entitlements, api/lib/flags.php); the website follows the same value */
    val syncOn: Boolean = false,
    /** study-plan reminders as phone notifications (data/reminders); the student switches them on in Settings */
    val remindersOn: Boolean = false,
    /** Library tab: 0 = Government, 1 = Private */
    val libTab: Int = 0,
) {
    val signedIn get() = user != null && device != null
}
