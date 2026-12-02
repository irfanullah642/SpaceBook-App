package pk.wantuch.spacebook.domain.model

/** What the paid plans open (api/lib/billing.php sb_access). Chapters 1 and 2 are always open: see AccessRules. */
data class Access(
    val readClasses: List<String> = emptyList(),
    val planClasses: List<String> = emptyList(),
    val paperSubjects: List<String> = emptyList(),
    val prep: Boolean = false,
    /** the Ultimate plan (or any plan that opens everything): every chapter / Study Plan / paper */
    val readAll: Boolean = false,
    val studyAll: Boolean = false,
    val paperAll: Boolean = false,
    val all: Boolean = false,
    /** this phone is not one of the account's devices (one PC + one mobile): the paid plan does not work here */
    val deviceBlocked: Boolean = false,
)

/** What one plan opens: read / study / paper = class | level | subjects | all | none; [classes] are those of a level pack; prep = all Tests Preps. */
data class PlanEntitlement(
    val read: String = "none",
    val study: String = "none",
    val paper: String = "none",
    val prep: Boolean = false,
    val classes: List<String> = emptyList(),
)

data class FreeUse(val limit: Int = 0, val used: Int = 0)

/**
 * The free allowance of this person. Demo user (no account): Chapter 1 of every subject, 10 test MCQs; free account: Chapters 1 and 2, 50 test
 * MCQs. The defaults are the demo numbers.
 */
data class FreeAllowance(
    val chapters: Int = 1,
    val tier: String = "demo",
    val prepQ: FreeUse = FreeUse(10, 0),
    val planQ: FreeUse = FreeUse(10, 0),
    val paper: FreeUse = FreeUse(1, 0),
)

/** One plan of the signed-in person. Times are ISO 8601 UTC; status is active | expired | suspended as the server saw it. */
data class Subscription(
    val id: Int = 0,
    val planType: String = "",
    val label: String = "",
    val status: String = "active",
    val startsAt: String? = null,
    val expiresAt: String? = null,
    val daysLeft: Int = 0,
    val ent: PlanEntitlement? = null,
)

/** What the signed-in (or guest) student may use. With no answer yet it is the free tier, never "everything open". */
data class Entitlements(
    val plan: String = "free",
    val signedIn: Boolean = false,
    /** false: the free tier applies */
    val unlocked: Boolean = false,
    val access: Access = Access(),
    val free: FreeAllowance = FreeAllowance(),
    val subscriptions: List<Subscription> = emptyList(),
    val pendingPayments: Int = 0,
    val features: Map<String, Boolean> = emptyMap(),
) {
    /** A feature is allowed unless the server says false for it. */
    fun allows(feature: String): Boolean = unlocked || features[feature] != false
}
