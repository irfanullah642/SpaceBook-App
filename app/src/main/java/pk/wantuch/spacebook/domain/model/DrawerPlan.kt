package pk.wantuch.spacebook.domain.model

/** Every row the side drawer can show. The order below is the order on screen. */
enum class DrawerKey(val label: String) {
    LIBRARY("Library"), STUDY_PLAN("Study plan"), JOBS("Jobs"),
    TESTS("Papers and tests"), PAPER_STUDIO("Paper Studio"), GAMES("Games"),
    SAVED("Saved"), DOWNLOADS("Downloads"), WORD_BANK("Word Bank"),
    GRAMMAR("Grammar stats"), MY_STATS("My stats"),
    ACCOUNT("My account"), PLANS("Plans"), SETTINGS("Settings"),
    REPORT("Report a problem"), CONTACT("Contact us"), ABOUT("About SpaceBook"), PRIVACY("Privacy policy"), TERMS("Terms of service"),
}

/**
 * The drawer's groups, in order (slimmed 2026-12-05: no Earn; Offline books live inside Downloads). The bottom tabs (Home, Learn, Prep, League, Ask AI) are never here, and a
 * row appears once only. Paper Studio and Games are behind feature switches.
 */
object DrawerPlan {
    class Group(val title: String, val keys: List<DrawerKey>)

    fun groups(paperStudio: Boolean, games: Boolean): List<Group> = listOf(
        Group("Study", listOf(DrawerKey.LIBRARY, DrawerKey.STUDY_PLAN, DrawerKey.JOBS)),
        Group("Practice", listOfNotNull(DrawerKey.TESTS, DrawerKey.PAPER_STUDIO.takeIf { paperStudio }, DrawerKey.GAMES.takeIf { games })),
        Group("My progress", listOf(DrawerKey.MY_STATS, DrawerKey.GRAMMAR, DrawerKey.WORD_BANK)),
        Group("My stuff", listOf(DrawerKey.SAVED, DrawerKey.DOWNLOADS)),
        Group("Account", listOf(DrawerKey.ACCOUNT, DrawerKey.PLANS, DrawerKey.SETTINGS)),
        Group("Help", listOf(DrawerKey.REPORT, DrawerKey.CONTACT, DrawerKey.ABOUT, DrawerKey.PRIVACY, DrawerKey.TERMS)),
    )
}
