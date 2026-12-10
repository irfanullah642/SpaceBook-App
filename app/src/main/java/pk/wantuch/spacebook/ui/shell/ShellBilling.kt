package pk.wantuch.spacebook.ui.shell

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
import android.os.Handler
import android.util.Log
import android.os.Looper
import pk.wantuch.spacebook.billing.PlayBilling

/**
 * Google Play Billing for the web-shell app (ui/shell/WebShell.kt): the only way to pay inside the app (Play policy for digital content).
 *
 * The website's /plans page (public/sb-plans.js, in-app mode) shows "Buy with Google Play" for each plan and calls [buy]. A finished purchase
 * is handed to the page ([onPurchase] → window.SBShellPurchase in assets/shell/shell.js), which sends it to api/billing.php?action=play_verify
 * with the page's own sign-in; the server checks it with Google, starts the plan and acknowledges it. Only when the server says ok is the
 * purchase consumed here ([confirmed]), so the same plan can be bought again next session. A purchase the server has not confirmed yet
 * (offline, signed out, app closed) stays with Google Play and is offered to the page again by [restore] on the next page load.
 *
 * The products and the account tag are the same as the native Plans screen's ([PlayBilling.PRODUCTS], [PlayBilling.accountTag]).
 */
class ShellBilling(context: Context) : PurchasesUpdatedListener {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var products: Map<String, ProductDetails> = emptyMap()
    /** tokens sent to the page and not answered yet: never sent twice at once */
    private val inFlight = mutableSetOf<String>()

    /** (plan, productId, purchaseToken, fresh = bought just now), on the main thread: the page confirms it with the server */
    var onPurchase: (String, String, String, Boolean) -> Unit = { _, _, _, _ -> }
    /** (plan, message, kind): a state the page should show (pending, cancelled, failed), on the main thread.
     *  kind "unavailable" = Google Play cannot sell it on this phone now (no Play, app/product not on Play): the page shows its own dialog. */
    var onState: (String, String, String) -> Unit = { _, _, _ -> }
    private fun state(plan: String, msg: String, kind: String = "") = onState(plan, msg, kind)
    private val UNAVAILABLE = "Purchases aren't available right now. Please try again later."

    @Volatile private var lastQuery = ""

    private var lastPlan = ""

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private fun connected(block: (Boolean) -> Unit) {
        if (client.isReady) { block(true); return }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) { main.post { block(result.responseCode == BillingClient.BillingResponseCode.OK) } }
                override fun onBillingServiceDisconnected() { /* the next call connects again */ }
            })
        }.onFailure { main.post { block(false) } }
    }

    /** asks Google Play for the prices once; products not set up in the Play Console are simply missing */
    fun load() = connected { ok ->
        if (!ok) return@connected
        val params = QueryProductDetailsParams.newBuilder().setProductList(PlayBilling.PRODUCTS.values.map {
            QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.INAPP).build()
        }).build()
        runCatching {
            client.queryProductDetailsAsync(params) { result, details ->
                lastQuery = "code=${result.responseCode} ${result.debugMessage} found=${details.productDetailsList.map { it.productId }}"
                Log.i(TAG, "products: $lastQuery")
                if (result.responseCode == BillingClient.BillingResponseCode.OK) products = details.productDetailsList.associateBy { it.productId }
            }
        }
    }

    /** Google Play's price text for a website plan id ("Rs 500.00"), or "" when Google Play has not answered or does not sell it */
    fun price(plan: String): String = PlayBilling.PRODUCTS[plan]?.let { products[it] }?.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty()

    fun buy(activity: Activity, plan: String, uid: Int) {
        val productId = PlayBilling.PRODUCTS[plan]
        if (productId == null) { state(plan, UNAVAILABLE, "unavailable"); return }
        if (uid <= 0) { state(plan, "Sign in first, then buy the plan."); return }
        connected { ok ->
            if (!ok) { Log.w(TAG, "Play Billing did not connect"); state(plan, UNAVAILABLE, "unavailable"); return@connected }
            val details = products[productId]
            if (details == null) {
                Log.w(TAG, "no Play product $productId for ${context.packageName} ($lastQuery)")
                load()
                state(plan, UNAVAILABLE, "unavailable")
                return@connected
            }
            lastPlan = plan
            val params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()))
                .setObfuscatedAccountId(PlayBilling.accountTag(uid))
                .build()
            val r = runCatching { client.launchBillingFlow(activity, params) }.getOrNull()
            if (r == null || r.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "launchBillingFlow: code=${r?.responseCode} ${r?.debugMessage}")
                if (r != null && r.responseCode in NOT_SOLD) state(plan, UNAVAILABLE, "unavailable") else state(plan, "Google Play could not be opened. Please try again.")
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        main.post {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { handle(it, true) }
                BillingClient.BillingResponseCode.USER_CANCELED -> state(lastPlan, "")
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
                in NOT_SOLD -> { Log.w(TAG, "purchase: code=${result.responseCode} ${result.debugMessage}"); state(lastPlan, UNAVAILABLE, "unavailable") }
                else -> state(lastPlan, "Google Play: the purchase did not go through. Please try again.")
            }
        }
    }

    /** purchases Google Play has that the server has not confirmed yet: offered to the page again */
    fun restore() = connected { ok ->
        if (!ok) return@connected
        inFlight.clear()   // a page left before it answered: its purchases are offered to the new page (the server treats a repeat as done)
        runCatching {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) main.post { list.forEach { handle(it, false) } }
            }
        }
    }

    private fun handle(p: Purchase, fresh: Boolean) {
        val productId = p.products.firstOrNull { it in PlayBilling.PRODUCTS.values } ?: return
        val plan = PlayBilling.PRODUCTS.entries.firstOrNull { it.value == productId }?.key ?: return
        if (p.purchaseState == Purchase.PurchaseState.PENDING) { if (fresh) state(plan, "Your plan starts as soon as Google Play completes the payment."); return }
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (!inFlight.add(p.purchaseToken)) return
        onPurchase(plan, productId, p.purchaseToken, fresh)
    }

    /** the page's answer for [token]: consumed only when the server confirmed it */
    fun confirmed(token: String, ok: Boolean) {
        inFlight.remove(token)
        if (ok) runCatching { client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build()) { _, _ -> } }
    }

    fun end() { runCatching { client.endConnection() } }

    private companion object {
        const val TAG = "ShellBilling"
        /** answers that mean Google Play does not sell the plan to this app or phone (not a passing network error) */
        val NOT_SOLD = setOf(
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE, BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
            BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED, BillingClient.BillingResponseCode.DEVELOPER_ERROR,
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        )
    }
}
