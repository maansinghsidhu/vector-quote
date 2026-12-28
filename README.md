# VectorQuote: CNC & DXF Quoter

**VectorQuote** (`com.northfield.vectorquote`) is a commercial offline-first Android CAD inspector and fabrication quoting workbench for CNC routers, CO2/fiber lasers, and plasma tables.

## Key Capabilities
- **Hardware-Accelerated Pan/Zoom CAD Canvas:** Inspect `.dxf` (`LINE`, `ARC`, `CIRCLE`, `LWPOLYLINE` with bulge, `POLYLINE`, `SPLINE`, `$INSUNITS`) and `.svg` files directly from email, WhatsApp, or local storage.
- **Contour Diagnostics:** Automatically flags open cut loops with gap distances, strips duplicate overlapping segments, separates `CUT` / `ENGRAVE` / `DRILL` layers, and visualizes pierce start order (`P1`, `P2`, ...).
- **Trapezoidal Kinematics Engine:** Computes acceleration-limited cut time, corner deceleration penalties, rapid travel, pierce dwell, kerf-compensated path length, gas/power consumables, and sheet material utilization.
- **Commercial Pro Tools (Play Billing v8):** Branded PDF fabrication quotes with embedded vector thumbnail, cleaned DXF contour export, multi-part batch sheet nesting, Gemini 2.5 Flash blueprint/sketch RFQ analyzer, and optional Google Sign-In multi-device Firestore sync.

## Architecture & Build
- **Platform:** Native Kotlin, Jetpack Compose, Material 3, Room, DataStore, Jetpack Glance Widget.
- **Target SDK:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 17.
- **CI/CD:** GitHub Actions (`compile-check`, `release-and-maestro` KVM E2E, `release-gate`, and `play-publish`).
