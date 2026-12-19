package online.vibeskill.pitchbound.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import online.vibeskill.pitchbound.diag.Remote
import online.vibeskill.pitchbound.diag.RemoteKeys

/**
 * One-time purchase "remove_interstitials": no more interstitial ads (rewarded videos stay optional, the
 * banner stays). Off unless the remote flag [RemoteKeys.REMOVE_ADS_IAP] is true; with the flag off the
 * billing service is never contacted. The entitlement is cached locally and re-checked with Play on start.
 */
class RemoveInterstitials(context: Context) : PurchasesUpdatedListener {
    companion object { const val PRODUCT = "remove_interstitials" }

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("billing", Context.MODE_PRIVATE)
    private val _owned = MutableStateFlow(prefs.getBoolean(PRODUCT, false))
    /** True once bought (or restored). */
    val owned: StateFlow<Boolean> = _owned
    private val _price = MutableStateFlow<String?>(null)
    /** Localized price when the product can be bought now; null hides the button. */
    val price: StateFlow<String?> = _price
    private var details: ProductDetails? = null
    private var client: BillingClient? = null

    val enabled: Boolean get() = Remote.bool(RemoteKeys.REMOVE_ADS_IAP) == true

    fun start() {
        if (!enabled || client != null) return
        val c = BillingClient.newBuilder(app)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
        client = c
        c.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) return
                restore(c); query(c)
            }
            override fun onBillingServiceDisconnected() {}
        })
    }

    private fun query(c: BillingClient) {
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(
            QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT).setProductType(BillingClient.ProductType.INAPP).build(),
        )).build()
        c.queryProductDetailsAsync(params) { result, list ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val d = list.productDetailsList.firstOrNull { it.productId == PRODUCT } ?: return@queryProductDetailsAsync
            details = d
            _price.value = d.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    private fun restore(c: BillingClient) {
        c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases, fromRestore = true)
        }
    }

    fun buy(activity: Activity) {
        val c = client ?: return
        val d = details ?: return
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build(),
        )).build()
        c.launchBillingFlow(activity, flow)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) handle(purchases, fromRestore = false)
        else if (result.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) client?.let { restore(it) }
    }

    private fun handle(purchases: List<Purchase>, fromRestore: Boolean) {
        val mine = purchases.filter { PRODUCT in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (mine.isEmpty()) { if (fromRestore) set(false); return }
        set(true)
        for (p in mine) if (!p.isAcknowledged) {
            client?.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { }
        }
    }

    private fun set(v: Boolean) { _owned.value = v; prefs.edit().putBoolean(PRODUCT, v).apply() }
}
