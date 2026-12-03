package pk.wantuch.spacebook.domain.mascot

/** Every face "Spaco", the SpaceBook mascot, can make. The drawing is in ui/mascot/Spaco.kt; this is only the name of the face. */
enum class MascotFace { HAPPY, CHEER, SLEEPY, THINKING, SURPRISED, SAD, WINK, TALK, LOOK_LEFT, LOOK_RIGHT, LOOK_USER, BLINK, WAVE, WORRIED, DETERMINED, CONFUSED, GIGGLE, LOVE, YAWN, THUMBS, DROWSY }

/** The screen the learner is on, as far as the mascot cares. */
enum class MascotScreen { ONBOARDING, LOGIN, SIGNUP, HOME, LEARN, PREP, LIBRARY, QUIZ, QUIZ_RESULT, LEAGUE, STREAK, PAPERS, DOWNLOADS, READER, SETTINGS, ERROR, EMPTY, OTHER }

/** Something that just happened in the app; the mascot reacts with a face and sometimes a line. */
enum class MascotEvent { RIGHT_ANSWER, WRONG_ANSWER, STREAK_KEPT, GOAL_REACHED, LEVEL_UP, WENT_OFFLINE, BACK_ONLINE, DOWNLOAD_DONE, COMBO, LESSON_DONE, NODE_DONE, COMEBACK, STREAK_RISK, EXAM_NEAR }

/** What the mascot knows about the learner right now. Everything is optional: unknown means "do not mention it". */
data class MascotFacts(
    val screen: MascotScreen = MascotScreen.OTHER,
    val streak: Int = 0,
    /** answers still needed for today's goal; null = unknown */
    val goalLeft: Int? = null,
    val answeredToday: Int = 0,
    /** days to the learner's own exam date; null = none set */
    val examDaysLeft: Int? = null,
    val examName: String = "",
    val newUser: Boolean = false,
    val offline: Boolean = false,
    /** last quiz score in percent, only on the result screen */
    val scorePercent: Int? = null,
    val name: String = "",
)

/** One thing the mascot says, and the face it makes while saying it. */
data class MascotLine(val text: String, val face: MascotFace = MascotFace.TALK)
