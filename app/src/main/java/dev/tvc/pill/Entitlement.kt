package dev.tvc.pill

enum class PState { PURCHASED, PENDING, OTHER }
data class OwnedPurchase(val productIds: List<String>, val state: PState)

/** Entitlement = Pro OR pack owned. Only PURCHASED counts; pending/unspecified are not owned. */
data class Entitlement(val owned: Set<String> = emptySet()) {
  val pro get() = PRO_ID in owned
  fun canUse(t: PillTheme) = t.packId == null || pro || t.packId in owned
  fun owns(productId: String) = pro || productId in owned

  companion object {
    /** Build from a full, authoritative purchase list. A refunded item is simply absent, so it drops out. */
    fun from(purchases: List<OwnedPurchase>) = Entitlement(
      purchases.filter { it.state == PState.PURCHASED }.flatMap { it.productIds }.filter { it in ALL_PRODUCT_IDS }.toSet())
  }
}
