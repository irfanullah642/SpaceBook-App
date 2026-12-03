package pk.wantuch.spacebook.ui.onboarding

import pk.wantuch.spacebook.domain.mascot.MascotFace

/** What the picture on an onboarding screen shows (drawn in OnboardingScreen.kt, as in the approved design docs/design/mascot-onboarding.html). */
enum class OnbArt { WELCOME, PREP, PAPERS, BOOKS, HABIT, LEAGUE, WORDS, START }

/** One onboarding screen: one idea, a title, a short sentence, the mascot's face and the button text. No prices, no payments, no claim of any board. */
data class OnbPage(val art: OnbArt, val face: MascotFace, val title: String, val text: String, val button: String)

/** The tour, in order. The last page is the call to action (Create account / I already have an account). */
val onboardingPages: List<OnbPage> = listOf(
    OnbPage(OnbArt.WELCOME, MascotFace.WAVE, "Assalam o Alaikum!\nI am Spaco", "Your study buddy for classes 1 to 12. Let me show you around. It takes 30 seconds.", "Let's go"),
    OnbPage(OnbArt.PREP, MascotFace.LOOK_RIGHT, "Prepare for your test", "Step-by-step paths for the tests you are aiming at. Pick one and follow the path.", "Next"),
    OnbPage(OnbArt.PAPERS, MascotFace.SURPRISED, "Real papers and ours", "Practise on both. We always tell you which is which.", "Next"),
    OnbPage(OnbArt.BOOKS, MascotFace.CHEER, "Books for every class", "Study material and books for classes 1 to 12, and they work offline once downloaded.", "Next"),
    OnbPage(OnbArt.HABIT, MascotFace.SURPRISED, "Small steps, big habit", "Quick quizzes earn XP. Keep your streak and reach your daily goal.", "Next"),
    OnbPage(OnbArt.LEAGUE, MascotFace.CHEER, "Leagues and competitions", "Collect XP each week and climb the league. Friendly competition, no chat, no strangers.", "Next"),
    OnbPage(OnbArt.WORDS, MascotFace.THINKING, "Learn new words", "See a word, hear it, use it. A few new words every day, in English and Urdu.", "Next"),
    OnbPage(OnbArt.START, MascotFace.CHEER, "Ready to start?", "Create a free account to save your progress, or log in if you already have one.", "Create account"),
)

/** the labels that keep real past papers and SpaceBook's own sets apart (also used by the papers card) */
const val LABEL_PAST_PAPER = "Past paper"
const val LABEL_MADE_BY_SPACEBOOK = "Made by SpaceBook"
const val LABEL_LOGIN = "I already have an account"
