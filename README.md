# CutoffLock v1.0 — Zero-Cost Native Android Project

**Package:** `com.cutofflock.app` | **Target SDK:** API 36 (Android 16) | **Compile SDK:** API 37 | **Min SDK:** API 26 (Android 8.0)

Ye ek **100% free-stack**, offline-first Kotlin + Jetpack Compose Android project hai — ismein koi paid API, server, ya ad SDK nahi hai.

## Aaj hi APK kaise banayein (Windows 10)
1. **Android Studio** install / open karein (free — e.g. Android Studio Panda 4).
2. `CutoffLock` folder ko unzip karke Android Studio mein **File → Open** se kholein.
3. First Gradle Sync mein Android Studio automatically compatible Gradle Wrapper aur dependencies download karega (agar Android Studio KGP / Gradle / SDK 37 update prompt dikhaye, toh **Accept / Sync** kar dein).
4. Apna Android phone USB debugging ON karke connect karein (ya emulator start karein) aur **Run (▶)** dabayein.
5. Shareable APK ke liye: **Build → Build Bundle(s) / APK(s) → Build APK(s)**. File milegi: `app/build/outputs/apk/debug/app-debug.apk`.

## Free Distribution Options (Bina US$25 Play Console Fee)
- **Direct APK (GitHub Releases / apni website):** `app-debug.apk` ya signed release APK upload karein aur students ko link dein.
- **Google Android Developer Limited Distribution Account:** Students/teachers/hobbyists up to 50 devices par bina ID aur registration fee ke share kar sakte hain.
- **Uptodown / F-Droid:** Free listing (F-Droid sirf tab jab source code open-source license mein release ho).
- **Privacy Policy:** `docs/privacy-policy.html` ko apni GitHub Pages repo par host karein.

## Important Technical Note (Accessibility View IDs)
YouTube, Instagram, Snapchat aur Facebook kabhi-kabhi app updates mein apne internal UI view IDs badalte hain. Agar kisi phone par Shorts/Reels auto-back na ho, toh `ShortsBlockerService.kt` mein `YT_SHORTS_VIEW_IDS`, `IG_REELS_VIEW_IDS`, ya `FB_REELS_VIEW_IDS` ko Android Studio Layout Inspector ya `adb shell uiautomator dump` se update kar lein.

## Phase 2 (Baad mein add karein jab users badhein)
- **Firebase Spark Plan (no-cost):** Google Sign-In + Cloud Firestore streaks/leaderboard (`google-services.json`).
- **Monetization (`₹15/wk · ₹29/mo · ₹199/yr`):**
  - Google Play Store par jaane par **Google Play Billing Library `9.0.0`** integrate karein.
  - Agar Play Store skip karke direct APK par paise lene hon, toh **Razorpay** (₹0 setup/AMC, standard 2% + GST) consider kar sakte hain.
