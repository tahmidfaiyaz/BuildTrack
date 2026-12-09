# BuildTrack 2.3 — Smart Construction Management & Decision Support

**CSE489 Android app · Kotlin + XML · Firebase Authentication + Cloud Firestore · student-tested final submission candidate**

This version extends BuildTrack 2.2 Premium Orange Redesign with six integrated decision-support upgrades, retaining the native Kotlin/XML UI and existing construction management modules. See `DECISION_SUPPORT_GUIDE.md` for algorithms, demo steps, and limitations.

## Login and Registration remain unchanged

The exact previous copies of these four files are preserved **byte-for-byte**:

- `AndroidApp/app/src/main/java/com/example/buildtrack/LoginActivity.kt`
- `AndroidApp/app/src/main/java/com/example/buildtrack/RegisterActivity.kt`
- `AndroidApp/app/src/main/res/layout/activity_login.xml`
- `AndroidApp/app/src/main/res/layout/activity_register.xml`

The welcome/landing page (`MainActivity`) has been redesigned. **The actual Login and Registration screens have not.**

## UI design and functionality

**Premium orange dashboard:** orange-to-gold hero card, real average project completion, mini completion bar chart, four live summary cards (active projects, workers, spending, low-stock alerts), illustrated recent project cards and local cover photos, and fixed bottom navigation (Home / Projects / Materials / Account).

**Other screens:** a visual project list and workspace, budget/expense cards, smart material inventory cards with stock bars, daily consumption and Simulate Next Day demo, a warmer site-photo gallery, and shared card/input/button/header styles across dynamically assembled staff, attendance, payroll, tasks, progress, suppliers, purchases and reports screens. Forms use the same orange call-to-action and white input style.

**UI plumbing:** `PremiumUi.kt` (shared styling), `ProgressSparkView.kt` (real-project progress chart), `ConstructionSketchView.kt` (original offline architectural illustration), `UiKit.kt` (dynamically built screens), `res/drawable/pr_*.xml` and `res/values/premium_colors.xml`. No image hosting, proprietary font, external image URL, or new UI library is required.

**The underlying features are preserved:** project/expense/inventory flows; real Firestore stock transactions; low-stock forecasting and device alerts; worker/attendance/QR/payroll/tasks/progress/suppliers/purchases/reports; invite-based staff accounts; and local site photo storage.

## Open it safely in Android Studio

1. **Backup** the existing working BuildTrack folder. Extract this ZIP into a new folder.
2. Take `google-services.json` **from your working *testing* Firebase version** and copy it into `AndroidApp/app/google-services.json`. The public repository deliberately excludes that environment-specific file. Do not copy the config from your original Milestone 2 Firebase unless you intend to use its data.
3. Open the `AndroidApp` directory in Android Studio. Wait for Gradle Sync. This project uses the same Android application ID: `com.example.buildtrack`.
4. **Review and publish the updated `Firebase/firestore.rules` in your TESTING project only.** Back up the currently published rules first. Version 2.3 adds the `milestones` collection and optional material fields `leadTimeDays` and `coverageDays`. Existing project data does not need manual migration.
5. Run on an emulator or phone. Sign in with the testing contractor account. Open the dashboard, Projects, Inventory, Site Photos, Tasks and other modules.
6. Keep the original working APK/project available for rollback. Installing a newer build with the same application ID may update the existing application; uninstalling or clearing app data will remove device-local site photos.

**PowerShell build commands (from `AndroidApp`):**

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

## Premium navigation details

- **Home:** scrolls to dashboard overview.
- **Projects:** opens all projects.
- **Materials:** opens inventory; if more than one project exists, lets you choose one.
- **Account:** shows authenticated account and Sign out.
- **Bell:** opens the cross-project notification center.
- **Project intelligence:** opens health, schedule, inventory and budget analysis for all non-archived projects.
- **Site Photos:** project details → Site photo gallery, choose/take photo, caption/stage, set as local project cover.
- **Smart Inventory:** project details → Smart inventory → material → Daily usage & simulate day.

## No billing needed

The Firebase Authentication/Firestore integration continues to use your testing Firebase project under its free Spark quotas. The Site Photos feature saves originals/compressed copies into **private local app storage**, not Firebase Cloud Storage. These photos do **not** sync across devices. The stock demo writes Firestore stock movements but does **not** autonomously deduct a real day's usage while the app is closed.

## Verification / limitations

- Auth source/layouts preserved byte-for-byte.
- 66 XML resource/manifest files parsed successfully.
- 157 app `R.id` references all resolve to declared resource IDs.
- 39 registered Activities have matching Kotlin files.
- Six offline stock-math smoke checks passed.
- **Android Gradle assembly and on-device UI/Firebase tests have NOT run in this environment.** The Gradle wrapper could not download Gradle 9.6 (`services.gradle.org` unreachable). This ZIP is a **source testing candidate**, not a certified APK.

See `TEST_CHECKLIST.md`, `UI_REDESIGN_GUIDE.md` and `BUILD_VALIDATION.md`. Always test before final university submission.

## Final testing update — 9 December 2026

The student reported completing all eight manual testing phases, including the decision-support features, site photos, PDF reports and staff-role workflows. The tested local `SitePhotoStore.kt` includes the fix for bounds-only bitmap decoding. The source package preserves that fix. The assistant has not independently run the final APK, Gradle tasks or security tests; retain actual local test logs and screenshots for submission.

Additional 2.3 modules: weighted project health indicators, spending-to-progress budget forecasts, supplier lead-time reorder forecasts, milestone-weighted progress, local before/after photo comparisons, centralized computed alerts, and enhanced PDF reporting. See `DECISION_SUPPORT_GUIDE.md`.

Limitations: static QR identification, manual simulated stock consumption (not unattended scheduling), device-local photos, rule-based estimates, and separate payroll and expense accounting.

AI assistance: substantial AI-generated and revised code, layouts, rules and documentation; see `Doc/AI_Declaration.txt` and `Doc/prompts.txt`. Complete the declaration and confirm faculty requirements before submission.
