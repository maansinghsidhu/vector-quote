# VectorQuote (`vector-quote`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #37 of 150 (Wave 2 · Position #7/30)
- **Package ID:** `com.northfield.vectorquote`
- **Google Play Title (`<= 30` chars):** `VectorQuote: CNC & DXF Quoter`
- **Cluster & Pillar:** `A4` — Artisan Production, Culinary Business, CNC/Shop & Micro-Ag Operations (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **96/100**
- **Firebase Blaze Project:** `fleet-03-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `vector-quote-ru1d5`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `vector-quote`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vector-quote`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Parse DXF cut perimeters, pierce times & shop quotes straight from your phone.
- **Competitor Gap Verified:** Small CNC/laser/plasma shop operators report that mobile DXF tools fail on messy contours/duplicate entities, lack realistic machine acceleration and pierce-delay time algorithms, and force reliance on desktop spreadsheets to quote custom fabrication jobs.
- **Primary ASO Keyword:** `dxf quote calculator`
- **Secondary ASO Keywords:** `cnc machine time estimator`, `laser cutting cost app`, `plasma cut quote calculator`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Spatial Pan/Zoom Vector Canvas & Slide-Up Estimator Sheet**
- **Design Archetype:** Machinist Blueprint CAD
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F3F6F9` · Dark Surface: `#0F1419`
  - Primary Accent: `#0066CC` · Secondary Accent: `#E67E22`
- **Typography Pairing:** Space Grotesk (Display) + IBM Plex Sans (Body) + JetBrains Mono (Coordinates & Rates) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Hardware-accelerated Pan/Zoom Vector CAD Canvas highlighting open contours, pierce start points, and layer cut order
- **Native Android Superpower:** Android Share-Target & Document Provider integration to open .dxf/.svg attachments straight from email or WhatsApp into the inspector canvas
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Pure-Kotlin DXF/SVG vector geometry & machine-kinematics engine: parses ASCII DXF entities (LINE, ARC, CIRCLE, LWPOLYLINE, SPLINE) & SVG paths, detects open loops/duplicate segments, computes exact total perimeter cut length, bounding-box sheet footprint, pierce count, kerf-compensated path length, and trapezoidal acceleration-limited machine minutes across cut/engrave/drill layers plus material, gas/power, bit-wear, and shop-rate markup.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline DXF/SVG file inspector & machine-minute estimator with zero sign-up or ads
- Layer-separated perimeter length, pierce count & bounding-box material cost calculator
- Customizable CNC router, CO2 laser & plasma feed/pierce rate presets
- Instant plain-text & CSV job breakdown share for shop-floor validation

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`vectorquote_pro_monthly`): `$6.99/mo`
  - Annual Subscription (`vectorquote_pro_yearly`): `$49.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`vectorquote_pro_lifetime`): `$79.99`
- **Pro Features:**
- Gemini 2.5 Flash napkin-sketch/blueprint photo & RFQ spec parser into structured quote parameters
- Multi-device shop quote & machine-profile sync via Google Sign-In & Cloud Firestore
- Client-ready branded PDF fabrication quote & cleaned-contour DXF/CSV job packet export
- Multi-part batch nesting estimator, historical quote margin analytics & custom material tiers
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal shop sketch / engineering drawing photo & RFQ email screenshot analyzer via Gemini 2.5 Flash producing structured JSON dimensions, hole counts, material grade, and tolerance notes for instant rough quoting.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`dxf_quotes`, `machine_profiles`, `material_rate_tables`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `app-security-audit`
- `android-qa-testing`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-dxf-parse-inspect.yaml`
- `.maestro/02-kerf-machine-time-quote.yaml`
- `.maestro/03-pro-pdf-quote-bundle.yaml`
