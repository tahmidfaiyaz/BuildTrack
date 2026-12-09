# Firebase setup — Spark (no billing) + safe rollback

1. Make sure you are in the **new testing Firebase project**, not `buildtrack-3a066` from the original Milestone 2 project.
2. Register an Android app with application ID `com.example.buildtrack`, or reuse the registration you already made for the testing project.
3. Download `google-services.json` for the **testing project** and put it into `AndroidApp/app/`.
4. Enable Firebase Authentication > Sign-in method > Email/Password.
5. Create a Cloud Firestore database if you haven't already.
6. In Firestore Database > Rules, COPY the currently active rules to a backup file, then paste/review/publish the supplied `firestore.rules` ONLY in this testing project.
7. Test register/login and writing a material with `dailyUsage`, `leadTimeDays`, `coverageDays` and `simulationDay` fields, then create a milestone. The updated rules are required for version 2.3. Existing records lacking the new optional fields use defaults (3-day lead time and 7-day coverage) and need no migration.
8. Do not enable Cloud Storage, Cloud Functions, Blaze billing, or Cloud Messaging for this upgrade.

The full separate test project preserves the original Firebase project's Authentication, Firestore documents and rules; switching an APK's Firebase config does not copy records from one project to another. To roll back, run your old Android project with its corresponding original `google-services.json`.

Low-stock notifications are Android local notifications triggered when the app applies a stock change crossing a threshold. Their delivery depends on system permission and notification settings. Photos from `SitePhotosActivity` are stored only inside the phone's private app files, not Firestore or Cloud Storage.
