# VectorQuote — Bespoke Design Identity (`DESIGN_IDENTITY.md`)

## 1. Product & Visual Archetype: **Machinist Blueprint CAD**
VectorQuote is built for CNC router operators, CO2/fiber laser shops, and plasma fabricators quoting jobs directly at the machine or on the shop floor. Every surface evokes precision machinist drafting paper and illuminated blueprint darkrooms—never a generic mobile card template.

- **UX Navigation Paradigm:** **Spatial Pan/Zoom Vector Canvas & Slide-Up Estimator Sheet**
  - Full-viewport hardware-accelerated 2D CAD `Canvas` (`VectorCadCanvas`) with millimeter/inch drafting grid, ruler ticks, open-contour diagnostics, pierce start markers, and layer cut-order animation.
  - Persistent bottom **Slide-Up Estimator Sheet** (`Collapsed` live quote ticker -> `Expanded` 3-tab Workbench: **Geometry & Layers**, **Machine & Kinematics**, **Material & Quote**) so every feed, kerf, pierce, and material adjustment updates the canvas and price in real time.

## 2. Verified WCAG AA (`>= 4.5:1`) Light & Dark Color System
| Token | Light Mode (Blueprint Paper) | Dark Mode (Blueprint Darkroom) | Contrast Verification |
| :--- | :--- | :--- | :--- |
| `background` / `surface` | `#F3F6F9` (Drafting Paper) | `#0F1419` (OLED Steel Slate) | Base surfaces |
| `surfaceContainer` | `#E6ECF2` | `#17202A` | Elevated HUD & estimator sheet |
| `onSurface` | `#101923` | `#EDF2F7` | `15.4:1` (Light), `15.8:1` (Dark) |
| `onSurfaceVariant` | `#435263` | `#9FB0C3` | `7.1:1` (Light), `7.9:1` (Dark) |
| `primary` | `#005BB5` (CAD Cobalt) | `#58A6FF` (Blueprint Cyan-Blue) | `6.1:1` on `#F3F6F9`, `7.2:1` on `#0F1419` |
| `onPrimary` | `#FFFFFF` | `#061A30` | `6.6:1` (Light), `7.8:1` (Dark) |
| `secondary` | `#9A4300` (Burnt Machinist Amber) | `#E67E22` (Plasma Amber) | `5.8:1` on `#F3F6F9`, `6.4:1` on `#0F1419` |
| `onSecondary` | `#FFFFFF` | `#1F0F00` | `6.3:1` (Light), `6.9:1` (Dark) |
| `tertiary` | `#0D6E6E` (Engrave Teal) | `#2DD4BF` (Laser Teal) | `5.5:1` on `#F3F6F9`, `10.1:1` on `#0F1419` |
| `error` | `#B91C1C` | `#F87171` | `5.9:1` (Light), `6.8:1` (Dark) |

- **Material You Dynamic Color:** Supported as an **opt-in toggle** inside Settings (defaults to `false` so the Machinist Blueprint CAD identity remains unmistakable).

## 3. Typography Pairing & Tabular Numerals (`tnum`)
- **Display (`display*`, `headline*`, `titleLarge`):** `Space Grotesk` (`res/font/space_grotesk_bold.ttf`) — geometric industrial authority for part titles, quotes, and sheet headers.
- **Body (`body*`, `label*`, `titleMedium`):** `IBM Plex Sans` (`res/font/ibm_plex_sans_regular.ttf`, `ibm_plex_sans_medium.ttf`) — high legibility in bright shop lighting and at `150%` `fontScale`.
- **Technical Numerals & Coordinates (`JetBrains Mono`):** `res/font/jetbrains_mono_regular.ttf`, `jetbrains_mono_bold.ttf` with `fontFeatureSettings = "tnum"` applied to every coordinate readout, perimeter length, pierce count, machine minute, and currency cell.

## 4. Signature Micro-Interactions & Haptics
1. **Interactive Pan/Zoom Vector CAD Canvas (`VectorCadCanvas`):**
   - Multi-touch pan & pinch-zoom plus Fit-to-Screen spring reset.
   - Layer color coding (`CUT` cobalt blue, `ENGRAVE` laser teal, `DRILL` crosshair magenta-cyan, `OPEN LOOP` pulsing amber endpoint halos with gap callout).
   - **Pierce Order & Kerf Preview:** Numbered pierce sequence badges (`P1`, `P2`, ...) and optional animated laser/spindle head tracer along the computed cut sequence.
2. **Tactile Haptics:** `HapticFeedbackType.TextHandleMove` when snapping unit/machine presets or toggling kerf compensation; `HapticFeedbackType.LongPress` when isolating an open-contour warning on the canvas.

## 5. Native Android Superpowers
1. **Android Share-Target & Document Receiver:** Registered `ACTION_VIEW` and `ACTION_SEND` intent filters in `AndroidManifest.xml` so `.dxf` and `.svg` attachments opened straight from Gmail, WhatsApp, or Files load directly into the spatial inspector canvas (with bounded 5 MB stream reading).
2. **Jetpack Glance Home Screen Widget (`VectorQuoteWidget`):** Displays the latest quoted DXF/SVG job (part name, machine minutes, quoted unit/batch price) with one-tap launch into the workbench.
3. **Static App Shortcuts (`shortcuts.xml`):** Quick-jump shortcuts for **Import DXF/SVG** and **AI Sketch Quote**.

## 6. Accessibility & Font Scale Resilience (`150%`)
- Minimum `48.dp` touch targets on all toolbar buttons, layer chips, fit-screen FAB, and estimator tabs.
- Explicit `contentDescription` on all icon buttons and `Canvas` viewport.
- Flexible `FlowRow` / horizontally scrollable chip bars and vertical scroll inside the expanded estimator sheet so `1.5x` system font scaling never clips labels or prices.
- Full edge-to-edge (`enableEdgeToEdge()`) with `statusBarsPadding()` on floating CAD top bar and `navigationBarsPadding()` on the bottom estimator dock.
