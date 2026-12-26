# StepUp 8→30 — Progressive Study Timer (Android Kotlin + Jetpack Compose)

Implements the progressive study ladder strategy:
- Start at **8 minutes** (low-friction first session)
- Add **+1 minute** per session (`8, 9, 10, ..., 30`)
- Completing all **23 sessions** totals **437 minutes (7 hours 17 minutes)** of focused study
- Includes optional short breaks, bilingual English/Arabic strings, vibration/notification alerts, and customizable ladder settings.

## Build the APK in Android Studio
1. Unzip `ProgressiveStudyTimer_Android.zip` and open the folder in **Android Studio** (Ladybug or newer, JDK 17).
2. Let Gradle sync finish automatically.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Android phone and install it (or use **Build → Generate Signed Bundle / APK** for a release APK).
