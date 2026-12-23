# Pill themes (TVC-194)
Six original themes. Values are the source of truth in `app/src/main/java/dev/tvc/pill/Theme.kt`, and the board is `themes.html` (`themes-1440.jpg`, `themes-390.jpg`). The ids and packs are unchanged, so saved picks and Play products keep working.

**Geometry (dp)**
- Collapsed: 104 x 30 capsule. Only the 8 dp mark shows, 12 dp from the end, so the rest hides around the camera.
- Expanded: 36 high, padding 14 at the start and 16 at the end. The mark leads, then an 8 dp gap, then text at 15 sp (sans-serif-medium, or monospace bold for Arcade). Single line.

| id | name | pack | bg | bg2 (gradient) | stroke | fg | accent | mark |
|---|---|---|---|---|---|---|---|---|
| obsidian | Obsidian | free | #000000 | none | none | #FFFFFF | #A1A1A6 | dot |
| chai | Chai | free | #4A2A17 | #2A170B, top to bottom | #6B3F22, 1 dp | #F6E3C8 | #E39A4C | ring |
| monsoon | Monsoon | free | #173A47 | #0A1D24, top to bottom | #24505F, 1 dp | #E3F3F7 | #6CC6D9 | dot |
| mint | Mint Glass | free | #D90F2A24 (85%) | none | #995EE6B8, 1 dp | #E6FFF6 | #5EE6B8 | ring |
| gulal | Gulal | Festival pack | #6A1B5E | #C2410C, left to right | none | #FFF5FA | #FFD54F | dot |
| arcade | Neon Arcade | Arcade pack | #1B1035 | none | #FFCC00, 2 dp | #FFF8E1 | #FF3D7F | square, monospace |

All text is 4.5:1 or better against both ends of its background. `ThemeSpecTest` enforces this.

Assets: none. Every theme is drawn with GradientDrawable, so there is nothing to license.
