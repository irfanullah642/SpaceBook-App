package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.Flow
import pk.wantuch.spacebook.domain.model.AppState
import pk.wantuch.spacebook.domain.model.DeviceDto
import pk.wantuch.spacebook.domain.model.UserDto

/** What the app remembers between launches (who is signed in, class, theme, font size, coins, sync cursor ...). Backed by DataStore. The data layer implements it (data.Prefs); screens and use-cases depend on this interface only. */
interface PreferencesRepository {
    val state: Flow<AppState>
    suspend fun ensureInstallId(): String
    suspend fun setSession(user: UserDto?, device: DeviceDto?)
    suspend fun setBaseUrl(url: String)
    suspend fun setClass(id: String)
    suspend fun setLibTab(tab: Int)
    suspend fun setTheme(mode: Int)
    suspend fun setFontScale(percent: Int)
    suspend fun setCoins(n: Int)
    suspend fun addCoins(n: Int)
    suspend fun setCursor(cursor: Long)
    suspend fun setRemindersOn(on: Boolean)
    suspend fun setSyncOn(on: Boolean)
    suspend fun setEntitlements(raw: String)
}
