# BuildTrack

BuildTrack is an Android application for construction project management and decision support. It helps contractors organize projects, monitor budgets, manage materials and workers, track construction progress, and identify potential project risks from a single platform.

Developed as an individual project for CSE489 — Android Application Development.

## Features

### Project Management
- Create, view, edit, archive and restore construction projects.
- Track project budgets, schedules, completion percentages and overall progress.
- View project summaries and key indicators through the contractor dashboard.

### Expense and Budget Management
- Record project expenses and view expense history.
- Calculate total spending and remaining budget.
- Estimate final project costs and potential budget overruns based on spending and completion.

### Smart Material Inventory
- Manage construction materials, stock additions, stock deductions and transaction history.
- Configure daily material usage, minimum stock thresholds and supplier lead times.
- Estimate stock depletion, reorder points and recommended purchase quantities.
- Simulate daily consumption and receive low-stock notifications.

### Project Intelligence
- Calculate project health using weighted budget, schedule, material availability and attendance indicators.
- Identify potential financial, scheduling and inventory risks through rule-based calculations.

### Workforce and Attendance
- Register workers and manage daily wages.
- Record attendance manually or through QR-based worker identification.
- Calculate earned wages from attendance and track payments and outstanding balances.

### Task and Progress Management
- Assign tasks to workers and monitor their completion.
- Record construction progress.
- Track weighted construction milestones and calculate project completion.

### Supplier and Purchase Management
- Maintain supplier information and record material purchases.
- Update inventory, stock history and expense records through integrated purchase transactions.

### Site Photo Gallery
- Select or capture construction site photographs and organize them by construction stage.
- Add captions, compare before-and-after photographs and set project cover images.
- Store photographs locally in private Android application storage.

### User Authentication and Roles
- Register and sign in using Firebase Authentication.
- Support contractor, supervisor and worker accounts with role-based access.
- Invite staff through one-time invitation codes.

### Notifications and Reports
- View project alerts and recommendations in a centralized notification screen.
- Generate and export PDF project reports.

## Technology Stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Android application logic |
| XML | Android user interface |
| Firebase Authentication | User registration and authentication |
| Cloud Firestore | Application data storage |
| Firestore Security Rules | Database access control |
| Android local storage | Site photo management |
| Android PdfDocument | PDF report generation |
| Android Studio | Development environment |

## Project Scope

BuildTrack uses rule-based decision-support calculations rather than machine learning. Material consumption is simulated manually, and site photographs are stored on the device rather than synchronized through cloud storage.

AI usage documentation is available in the [Doc](Doc/) folder.
