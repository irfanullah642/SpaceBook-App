package pk.wantuch.spacebook.ui.mascot

import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.ui.Routes

/** Which mascot screen a navigation route is, so every screen gets fitting lines without editing it. [webPage] is the page name of a web route. */
fun mascotScreenFor(route: String?, webPage: String = ""): MascotScreen = when {
    route == null -> MascotScreen.OTHER
    route == Routes.HOME || route == Routes.FEED || route == Routes.JOBS -> MascotScreen.HOME
    route == Routes.LEARN -> MascotScreen.LEARN
    route == Routes.PREP || route == Routes.PRACTICE -> MascotScreen.PREP
    route == Routes.TEST_PREP -> MascotScreen.PAPERS
    route == Routes.LIBRARY || route == Routes.SUBJECT || route == Routes.SEARCH -> MascotScreen.LIBRARY
    route == Routes.QUIZ || route == Routes.REELS -> MascotScreen.QUIZ
    route == Routes.LEAGUE -> MascotScreen.LEAGUE
    route == Routes.STREAK -> MascotScreen.STREAK
    route == Routes.OFFLINE -> MascotScreen.DOWNLOADS
    route == Routes.READER -> MascotScreen.READER
    route == Routes.SETTINGS -> MascotScreen.SETTINGS
    route == Routes.AUTH -> MascotScreen.LOGIN
    route == Routes.AUTH_SIGNUP -> MascotScreen.SIGNUP
    route == Routes.ONBOARDING -> MascotScreen.ONBOARDING
    route == Routes.WEB && webPage == "papers" -> MascotScreen.PAPERS
    route == Routes.WEB && (webPage.startsWith("tests-preps") || webPage == "test-prep") -> MascotScreen.PAPERS
    else -> MascotScreen.OTHER
}
