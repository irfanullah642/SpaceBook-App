package pk.wantuch.spacebook.data.config

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.AppTuning
import pk.wantuch.spacebook.domain.repository.AppTuningSource
import javax.inject.Inject
import javax.inject.Singleton

/** api/v2/app-config.php as the server sends it. [features] arrives as an object, or as an empty list when nothing is switched (PHP). */
@Serializable
data class AppTuningDto(
    val ok: Boolean = false,
    val answerXpCap: Int? = null,
    val defaultGoal: Int? = null,
    val goalChoices: List<Int>? = null,
    val maxRemindersPerDay: Int? = null,
    val features: JsonElement? = null,
    val update: UpdateDto? = null,
) {
    @Serializable
    data class UpdateDto(val latestCode: Int? = null, val minCode: Int? = null)

    fun toDomain(): AppTuning = AppTuning.of(
        answerXpCap, defaultGoal, goalChoices, maxRemindersPerDay,
        (features as? JsonObject)?.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.booleanOrNull?.let { k to it } }?.toMap(),
        update?.latestCode, update?.minCode,
    )
}

/**
 * Keeps the server's tuning numbers: the last good answer is saved on the phone (read at once, even offline), and a new one is asked for at
 * most every [TTL_MS]. A failed or odd answer never replaces a good one; with nothing saved the app's own numbers are used.
 */
@Singleton
class AppTuningStore @Inject constructor(
    @ApplicationContext context: Context,
    private val api: ApiService,
    private val json: Json,
) : AppTuningSource {
    private val sp = context.getSharedPreferences("sb_tuning", Context.MODE_PRIVATE)

    @Volatile private var saved: AppTuning = sp.getString("json", null)
        ?.let { runCatching { json.decodeFromString(AppTuningDto.serializer(), it).toDomain() }.getOrNull() } ?: AppTuning()

    override val current: AppTuning get() = saved

    override suspend fun refresh(force: Boolean) {
        val age = System.currentTimeMillis() - sp.getLong("at", 0)
        if (!force && age in 0 until TTL_MS) return
        val r = apiCall(json) { api.appConfig() }
        if (r !is ApiResult.Success || !r.value.ok) return
        saved = r.value.toDomain()
        sp.edit().putString("json", json.encodeToString(AppTuningDto.serializer(), r.value)).putLong("at", System.currentTimeMillis()).apply()
    }

    companion object { const val TTL_MS = 6 * 60 * 60 * 1000L }
}
