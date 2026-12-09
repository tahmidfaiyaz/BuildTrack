# BuildTrack — Final Project Report Draft

> **Draft only. Use the official CSE489 faculty report template for submission.** Update statements to match the features that actually pass testing.

## 1. Title
BuildTrack: An Android-Based Construction Project, Workforce, Expense and Material Management Application

## 2. Introduction and problem statement
Small construction contractors often track project budgets, worker attendance, materials, task progress and payments in separate notebooks or spreadsheets. BuildTrack is an academic Android prototype designed to consolidate those workflows on a project-by-project basis.

## 3. Objectives
- Authenticate users and restrict project information by access role.
- Track construction projects, budgets and spending.
- Maintain material quantities, stock adjustments and shortage warnings.
- Track workers, date-specific attendance and simplified wage payments.
- Record tasks, site progress, suppliers and material purchases.
- Generate usable summaries, reports and on-demand alerts.

## 4. Technology and architecture
- Kotlin, Android Activities and XML layouts
- Firebase Authentication (Email/Password)
- Cloud Firestore documents and collections with security rules
- RecyclerView for project, expense and material lists
- ZXing for local worker QR codes / barcode scanning
- Android PdfDocument for exporting a report

**Flow:** Android UI → Kotlin Activity/Adapter → Firebase SDK → Firestore collection, protected by server-side rules.

## 5. Database and design
The milestone planning diagram uses a relational-style ERD with primary and foreign-key relationships. The actual runtime uses Firestore collections. `projectId`, `contractorId`, and `workerId` are logical references. Include your real schema and wireframe figures here.

## 6. Implemented features
Describe and show screenshots of the features actually working in your test build:

- Authentication and role-specific login
- Project CRUD subset: Create, Read, Update, Archive/Restore
- Expense history and project budget calculations
- Materials inventory and stock transaction updates
- Workers and daily attendance, QR identification
- Payroll payment history and simplified earned amount
- Tasks and progress records
- Supplier contacts and material purchase workflow
- Reports and on-demand alerts
- One-time invited staff registrations (supervisor/worker)

## 7. Validation and testing
Insert screenshots and test results. Use `TEST_CHECKLIST.md`. Capture test failures and fixes honestly. Verify Firestore rules and multi-role accounts separately.

## 8. Constraints and limitations
The prototype does not implement secure expiring QR tokens or GPS validation, server-originated push notifications, production Cloud Storage media, payroll deductions/taxes, or enterprise-scale concurrency and auditing. Staff invitation and authorization must be validated in your Firebase project before relying on them.

## 9. Future work
- Firebase Storage for images and receipts
- Cloud Functions/FCM push messages
- More granular permissions and worksite approvals
- Hardened QR check-in with rotation, validation and anti-replay protections
- Advanced analytics, pagination, exports and offline reconciliation
- Reconciliation of payroll transactions and accounting controls

## 10. AI assistance disclosure
Discuss the substantial use of ChatGPT in drafting Kotlin/XML, diagrams, documentation, and debugging. Refer to `AI_Declaration.txt`.

## 11. Conclusion
Summarize demonstrated capabilities and verified test outcomes. Avoid claiming features as fully working unless you have tested them successfully.


## Version 2.3 note
The 2.3 decision-support modules and algorithm assumptions are documented in `../DECISION_SUPPORT_GUIDE.md`; this report is an earlier draft and must be updated and verified by the student before submission.

## Final decision-support implementation
Project health: weighted budget (30%), schedule (30%), materials (25%), attendance (15%); available indicators are normalized when data is missing. Budget forecast: spending divided by fractional completion, unavailable at zero progress. Inventory reorder point: minimum stock plus daily consumption times supplier lead time. Milestone progress: completed weights divided by total weights. These are heuristic calculations, not machine learning. The app provides local site photos and before/after comparisons, calculated alerts, and PDF exports. See the algorithm guide for assumptions.

The student reported all eight testing phases passed, including a photo-save fix. Add actual screenshots, build/lint output, and security-test evidence to the final report. This remains a draft, not a signed final report.
