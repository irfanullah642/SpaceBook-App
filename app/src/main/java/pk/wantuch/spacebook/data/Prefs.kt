package pk.wantuch.spacebook.data

import pk.wantuch.spacebook.domain.model.AppState
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.offline.KeyProvider
import pk.wantuch.spacebook.data.offline.KeystoreKeyProvider
import pk.wantuch.spacebook.data.offline.Seal
import pk.wantuch.spacebook.domain.model.DeviceDto
import pk.wantuch.spacebook.domain.model.UserDto
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sbStore by preferencesDataStore(name = "spacebook")

@Singleton
class Prefs @Inject constructor(@ApplicationContext private val context: Context, private val json: Json) : pk.wantuch.spacebook.domain.repository.PreferencesRepository {
    private val keys: KeyProvider get() = KeystoreKeyProvider.of(context)
    private object K {
        val device = stringPreferencesKey("device")
        val user = stringPreferencesKey("user")
        val installId = stringPreferencesKey("installId")
        val baseUrl = stringPreferencesKey("baseUrl")
        val classId = stringPreferencesKey("classId")
        val theme = intPreferencesKey("theme")
        val fontScale = intPreferencesKey("fontScale")
        val coins = intPreferencesKey("coins")
        val entitlements = stringPreferencesKey("entitlements")
        val cursor = stringPreferencesKey("syncCursor")
        val syncOn = booleanPreferencesKey("syncOn")
        val remindersOn = booleanPreferencesKey("remindersOn")
        val libTab = intPreferencesKey("libTab")
    }

    override val state: Flow<AppState> = context.sbStore.data.map { p ->
        AppState(
            device = p[K.device]?.let { stored -> Seal.open(keys, stored)?.let { runCatching { json.decodeFromString<DeviceDto>(it) }.getOrNull() } },
            user = p[K.user]?.let { runCatching { json.decodeFromString<UserDto>(it) }.getOrNull() },
            installId = p[K.installId].orEmpty(),
            baseUrlOverride = p[K.baseUrl].orEmpty(),
            classId = p[K.classId].orEmpty(),
            themeMode = p[K.theme] ?: 1,
            fontScale = p[K.fontScale] ?: 100,
            coins = p[K.coins] ?: 0,
            entitlementsJson = p[K.entitlements].orEmpty(),
            syncCursor = p[K.cursor]?.toLongOrNull() ?: 0L,
            syncOn = p[K.syncOn] ?: false,
            remindersOn = p[K.remindersOn] ?: false,
            libTab = p[K.libTab] ?: 0,
        )
    }

    /** A random id for this installation; it is not personal data and is never sent anywhere else. */
    override suspend fun ensureInstallId(): String {
        var id = ""
        context.sbStore.edit { p ->
            id = p[K.installId] ?: UUID.randomUUID().toString().also { p[K.installId] = it }
        }
        return id
    }

    override suspend fun setSession(user: UserDto?, device: DeviceDto?) {
        context.sbStore.edit { p ->
            if (user == null || device == null) {
                p.remove(K.user)
                p.remove(K.device)
            } else {
                p[K.user] = json.encodeToString(user)
                p[K.device] = Seal.seal(keys, json.encodeToString(device))          // the device token is kept sealed with the vault key, never as plain text
            }
        }
    }

    override suspend fun setBaseUrl(url: String) {
        context.sbStore.edit { if (url.isBlank()) it.remove(K.baseUrl) else it[K.baseUrl] = url }
    }

    override suspend fun setClass(id: String) {
        context.sbStore.edit { it[K.classId] = id }
    }

    override suspend fun setLibTab(tab: Int) {
        context.sbStore.edit { it[K.libTab] = tab.coerceIn(0, 1) }
    }

    override suspend fun setTheme(mode: Int) {
        context.sbStore.edit { it[K.theme] = mode }
    }

    override suspend fun setFontScale(percent: Int) {
        context.sbStore.edit { it[K.fontScale] = percent.coerceIn(80, 160) }
    }

    override suspend fun setCoins(n: Int) {
        context.sbStore.edit { it[K.coins] = n }
    }

    override suspend fun addCoins(n: Int) {
        context.sbStore.edit { it[K.coins] = (it[K.coins] ?: 0) + n }
    }

    override suspend fun setCursor(cursor: Long) {
        context.sbStore.edit { it[K.cursor] = cursor.toString() }
    }

    override suspend fun setRemindersOn(on: Boolean) {
        context.sbStore.edit { it[K.remindersOn] = on }
    }

    override suspend fun setSyncOn(on: Boolean) {
        context.sbStore.edit { it[K.syncOn] = on }
    }

    override suspend fun setEntitlements(raw: String) {
        context.sbStore.edit { it[K.entitlements] = raw }
    }
}
