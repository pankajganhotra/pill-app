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

class ThemeSpecTest {
  // Saved selections and Play packs key on these ids, so the TVC-194 redesign must keep them.
  @Test fun idsAndPacksUnchanged() {
    assertEquals(listOf("obsidian", "chai", "monsoon", "mint", "gulal", "arcade"), THEMES.map { it.id })
    assertEquals(listOf(null, null, null, null, PACK_1, PACK_2), THEMES.map { it.packId })
  }
  @Test fun everyThemeHasAScene() = THEMES.forEach { t -> val s = sceneOf(t)
    assertTrue("${t.id} page contrast", contrast(0xFFFFFFFF.toInt(), s.ground) >= 7) }
  @Test fun textReadsOnEveryTheme() = THEMES.forEach { t ->
    // fg against the darker/lighter end of the background, both opaque.
    listOfNotNull(t.bg, t.bg2).forEach { bg -> assertTrue("${t.id} contrast", contrast(t.fg, bg or 0xFF000000.toInt()) >= 4.5) } }
  private fun lum(c: Int) = listOf(16, 8, 0).map { ((c shr it) and 0xFF) / 255.0 }
    .map { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }.let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }
  private fun contrast(a: Int, b: Int) = (maxOf(lum(a), lum(b)) + 0.05) / (minOf(lum(a), lum(b)) + 0.05)
}

class PlacementTest {
  // Whichever side is longer, both halves end up equal, so the camera sits in the middle.
  @Test fun cameraGapIsCentred() = listOf(40 to 90, 90 to 40, 55 to 55).forEach { (l, r) -> val (a, b) = sidePads(l, r, 14); assertEquals(a + l, b + r); assertEquals(14, minOf(a, b)) }
}
