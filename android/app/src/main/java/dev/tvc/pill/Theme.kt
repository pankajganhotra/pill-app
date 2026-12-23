package dev.tvc.pill

const val PRO_ID = "pro_lifetime"
const val PACK_1 = "pack_1"
const val PACK_2 = "pack_2"
val ALL_PRODUCT_IDS = listOf(PRO_ID, PACK_1, PACK_2)

enum class Mark { NONE, DOT, RING, SQUARE }

/**
 * packId == null means free. Colours are ARGB ints. Original designs only (TVC-194 spec: docs/tvc-194/themes.md).
 * bg2 != null draws a gradient bg -> bg2 (horizontal if [across], else top to bottom). stroke == 0 means no outline.
 * Collapsed: a quiet capsule that hides around the camera with only [mark] showing at its end.
 * Expanded: [mark] in [accent] leads the text in [fg].
 */
data class PillTheme(
  val id: String, val name: String, val packId: String?, val bg: Int, val fg: Int, val accent: Int,
  val bg2: Int? = null, val across: Boolean = false, val stroke: Int = 0, val mark: Mark = Mark.DOT, val mono: Boolean = false,
)

val PACK_NAMES = mapOf(PACK_1 to "Festival pack", PACK_2 to "Arcade pack")

private fun c(v: Long) = v.toInt()
val THEMES = listOf(
  // Disappears into the cutout: true black, no outline, one graphite dot.
  PillTheme("obsidian", "Obsidian", null, c(0xFF000000), c(0xFFFFFFFF), c(0xFFA1A1A6), mark = Mark.DOT),
  // Kulhad: roasted clay top to bottom, cardamom rim, a ring like the cup's mouth.
  PillTheme("chai", "Chai", null, c(0xFF4A2A17), c(0xFFF6E3C8), c(0xFFE39A4C), bg2 = c(0xFF2A170B), stroke = c(0xFF6B3F22), mark = Mark.RING),
  // Rain-dark slate, a teal drop of light.
  PillTheme("monsoon", "Monsoon", null, c(0xFF173A47), c(0xFFE3F3F7), c(0xFF6CC6D9), bg2 = c(0xFF0A1D24), stroke = c(0xFF24505F), mark = Mark.DOT),
  // Frosted: the wallpaper shows through, a mint hairline holds the edge.
  PillTheme("mint", "Mint Glass", null, c(0xD90F2A24), c(0xFFE6FFF6), c(0xFF5EE6B8), stroke = c(0x995EE6B8), mark = Mark.RING),
  // Holi powder thrown across: magenta to rani to saffron, a marigold dot.
  PillTheme("gulal", "Gulal", PACK_1, c(0xFF6A1B5E), c(0xFFFFF5FA), c(0xFFFFD54F), bg2 = c(0xFFC2410C), across = true, mark = Mark.DOT),
  // Coin-op cabinet: ink purple, coin-yellow bezel, pixel square, monospace score.
  PillTheme("arcade", "Neon Arcade", PACK_2, c(0xFF1B1035), c(0xFFFFF8E1), c(0xFFFF3D7F), stroke = c(0xFFFFCC00), mark = Mark.SQUARE, mono = true),
)
val DEFAULT_THEME = THEMES.first()
fun themeById(id: String?) = THEMES.firstOrNull { it.id == id } ?: DEFAULT_THEME
