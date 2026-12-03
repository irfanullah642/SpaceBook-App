package pk.wantuch.spacebook.domain.mascot

/** One thing Spaco explains: [target] is the id a control registers with `Modifier.mascotTarget(id)`. Each step is shown once per learner. */
data class GuideStep(val id: String, val screen: MascotScreen, val target: String, val text: String)

/**
 * The floating guide: when a screen opens, Spaco flies to a control the learner has not been shown yet, explains it in one short sentence
 * and goes on to the next (at most [MAX_STEPS] per visit). Which steps exist is data here; the flight and the outline are in ui/mascot.
 * Kind, child-safe wording, no prices, at most [MascotSpeech.MAX_WORDS] words. To explain another control: register it with
 * `Modifier.mascotTarget("id")`, then add a [GuideStep] below (the test checks the wording).
 */
object MascotGuide {
    const val MAX_STEPS = 3

    val steps: List<GuideStep> = listOf(
        GuideStep("home.menu", MascotScreen.HOME, "menu", "Open the menu for more."),
        GuideStep("home.prep", MascotScreen.HOME, "tab.prep", "Prep is where your tests live."),
        GuideStep("home.ask", MascotScreen.HOME, "tab.ask", "Ask me any question here."),
        GuideStep("learn.prep", MascotScreen.LEARN, "tab.prep", "Ready for a test? Go to Prep."),
        GuideStep("prep.league", MascotScreen.PREP, "tab.league", "Earn XP and climb the league."),
        GuideStep("league.ask", MascotScreen.LEAGUE, "tab.ask", "Stuck? Ask me anything."),
    )

    /** the steps of [screen] this learner has not seen ([seen] = ids), at most [MAX_STEPS] */
    fun next(screen: MascotScreen, seen: Set<String>): List<GuideStep> = steps.filter { it.screen == screen && it.id !in seen }.take(MAX_STEPS)
}
