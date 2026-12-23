package dev.tvc.pill

const val PRO_ID = "pro_lifetime"
const val PACK_1 = "pack_1"
const val PACK_2 = "pack_2"
val ALL_PRODUCT_IDS = listOf(PRO_ID, PACK_1, PACK_2)

/** packId == null means free. Colours are ARGB ints. Original designs only. */
data class PillTheme(val id: String, val name: String, val packId: String?, val bg: Int, val fg: Int, val accent: Int)

val PACK_NAMES = mapOf(PACK_1 to "Festival pack", PACK_2 to "Arcade pack")

val THEMES = listOf(
  PillTheme("obsidian", "Obsidian", null, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF8E8E93.toInt()),
  PillTheme("chai", "Chai", null, 0xFF3B2314.toInt(), 0xFFF6E3C8.toInt(), 0xFFD9893B.toInt()),
  PillTheme("monsoon", "Monsoon", null, 0xFF10252E.toInt(), 0xFFE3F3F7.toInt(), 0xFF4FB3C8.toInt()),
  PillTheme("mint", "Mint Glass", null, 0xFF0F2A24.toInt(), 0xFFE6FFF6.toInt(), 0xFF5EE6B8.toInt()),
  PillTheme("gulal", "Gulal", PACK_1, 0xFF3A0F3F.toInt(), 0xFFFFF0F7.toInt(), 0xFFFF4F9A.toInt()),
  PillTheme("arcade", "Neon Arcade", PACK_2, 0xFF0B0B2B.toInt(), 0xFFEFFCFF.toInt(), 0xFF2CF6FF.toInt()),
)
val DEFAULT_THEME = THEMES.first()
fun themeById(id: String?) = THEMES.firstOrNull { it.id == id } ?: DEFAULT_THEME
