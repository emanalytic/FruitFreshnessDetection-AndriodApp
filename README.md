# AI-Based Fruit Freshness Detection on Android

Kotlin + Jetpack Compose + MVVM, with a simple three-layer structure.

## Status
Setup + Step 2 + Step 3 complete (Firebase Auth, Room user cache, role-based UI,
Firestore rules, CameraX capture, Android Photo Picker).
**No real model yet.** Prediction screens are labelled DEMO. All model work is
behind `[MODEL PLACEHOLDER]` markers and will be added later.

Following the project prompt where it differs from the SRS:
- Freshness categories: **Fresh / Rotten (2)**.
- Roles: **Consumer / Admin**; role read from Firestore, never set by the user.

## Layers
```
app/src/main/java/com/eman/fruitfreshness/
├── MainActivity.kt                 # UI host: theme + navigation
├── FruitFreshnessApp.kt            # Application: Firebase init
├── ui/
│   ├── theme/                      # Material 3 colors + typography
│   └── navigation/                 # Routes, bottom bar, NavHost
├── logic/
│   └── predictor/                  # Prediction interface + result models (ViewModels later)
└── data/                           # Room, Firestore, repository (later steps)
```

## Verified build
`./gradlew assembleDebug` succeeds and produces `app/build/outputs/apk/debug/app-debug.apk`
(31.9 MB with `google-services.json` applied) using JDK 17, Gradle 9.6.0, AGP 9.5.3,
SDK Platform 37.2, Build Tools 36.0.0.
Runtime UI has not yet been exercised on an emulator/device from this environment.

## Firebase connection (required before login/register works)
1. In Firebase Console (`https://console.firebase.google.com`) open your project
   (`fruitfreshnessapp-855bc`) → **Project settings → Your apps**: package must be
   `com.eman.fruitfreshness`, with `app/google-services.json` downloaded into the app module.
2. **Build → Authentication → Sign-in method → Email/Password → Enable**.
3. **Build → Firestore Database → Create database** (start in **production mode**).
4. **Firestore Database → Rules → Edit**: paste the contents of `firebase/firestore.rules`
   and click **Publish**. (CLI equivalent: `firebase deploy --only firestore:rules`.)
5. Register a normal account in the app → it is created with `role: "consumer"`.
6. To make the first Admin, open **Firestore Database → Data → users → {your uid}**
   and manually change `role` from `"consumer"` to `"admin"`. The app can never do this.

Until `app/google-services.json` is added, the google-services Gradle plugin is skipped
and the app still builds and runs without Firebase calls.

## Versions (verified Dec 2026)
AGP 9.5.3 · Gradle 9.6.0 · Kotlin 2.5.0 · KSP 2.3.16 · compileSdk 37.2 · targetSdk 37 · minSdk 26 ·
Compose BOM 2026.12.00 · Firebase BoM 35.3.0 · CameraX 1.7.0 · Room 2.8.5 ·
WorkManager 2.12.0 · Navigation Compose 2.10.2 · Coroutines 1.10.2

AGP 9.5 has **built-in Kotlin support**, so the old `org.jetbrains.kotlin.android`
plugin is intentionally not used. `org.jetbrains.kotlin.plugin.compose` 2.5.0
aligns the Kotlin Gradle plugin version.

## Build order
Day 1 setup & Firebase ✅
Day 2 Room, registration, login, roles, security rules ✅
Day 3 Home, CameraX, Photo Picker ← **current**
Day 4 DEMO predictor, result screen
Day 5 History, filters, stats, offline sync
Day 6 Admin & Help
Day 7 Testing & fixes
[MODEL PLACEHOLDER: model schedule and integration]
