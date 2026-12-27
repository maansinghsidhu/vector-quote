# Privacy Policy — VectorQuote

**Effective Date:** December 27, 2026  
**Developer:** Northfield Software LTD (89 Queens Head Road, Birmingham, UK)  
**Contact:** maanindersinghsidhu@gmail.com  
**Package ID:** `com.northfield.vectorquote`

## 1. Offline-First & Local Processing
VectorQuote parses `.dxf` and `.svg` files, computes machine cycle times, and stores saved fabrication quotes locally on your device using Room and DataStore. Core quoting requires no account, no login, and zero advertisements.

## 2. Permissions
VectorQuote requests **zero sensitive runtime permissions** (no camera, location, contacts, or broad storage permissions). File imports use Android's system Storage Access Framework and Photo Picker.

## 3. Optional Cloud Sync & AI Blueprint Analysis
- **Optional Google Sign-In & Cloud Firestore:** If you opt in via Settings, your shop quotes are synced privately under your authenticated user record (`/users/{uid}/...`) in our tenant-isolated Firebase project (`fleet-03-maani`, database `vector-quote`). You may sign out or stop syncing at any time.
- **AI Blueprint Estimator (Pro):** When you submit a sketch image or RFQ text note for AI dimension estimation, that payload is sent securely via Firebase AI Logic (`gemini-2.5-flash`) solely to return structured quote parameters.

## 4. Purchases
In-app subscriptions and lifetime unlocks are processed securely through Google Play Billing. We do not collect or store payment card details.

## 5. Data Deletion & Support
To request deletion of optional cloud-synced records or ask privacy questions, contact `maanindersinghsidhu@gmail.com` or visit `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vector-quote`.
