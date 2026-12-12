# FITPULSE AI — Kotlin & Jetpack Compose Android Application

**Tagline:** *Train Smarter. Recover Better. Stay Consistent.*

FITPULSE AI is a complete, modern, AI-powered fitness, workout, nutrition, pose-analysis, and recovery management Android application built in **Kotlin + Jetpack Compose (Material 3)** with **Firebase Authentication**, **Google Sign-In (Android Credential Manager)**, **Cloud Firestore (18 collections)**, **Room local-first persistence**, **CameraX + ML Kit Pose Detection**, and **Gemini AI** integration.

---

## Key Features Implemented

### 1. Visual Identity, Custom Logo & Animated Splash Screen
- **Dark Neon Fitness Theme** (`#10151D` main background, `#151E28` secondary, `#202A35` cards, `#C6FF5E` neon lime accent, `#34404D` borders) plus **Light Mode** and **System** theme switching.
- **Custom FITPULSE AI Vector Logo** (`ic_fitpulse_logo.xml` adaptive launcher icon + live Compose Canvas `FitPulseLogo` with pulsing neon aura and ECG trace).
- **Animated Splash Screen** with expanding telemetry rings, spring crest entrance, live-drawing ECG pulse waveform, and smooth navigation transition.
- **Responsive 11-Module Navigation**: Collapsible left sidebar on tablets/wide screens and bottom bar + drawer on phones, plus top-bar Notifications sheet, Global Quick-Actions sheet, and Profile menu.

### 2. Authentication & 7-Step Onboarding
- Welcome, Sign Up, Email/Password Login, **Google Sign-In (Credential Manager + Firebase Auth)**, Forgot Password, Reset Password, Email Verification, Logout, Account Deletion, and Guest Demo mode.
- **7-Step Guided Onboarding**: Personal profile, experience level, training preferences, fitness goals, **Equipment** (Full Commercial Gym, Local Gym with selectable machines/free weights, Dumbbells, Resistance Bands, Pull-up Bar, Bodyweight, Custom gear), training availability, and personalized summary.

### 3. Dashboard & Guided Start Workout Flow
- Live stats computed strictly from stored database records (no permanently hardcoded fake metrics).
- **Interactive Start Workout Wizard**:
  1. Readiness Check (Energy, Fatigue, Soreness, Pain flag)
  2. Single or Multiple Body Part Selection
  3. Full matching exercise checklist -> Launches Active Workout!

### 4. AI Workout Generator & Complete Workout CRUD
- Generates workouts using **Gemini AI** (when `GEMINI_API_KEY` is configured) with an honest **FitPulse Offline Adaptive Engine** fallback.
- Regenerate, Replace Individual Exercise, Edit Sets/Reps/Rest, Save to Database, and Launch directly into the **Active Workout Screen** (live timer, automatic rest countdown, per-set weight/reps editing, previous best lookup, pause/resume, and Completion Summary with PRs).
- Full Create/Read/Update/Delete for custom routines, custom exercises, workout logs, and individual sets with confirmation dialogs.

### 5. On-Device AI Exercise Form Checker (CameraX + ML Kit)
- Supports **Push-ups, Squats, Lunges, Shoulder Presses, and Planks**.
- Live CameraX preview + real-time Compose Canvas **Pose Skeleton Overlay**, joint angle readout, rep counter / hold timer, and conservative movement cues.
- **100% On-Device**: Camera frames are processed locally via ML Kit Pose Detection and never recorded or uploaded. Displays a clear approximate-technique safety notice.

### 6. Nutrition, AI Food Capture, Pakistani Food Database, BMI, BMR/TDEE & Hydration
- **Food Diary**: Breakfast, Lunch, Dinner, Snacks, animated calorie ring, macro donut chart, Fiber & Sugar totals, 7-day calorie chart, and full CRUD.
- **Global + Pakistani Food Database**: Built-in searchable foods across all 9 categories including *Whole Wheat Roti, Tandoori Chapati, Steamed Basmati Rice, Tarka Daal Masoor/Chana, Chicken Karahi, Chicken Biryani, Lahori Chana, Dahi, Aloo Paratha, Seekh Kabab, Haleem, Lassi, Chai, Boiled Eggs*, and custom food creation.
- **AI Food Image Capture**: Camera/Gallery capture -> Gemini Vision estimation (when API key configured) -> **Editable Review & Confirmation screen** (never auto-saves unconfirmed estimates).
- **BMI Calculator**: `BMI = Weight (kg) / Height (m)^2` with adult WHO references and strict **under-18 pediatric safety** (never applies adult BMI categories to minors).
- **Calorie & Energy Estimator**: Mifflin-St Jeor BMR & TDEE with activity assumptions, and **under-18 safety** (hides restrictive calorie-deficit targets for minors).
- **Hydration Tracker**: Quick-add presets, custom ml input, 7-day chart, personal target customization, and optional hydration reminders.

### 7. GymGPT AI Coach, Recovery, Skill Tree, Analytics, Calendar, Achievements & Weekly AI Report
- **GymGPT**: Persistent chat history, opt-in user context sharing toggle, suggested prompts, and clear non-medical disclaimer.
- **Recovery & Fatigue Monitoring**: Daily readiness check-in, pain/injury safety cap (never encourages training through pain), and readiness history chart.
- **Progressive Overload & Skill Tree**: 8 interactive categories (*Push-ups, Pull-ups, Squats, Planks, Core, Grip, Mobility, Strength exercises*).
- **Analytics & Weekly AI Report**: 7D / 30D / 90D / All Time ranges, volume & per-exercise strength charts, PRs, and real-data weekly summary.
- **Workout Calendar**: Daily, Weekly, Monthly views, full CRUD, rescheduling, reminders, and AI schedule recommendations.
- **Achievements, Profile & Settings**: Dynamic badges, Theme toggle, Notification & Privacy controls, **JSON Data Export**, Change Password, Logout, and Account Deletion.

---

## Setup Instructions

### 1. Connect Your Firebase Project (`fitpulse-ai-16db5`)
1. Open your Firebase Android app settings:
   `https://console.firebase.google.com/project/fitpulse-ai-16db5/settings/general/android:com.fitpulse.ai`
2. Add your debug/release **SHA-1** fingerprint in Firebase Project Settings (required for Google Sign-In):
   ```bash
   ./gradlew signingReport
   ```
3. Download **`google-services.json`** and save it to:
   ```
   app/google-services.json
   ```
   *(See `app/google-services.json.template` for reference. `app/build.gradle.kts` automatically applies the `com.google.gms.google-services` plugin as soon as `app/google-services.json` exists!)*
4. In Firebase Console:
   - Enable **Authentication → Email/Password** and **Google**.
   - Create a **Cloud Firestore** database and deploy `firestore.rules` from this repository root.

### 2. Google Sign-In OAuth Client IDs (`my-project-495414`)
The Google OAuth Client IDs are pre-configured in `local.properties` and `res/values/strings.xml`:
- Web Client ID (`GOOGLE_WEB_CLIENT_ID`): `305410850514-pibbr45ce7u0n18sa0g5l7q8aamnlmsp.apps.googleusercontent.com`
- Android Client ID (`GOOGLE_ANDROID_CLIENT_ID`): `305410850514-lkrg5a0cft022sv9qgpnoaos23m9e773.apps.googleusercontent.com`

*(Note: Ensure the Web Client ID used in `GOOGLE_WEB_CLIENT_ID` is the Web Application OAuth client associated with your Firebase project's Google Auth provider.)*

### 3. Optional: Enable Live Gemini AI (Workout Gen, GymGPT, Food Photo Vision)
Add your Gemini API key to `local.properties` (never commit real keys):
```properties
GEMINI_API_KEY=your_gemini_api_key_here
```
Or enter it at runtime inside **Settings → Firebase & Gemini AI Configuration**. Without an API key, FITPULSE AI transparently runs its local adaptive workout and coaching engines without pretending cloud AI is active.

### 4. Build & Run
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug
```
The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`
