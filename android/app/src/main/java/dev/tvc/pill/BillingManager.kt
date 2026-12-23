package dev.tvc.pill

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.*

/** Play Billing 8: query details, launch flow, acknowledge, pending, reconnect, restore (queryPurchasesAsync). */
class BillingManager(ctx: Context, private val store: Store, private val onChange: () -> Unit) : PurchasesUpdatedListener {
  var details: Map<String, ProductDetails> = emptyMap(); private set
  var message: String? = null; private set
  private val h = Handler(Looper.getMainLooper())
  private var retry = 0
  private val client = BillingClient.newBuilder(ctx.applicationContext).setListener(this)
    .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).build()

  fun start() {
    if (client.isReady) { sync(); return }
    client.startConnection(object : BillingClientStateListener {
      override fun onBillingSetupFinished(r: BillingResult) {
        if (r.responseCode == BillingClient.BillingResponseCode.OK) { retry = 0; loadDetails(); sync() }
        else say("Google Play purchases are not available on this phone right now.") }
      override fun onBillingServiceDisconnected() { // reconnect with backoff, max 30 s
        h.postDelayed({ start() }, minOf(30_000L, 1_000L shl minOf(retry++, 5))) } }) }

  fun end() { h.removeCallbacksAndMessages(null); client.endConnection() }

  private fun loadDetails() {
    val ps = ALL_PRODUCT_IDS.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.INAPP).build() }
    client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(ps).build()) { r, res ->
      if (r.responseCode == BillingClient.BillingResponseCode.OK) { details = res.productDetailsList.associateBy { it.productId }; h.post(onChange) } } }

  fun price(id: String) = details[id]?.oneTimePurchaseOfferDetails?.formattedPrice

  fun buy(a: Activity, id: String) {
    val d = details[id] ?: run { say("Price not loaded yet. Check your connection."); start(); return }
    val pd = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build()
    val r = client.launchBillingFlow(a, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(pd)).build())
    if (r.responseCode != BillingClient.BillingResponseCode.OK) say("Could not start purchase (${r.responseCode})") }

  /** Restore: authoritative owned list. Runs on every start and from the Restore button. */
  fun sync() {
    if (!client.isReady) { start(); return }
    client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { r, list ->
      if (r.responseCode == BillingClient.BillingResponseCode.OK) { apply(list) } else say("Restore failed (${r.responseCode}). Showing saved purchases.") } }

  override fun onPurchasesUpdated(r: BillingResult, list: MutableList<Purchase>?) {
    when (r.responseCode) {
      BillingClient.BillingResponseCode.OK -> sync() // [list] holds only the new purchase; apply() needs all of them
      BillingClient.BillingResponseCode.USER_CANCELED -> {}
      BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> sync()
      else -> say("Purchase failed (${r.responseCode})") } }

  private fun apply(list: List<Purchase>) {
    list.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }.forEach { p ->
      client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { ar ->
        if (ar.responseCode != BillingClient.BillingResponseCode.OK) say("Could not confirm purchase; will retry on next start.") } }
    val pending = list.any { it.purchaseState == Purchase.PurchaseState.PENDING }
    message = if (pending) "Payment pending. Themes unlock when it completes." else null
    // Replace cache wholesale from the authoritative list: refunds drop out here.
    store.entitlement = Entitlement.from(list.map { OwnedPurchase(it.products, when (it.purchaseState) {
      Purchase.PurchaseState.PURCHASED -> PState.PURCHASED; Purchase.PurchaseState.PENDING -> PState.PENDING; else -> PState.OTHER }) })
    h.post(onChange) }

  private fun say(m: String) { message = m; h.post(onChange) }
}
