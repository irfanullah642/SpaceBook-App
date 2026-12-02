package pk.wantuch.spacebook.data.remote

import pk.wantuch.spacebook.domain.model.DeviceDto
import pk.wantuch.spacebook.domain.model.PlanEntDto
import pk.wantuch.spacebook.domain.model.UserDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class VerifyEmailBody(val email: String = "", val code: String = "")

@Serializable
data class AuthResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    val device: DeviceDto? = null,
    val error: String? = null,
)

/** Sign in with Google: [accessToken] holds the Google ID token the phone got from Credential Manager (the server asks Google who it belongs to). */
@Serializable
data class SocialLoginBody(
    val provider: String = "google",
    @SerialName("access_token") val accessToken: String,
    val name: String? = null,
    @SerialName("want_device") val wantDevice: Boolean = true,
    @SerialName("device_name") val deviceName: String = "SpaceBook Android",
    val ref: String? = null,
)

@Serializable
data class LoginBody(
    val whatsapp: String,
    val password: String,
    @SerialName("want_device") val wantDevice: Boolean = true,
    @SerialName("device_name") val deviceName: String = "SpaceBook Android",
)

/** A new account: name, email, WhatsApp number and password; [otp] is the code emailed by send_otp (provider "email", purpose "signup"). */
@Serializable
data class RegisterBody(
    val name: String,
    val email: String,
    val whatsapp: String,
    val password: String,
    val otp: String,
    @SerialName("father_name") val fatherName: String = "",
    @SerialName("confirm_password") val confirmPassword: String = password,
    @SerialName("want_device") val wantDevice: Boolean = true,
    @SerialName("device_name") val deviceName: String = "SpaceBook Android",
    /** an affiliate's referral code typed in the sign-up form: links this account to that affiliate (no cookie in the app) */
    val ref: String = "",
)

/** Forgot password, step 2: the emailed code and the new password (api/auth.php?action=reset_password); the answer signs the person in. */
@Serializable
data class ResetPasswordBody(
    val email: String,
    val otp: String,
    val password: String,
    @SerialName("want_device") val wantDevice: Boolean = true,
    @SerialName("device_name") val deviceName: String = "SpaceBook Android",
)

@Serializable
data class SendOtpBody(val provider: String, val identifier: String, val purpose: String, val name: String = "")

/** One unit of the free allowance (api/billing.php?action=consume): the server counts it and says whether it is allowed. */
/** api/billing.php?action=ping: which part of the app was opened, for the admin dashboard's "What people use" (same as js/sb_access.js on the website) */
@Serializable
data class PingBody(val module: String, val cls: String = "", val subject: String = "")

@Serializable
data class ConsumeBody(val metric: String, val key: String, val cls: String = "", val subject: String = "")

@Serializable
data class ConsumeResponse(val ok: Boolean = false, val allowed: Boolean = true, val unlimited: Boolean = false, val used: Int = 0, val limit: Int = 0, val reason: String = "")

/** A POST with nothing to say; the server only needs to see JSON. */
@Serializable
class EmptyBody

@Serializable
data class SyncEventDto(
    val eventId: String,
    val type: String,
    val payload: JsonElement,
    val clientTs: Long,
    val schema: Int = 1,
)

@Serializable
data class SyncPushBody(val events: List<SyncEventDto>)

@Serializable
data class RejectedDto(val eventId: String, val code: String = "")

@Serializable
data class SyncPushResponse(
    val ok: Boolean = false,
    val accepted: List<String> = emptyList(),
    val rejected: List<RejectedDto> = emptyList(),
    val cursor: Long = 0,
    val coins: Int = 0,
    val error: String? = null,
)

@Serializable
data class PullResponse(
    val ok: Boolean = false,
    val cursor: Long = 0,
    val more: Boolean = false,
    val coins: Int = 0,
    val progress: JsonObject = JsonObject(emptyMap()),
    val plans: List<JsonObject> = emptyList(),
    /** bookmarks, notes, positions ... (api/lib/items.php); the app keeps the kinds it has screens for */
    val items: List<ItemDto> = emptyList(),
    val itemsDeleted: List<ItemGoneDto> = emptyList(),
)

@Serializable
data class ItemDto(val kind: String, val key: String, val value: JsonObject = JsonObject(emptyMap()), val at: Long = 0)

@Serializable
data class ItemGoneDto(val kind: String, val key: String, val at: Long = 0)

/** What the paid plans open, as the server lists it (api/lib/billing.php sb_access). Chapter 1 is always open: see [AccessRules]. */
@Serializable
data class AccessDto(
    val readClasses: List<String> = emptyList(),
    val planClasses: List<String> = emptyList(),
    val paperSubjects: List<String> = emptyList(),
    val prep: Boolean = false,
    /** the Ultimate plan (or any plan that opens everything): every chapter / Study Plan / paper (since 2026-11-24) */
    val readAll: Boolean = false,
    val studyAll: Boolean = false,
    val paperAll: Boolean = false,
    val all: Boolean = false,
    /** this phone is not one of the account's devices (one PC + one mobile): the paid plan does not work here */
    val deviceBlocked: Boolean = false,
)

@Serializable
data class FreeUseDto(val limit: Int = 0, val used: Int = 0)

/**
 * The free allowance for this person, as the server sends it. Demo user (no account): Chapter 1 of every subject, 10 test MCQs;
 * free account: Chapters 1 and 2, 50 test MCQs (config spacebook.demo_* / free_*). The defaults are the demo numbers.
 */
@Serializable
data class FreeDto(
    val chapters: Int = 1,
    val tier: String = "demo",
    @SerialName("prep_q") val prepQ: FreeUseDto = FreeUseDto(10, 0),
    @SerialName("plan_q") val planQ: FreeUseDto = FreeUseDto(10, 0),
    val paper: FreeUseDto = FreeUseDto(1, 0),
)

/** One plan of the signed-in person. Times are ISO 8601 UTC; status is active | expired | suspended as the server saw it. */
@Serializable
data class SubscriptionDto(
    val id: Int = 0,
    val planType: String = "",
    val label: String = "",
    val status: String = "active",
    val startsAt: String? = null,
    val expiresAt: String? = null,
    val daysLeft: Int = 0,
    val ent: PlanEntDto? = null,
)

@Serializable
data class EntitlementsDto(
    val ok: Boolean = true,
    val plan: String = "free",
    val signedIn: Boolean = false,
    /** false: the free tier applies (a first run with no answer yet is the free tier, never "everything open") */
    val unlocked: Boolean = false,
    val access: AccessDto = AccessDto(),
    val free: FreeDto = FreeDto(),
    val subscriptions: List<SubscriptionDto> = emptyList(),
    val pendingPayments: Int = 0,
    /** set when this phone may not use the paid plan (a third device): the warning to show */
    val device: pk.wantuch.spacebook.access.DeviceLimitDto? = null,
    /** "all" or a list; kept as JSON because the server may send either */
    val classes: JsonElement? = null,
    val features: Map<String, Boolean> = emptyMap(),
    /** the owner's switches (api/lib/flags.php): syncV2 */
    val flags: Map<String, Boolean> = emptyMap(),
    val app_locked: Boolean = false,
    val lock_message: String? = null,
    val version: Int = 1,
)

/** api/auth.php?action=delete_account: [password], or for an account without one confirm=true and confirmText "DELETE". */
@Serializable
data class DeleteAccountBody(
    val password: String? = null,
    val confirm: Boolean = false,
    @SerialName("confirm_text") val confirmText: String? = null,
)

/** A Google Play purchase for the server to check (api/billing.php?action=play_verify). */
@Serializable
data class PlayVerifyBody(
    val productId: String,
    val purchaseToken: String,
    val ref: String? = null, // an affiliate referral code typed on the Plans screen (the server checks it)
)

@Serializable
data class PlayVerifyResponse(
    val ok: Boolean = false,
    val repeat: Boolean = false,
    val plan: String = "",
    val expiresAt: String? = null,
    val error: String? = null,
)
