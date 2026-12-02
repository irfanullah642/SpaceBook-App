package pk.wantuch.spacebook.domain.model

/**
 * The numbers the server may change without a new build (api/v2/app-config.php, app/Domain/Tuning/AppTuning.php). The app keeps its own
 * built-in numbers as the fallback, and clamps whatever comes, the same way the server does, so a bad answer can never break a screen.
 */
data class AppTuning(
    /** answers a day that pay XP (later ones still count for the goal and the totals) */
    val answerXpCap: Int = ANSWER_XP_CAP,
    /** the goal a new learner starts with, one of [goalChoices] */
    val defaultGoal: Int = GOAL_REGULAR,
    val goalChoices: List<Int> = GOAL_CHOICES,
    /** study reminders (notifications) in one day */
    val maxRemindersPerDay: Int = 1,
    /** parts of the app the server has switched on or off; a part it does not name keeps the app's own default */
    val features: Map<String, Boolean> = emptyMap(),
    val update: UpdateInfo = UpdateInfo(),
) {
    fun feature(name: String, default: Boolean = false): Boolean = features[name] ?: default

    companion object {
        /** Builds the tuning from raw (unchecked) values: every number clamped, only real goal choices, only well-formed feature names. */
        fun of(
            answerXpCap: Int?, defaultGoal: Int?, goalChoices: List<Int>?, maxRemindersPerDay: Int?,
            features: Map<String, Boolean>?, latestCode: Int?, minCode: Int?,
        ): AppTuning {
            val choices = (goalChoices ?: GOAL_CHOICES).filter { it in GOAL_CHOICES }.distinct().sorted().ifEmpty { GOAL_CHOICES }
            val goal = (defaultGoal ?: GOAL_REGULAR).let { if (it in choices) it else choices.first() }
            val names = Regex("^[a-zA-Z][a-zA-Z0-9]{0,23}$")
            return AppTuning(
                answerXpCap = (answerXpCap ?: ANSWER_XP_CAP).coerceIn(20, 500),
                defaultGoal = goal,
                goalChoices = choices,
                maxRemindersPerDay = (maxRemindersPerDay ?: 1).coerceIn(0, 3),
                features = features.orEmpty().filterKeys { names.matches(it) },
                update = UpdateInfo((latestCode ?: 0).coerceAtLeast(0), (minCode ?: 0).coerceAtLeast(0)),
            )
        }
    }
}

/** The version codes the server knows: the newest build, and the oldest one still supported (APK channel only; Google Play updates itself). */
data class UpdateInfo(val latestCode: Int = 0, val minCode: Int = 0) {
    enum class State { UP_TO_DATE, AVAILABLE, REQUIRED }

    /** [REQUIRED] when this build is older than the oldest supported one, [AVAILABLE] when a newer one exists. A code of 0 means "not set". */
    fun stateFor(versionCode: Int): State = when {
        minCode > 0 && versionCode < minCode -> State.REQUIRED
        latestCode > 0 && versionCode < latestCode -> State.AVAILABLE
        else -> State.UP_TO_DATE
    }
}
