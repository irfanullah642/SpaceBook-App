package pk.wantuch.spacebook.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.data.Prefs
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.data.remote.ApiService
import pk.wantuch.spacebook.data.remote.PlayVerifyBody
import pk.wantuch.spacebook.data.remote.apiCall
import pk.wantuch.spacebook.domain.repository.EntitlementsRepository
import pk.wantuch.spacebook.telemetry.AnalyticsManager
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** A plan chosen on the Plans screen (a plan is bought as it is: no class or books are chosen). */
@Serializable
data class PlanChoice(val plan: String)

/**
 * Google Play Billing, the only way to buy a plan inside the app (the website keeps its own payment).
 *
 * The plans are one-time ("in-app") products [PRODUCTS]. A purchase is sent to the server with the class / subjects it is for
 * (api/billing.php?action=play_verify): the server checks the token with the Google Play Developer API, starts the plan and
 * acknowledges it; only then is the purchase consumed here, so the same plan can be bought again for another class or the next session.
 * A purchase the server has not confirmed yet (no internet, app closed) is sent again by [restore] at the next start.
 */
@Singleton
class PlayBilling @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val prefs: Prefs,
    private val entitlements: EntitlementsRepository,
    private val json: Json,
) : PurchasesUpdatedListener {

    companion object {
        // the class level packs (PKR 500 each) and the Test Prep Plan (PKR 1000): products to create in the Google Play Console (2026-11-28)
        const val PRODUCT_PRIMARY = "spacebook_primary_plan"
        const val PRODUCT_MIDDLE = "spacebook_middle_plan"
        const val PRODUCT_HIGH = "spacebook_high_plan"
        const val PRODUCT_SECONDARY = "spacebook_secondary_plan"
        const val PRODUCT_TESTS = "spacebook_tests_plan"
        const val PRODUCT_ULTIMATE = "spacebook_ultimate_plan"
        /** Board Model Papers (PKR 200): downloads every model paper of Paper Studio's Model Paper Library */
        const val PRODUCT_MODELS = "spacebook_models_plan"
        val PRODUCTS = mapOf("primary" to PRODUCT_PRIMARY, "middle" to PRODUCT_MIDDLE, "high" to PRODUCT_HIGH, "secondary" to PRODUCT_SECONDARY, "tests" to PRODUCT_TESTS, "ultimate" to PRODUCT_ULTIMATE, "models" to PRODUCT_MODELS)
        private const val PREFS = "sb_play_billing"

        /** the same tag the server expects (PlayBilling::accountTag): ties a purchase to one SpaceBook account */
        fun accountTag(uid: Int): String =
            MessageDigest.getInstance("SHA-256").digest("spacebook-play|$uid".toByteArray()).joinToString("") { "%02x".format(it) }
    }

    sealed interface Status {
        data object Idle : Status
        data object Working : Status
        /** Google Play is still taking the payment (for example cash or a bank): the plan starts when it is complete */
        data class Pending(val message: String) : Status
        data class Done(val message: String) : Status
        data class Failed(val message: String) : Status
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mutex = Mutex()
    private val store = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _products = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    /** product id -> details, only for products Google Play knows (empty: not set up in Play Console yet, or no Play Store) */
    val products: StateFlow<Map<String, ProductDetails>> = _products.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    /** true once Google Play answered (or could not be reached) */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private val _status = MutableStateFlow<Status>(Status.Idle)
    val status: StateFlow<Status> = _status.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private fun connected(block: (Boolean) -> Unit) {
        if (client.isReady) { block(true); return }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    scope.launch { block(result.responseCode == BillingClient.BillingResponseCode.OK) }
                }
                override fun onBillingServiceDisconnected() { /* the next call connects again */ }
            })
        }.onFailure { scope.launch { block(false) } }
    }

    /** Asks Google Play for the plans' prices. Products that are not set up yet are simply missing from [products]. */
    fun loadProducts() {
        connected { ok ->
            if (!ok) { _loaded.value = true; return@connected }
            val params = QueryProductDetailsParams.newBuilder().setProductList(PRODUCTS.values.map {
                QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.INAPP).build()
            }).build()
            runCatching {
                client.queryProductDetailsAsync(params) { result, details ->
                    scope.launch {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            _products.value = details.productDetailsList.associateBy { it.productId }
                        }
                        _loaded.value = true
                    }
                }
            }.onFailure { _loaded.value = true }
        }
    }

    /** The Google Play price text of a plan ("Rs 500.00"), or null when the product is not in Google Play yet. */
    fun price(plan: String): String? = PRODUCTS[plan]?.let { _products.value[it] }?.oneTimePurchaseOfferDetails?.formattedPrice

    /** Opens Google Play's purchase sheet for [choice]. The choice is kept until the server has confirmed the purchase. */
    fun buy(activity: Activity, choice: PlanChoice, uid: Int) {
        val productId = PRODUCTS[choice.plan] ?: return
        val details = _products.value[productId]
        if (details == null) { _status.value = Status.Failed("This plan is not available in Google Play yet. Please try again later."); return }
        store.edit().putString("choice_$productId", json.encodeToString(choice)).apply()
        AnalyticsManager.logPurchaseInitiated(productId, 0L, details.title)
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()))
            .setObfuscatedAccountId(accountTag(uid))
            .build()
        val r = runCatching { client.launchBillingFlow(activity, params) }.getOrNull()
        if (r == null || r.responseCode != BillingClient.BillingResponseCode.OK) {
            _status.value = Status.Failed("Google Play could not be opened. Please try again.")
        } else {
            _status.value = Status.Working
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { scope.launch { handle(it) } }
            BillingClient.BillingResponseCode.USER_CANCELED -> _status.value = Status.Idle
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
            else -> _status.value = Status.Failed("Google Play: the purchase did not go through. Please try again.")
        }
    }

    /** Purchases Google Play has that the server has not confirmed yet (bought offline, or the app was closed): sent again. */
    fun restore() {
        connected { ok ->
            if (!ok) return@connected
            runCatching {
                client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { result, list ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) list.forEach { scope.launch { handle(it) } }
                }
            }
        }
    }

    private suspend fun handle(purchase: Purchase) = mutex.withLock {
        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _status.value = Status.Pending("Your plan starts as soon as Google Play completes it.")
            return@withLock
        }
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return@withLock
        val user = prefs.state.first().user
        if (user == null) { _status.value = Status.Failed("Sign in to finish the purchase."); return@withLock }
        val productId = purchase.products.firstOrNull { it in PRODUCTS.values } ?: return@withLock
        val choice = store.getString("choice_$productId", null)?.let { runCatching { json.decodeFromString<PlanChoice>(it) }.getOrNull() }
        // the product id already says which plan was bought (a reinstall, or "already owned", leaves no stored choice): the server needs only the product and the token
        _status.value = Status.Working
        when (val r = apiCall(json) { api.playVerify(PlayVerifyBody(productId, purchase.purchaseToken)) }) {
            is ApiResult.Success -> if (r.value.ok) {
                consume(purchase)
                store.edit().remove("choice_$productId").apply()
                AnalyticsManager.logPurchaseSuccess(purchase.orderId ?: purchase.purchaseToken.take(16), productId, 0L)
                runCatching { entitlements.refresh() }
                _status.value = Status.Done("Your plan is active. Thank you!")
            } else {
                _status.value = Status.Failed(r.value.error ?: "The purchase could not be confirmed yet. It will be tried again.")
            }
            is ApiResult.Failure -> _status.value = Status.Failed(
                if (r.offline) "No internet: your purchase is safe and will be confirmed when you are online." else r.message,
            )
        }
    }

    private fun consume(purchase: Purchase) {
        runCatching { client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()) { _, _ -> } }
    }

    fun clearStatus() { _status.value = Status.Idle }
}
