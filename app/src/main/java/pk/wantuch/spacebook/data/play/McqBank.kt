package pk.wantuch.spacebook.data.play

import pk.wantuch.spacebook.domain.model.McqBank
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** Loads the bundled bank once, off the main thread, the first time a quiz or reel needs it. */
@Singleton
class McqBankSourceImpl @Inject constructor(@ApplicationContext private val context: Context) : pk.wantuch.spacebook.domain.repository.McqBankSource {
    private val lock = Mutex()
    @Volatile private var cached: McqBank? = null

    override suspend fun bank(): McqBank = cached ?: lock.withLock {
        cached ?: withContext(Dispatchers.IO) {
            context.assets.open("mcq_bank.json").bufferedReader().use { McqBank.parse(it.readText()) }
        }.also { cached = it }
    }
}

