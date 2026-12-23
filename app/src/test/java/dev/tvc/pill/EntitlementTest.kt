package dev.tvc.pill

import org.junit.Assert.*
import org.junit.Test

class EntitlementTest {
  private fun p(id: String, s: PState = PState.PURCHASED) = OwnedPurchase(listOf(id), s)
  private val gulal = themeById("gulal"); private val arcade = themeById("arcade")

  @Test fun freeThemesAlwaysUsable() { val e = Entitlement.from(emptyList())
    THEMES.filter { it.packId == null }.forEach { assertTrue(e.canUse(it)) } }
  @Test fun proImpliesAll() { val e = Entitlement.from(listOf(p(PRO_ID))); assertTrue(e.pro); THEMES.forEach { assertTrue(e.canUse(it)) } }
  @Test fun packImpliesItsThemeOnly() { val e = Entitlement.from(listOf(p(PACK_1)))
    assertTrue(e.canUse(gulal)); assertFalse(e.canUse(arcade)); assertFalse(e.pro) }
  @Test fun noPurchaseLocksPaid() { val e = Entitlement.from(emptyList()); assertFalse(e.canUse(gulal)); assertFalse(e.canUse(arcade)) }
  @Test fun pendingIsNotOwned() { val e = Entitlement.from(listOf(p(PRO_ID, PState.PENDING), p(PACK_2, PState.PENDING)))
    assertFalse(e.pro); assertFalse(e.canUse(arcade)) }
  @Test fun refundedIsRemovedOnNextSync() { val before = Entitlement.from(listOf(p(PRO_ID))); assertTrue(before.canUse(gulal))
    val after = Entitlement.from(emptyList()); assertFalse(after.canUse(gulal)) }
  @Test fun unknownProductsIgnored() { assertEquals(emptySet<String>(), Entitlement.from(listOf(p("other"))).owned) }
  @Test fun twoPacksOwnBoth() { val e = Entitlement.from(listOf(p(PACK_1), p(PACK_2))); assertTrue(e.canUse(gulal)); assertTrue(e.canUse(arcade)) }
}
