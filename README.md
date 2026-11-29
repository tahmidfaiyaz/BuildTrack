# BuildTrack

**An Android-Based Construction Project, Workforce, Expense & Material Management System**

**Course:** CSE489 — Mobile Application Development  
**Project type:** Individual undergraduate Android application  
**Current deliverable:** Milestone 2 — Authentication + three core modules  
**Platform:** Android (Kotlin and XML)  
**Backend:** Firebase Authentication and Cloud Firestore

## Overview

BuildTrack helps construction contractors organize project information, record and monitor expenses, and track material stock. The Milestone 2 implementation focuses on the **contractor** role and includes working registration/login, project management, expense management, and material inventory. Other originally proposed modules are planned for later development and **are not presented as completed**.

## Implemented features (Milestone 2)

### 1. User authentication and contractor dashboard
- Register contractor accounts with email/password using Firebase Authentication.
- Store contractor profiles in Cloud Firestore (`users`).
- Log in, display the contractor's name, and log out.
- Navigate between the contractor dashboard and project screens.

### 2. Construction project management
- Create a project with name, location, budget, start date, and end date.
- View a contractor-specific project list using `RecyclerView`.
- Open project details, including status and completion percentage.
- Edit project information, status, and completion percentage.
- Store projects under the `projects` Firestore collection.

### 3. Expense management
- Add a dated expense with category, description, and whole-taka amount for a selected project.
- View that project's expense history in a `RecyclerView`.
- Calculate total recorded spending and remaining project budget.
- Show an overspending warning when the remaining budget is negative.
- Store expense documents in the `expenses` collection.

### 4. Material inventory management
- Create project-specific materials with units, quantity, and minimum stock threshold.
- View inventory and stock warnings.
- Record **Stock In** and **Stock Out** operations.
- Update stock with Firestore transactions to reduce lost updates in concurrent adjustments.
- Prevent stock from becoming negative.
- Store material documents in the `materials` collection.

## Architecture and data flow

- **UI:** Kotlin `AppCompatActivity` classes and XML layouts.
- **Navigation:** Android `Intent` transitions, passing `projectId` and, when necessary, `materialId`.
- **Authentication:** Firebase Authentication.
- **Persistence:** Firebase Cloud Firestore.
- **Lists:** `RecyclerView` with Kotlin adapters and data classes.
- **Live updates:** Firestore snapshot listeners for project, expense, and inventory screens.
- **Stock updates:** Firestore transactions.
- **Access control:** Firestore Security Rules restrict data access by authenticated contractor ownership.

```
Contractor Dashboard
    └── My Projects
          └── Project Details
                ├── Edit Project
                ├── Add Expense
                ├── View Expenses & Budget
                └── Manage Materials
                      ├── Add Material
                      └── Select Material → Stock In / Stock Out
```

## Main Firestore collections

| Collection | Purpose | Important fields |
|---|---|---|
| `users` | Contractor profiles | `uid`, `fullName`, `email`, `role` |
| `projects` | Construction projects | `contractorId`, `name`, `budget`, `status`, `completionPercent` |
| `expenses` | Project-level spending | `projectId`, `contractorId`, `category`, `amount`, `expenseDate` |
| `materials` | Project-specific inventory | `projectId`, `contractorId`, `name`, `unit`, `quantity`, `minimumStock` |

Project remaining budget is computed from the project budget and matching expense records; it is not stored as a separate mutable value.

**Schema note:** The traditional SQL-style ERD in `Schema/` is a design deliverable from Milestone 1. The working Milestone 2 application uses Cloud Firestore, a document database, rather than a deployed SQL database. The ERD illustrates the larger intended system, not a claim that all listed tables are already implemented.

## Repository structure

```text
BuildTrack/
├── AndroidApp/                 # Android Studio / Gradle project
│   ├── app/src/main/java/com/example/buildtrack/
│   ├── app/src/main/res/layout/
│   ├── app/google-services.json
│   ├── gradlew
│   ├── gradlew.bat
│   └── ...
├── Schema/
│   ├── BuildTrack_Traditional_SQL_ERD.dbml
│   └── CSE 489 Version 3.png
├── Wireframes/
│   ├── BuildTrack_Android_Wireframes.pdf
│   └── Navigation_Flow.pdf
├── Doc/
│   ├── AI_Declaration.txt
│   └── prompts.txt
└── README.md
```

## Running the Android application

1. Clone this repository and open the `AndroidApp` folder in Android Studio.
2. Allow Gradle to sync. Use an installed Android SDK compatible with the project's Gradle configuration.
3. Verify that `AndroidApp/app/google-services.json` matches the Firebase project you intend to use.
4. In Firebase Console, enable **Email/Password** under Authentication and create a **Cloud Firestore** database.
5. Publish the project's tested Firestore Security Rules. **Rules configured in Firebase Console are not automatically exported by cloning this GitHub repository.** Do not use unrestricted rules for testing.
6. Run the `app` configuration on an Android emulator or physical device with Internet access.
7. Register or log in using a test contractor account. Create a project before recording expenses or materials.

**Dependencies currently used:** Firebase BoM `34.19.0`, Firebase Authentication, Firebase Firestore, and AndroidX RecyclerView `1.4.0`. See `AndroidApp/app/build.gradle.kts` for the full configuration.

Do not commit personal passwords, private signing keys, service-account JSON files, or user-specific SDK settings. The Android `google-services.json` file is client configuration; actual access is governed by Firebase authentication and security rules.

## Manual testing summary

The application has been tested on an Android emulator for the following workflows: registration/login, project creation/view/edit, expense creation/list/budget calculation, material creation, Stock In, Stock Out, low/out-of-stock warnings, and Firestore persistence. This is a **manual test summary**, not a claim that automated tests or a production security audit have been completed.

See the accompanying milestone checklist for detailed verification cases. Any outstanding cases should be re-tested before submission.

## Known limitations and future work

- This milestone supports the contractor role; supervisor and worker workflows are future work.
- Material stock changes are not yet recorded in a separate immutable transaction-history collection.
- Stock In does **not** automatically create an expense, and Add Expense does **not** update material stock.
- Permanent project deletion, expense editing/deletion, supplier management, receipt uploads, payroll, attendance, QR attendance, and advanced analytics are outside the implemented Milestone 2 scope.
- Inventory supports whole-unit quantities; fractional units and additional auditing are potential improvements.
- Firestore read access, offline behavior, transaction retries, and data validation should be tested further for production use.

## AI assistance disclosure

ChatGPT was used substantially during planning, database and wireframe preparation, Kotlin/XML implementation, Firebase configuration, debugging, security-rule drafting, and manual-test planning. See [`Doc/AI_Declaration.txt`](Doc/AI_Declaration.txt) and [`Doc/prompts.txt`](Doc/prompts.txt). The student remains responsible for reviewing, understanding, testing, and presenting the submitted work.
