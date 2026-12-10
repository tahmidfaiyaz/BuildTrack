# BuildTrack — Android Screen Transition Map
**Course:** CSE489 · **Implementation:** Kotlin + XML + Firebase · **Project:** Individual

**Screen IDs 01–18** match the current `BuildTrack_Android_Wireframes.pdf` (7 pages). **S-prefixed** screens are secondary screens still to be wireframed. The diagram is a UI navigation model, not the database ERD.

## Screen ID key
- **01:** Login
- **02:** Contractor Dashboard
- **03:** Project List
- **04:** Project Details
- **05:** Create / Edit Project
- **06:** Worker Management
- **07:** Attendance
- **08:** Expenses & Budget
- **09:** Add Expense
- **10:** Inventory
- **11:** Stock Transaction
- **12:** Payroll
- **13:** Project Tasks
- **14:** Progress Updates
- **15:** Reports & Analytics
- **16:** Supervisor Dashboard
- **17:** Worker Dashboard
- **18:** Notifications
- **S01:** Registration
- **S02:** Password Reset
- **S03:** More Menu
- **S04:** Add / Assign Worker
- **S05:** QR Scanner
- **S06:** Add Material
- **S07:** Record Wage Payment
- **S08:** Create / Edit Task
- **S09:** Task Details
- **S10:** My Attendance (read-only)
- **S11:** My Wages (read-only)
- **S12:** Profile
- **S13:** Supplier Management
- **S14:** Attendance History

## Complete button-to-screen transitions
### Authentication
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 01 Login | Log In (contractor account) | 02 Contractor Dashboard | Contractor | Role decided by authenticated account |
| 01 Login | Log In (supervisor account) | 16 Supervisor Dashboard | Supervisor | No role-picker on login |
| 01 Login | Log In (worker account) | 17 Worker Dashboard | Worker | No role-picker on login |
| 01 Login | Create contractor account | S01 Registration | Public | Registration wireframe to add · *Additional screen* |
| 01 Login | Forgot password? | S02 Password Reset | Public | Password reset wireframe to add · *Additional screen* |
| S01 Registration | Create account | 01 Login | Public | After registration / verification · *Additional screen* |
| S02 Password Reset | Send reset email | 01 Login | Public | Return after confirmation · *Additional screen* |

### Contractor hub
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 02 Contractor Dashboard | Projects (bottom tab) | 03 Project List | Contractor |  |
| 02 Contractor Dashboard | Workers (bottom tab) | 06 Worker Management | Contractor |  |
| 02 Contractor Dashboard | Inventory (bottom tab) | 10 Inventory | Contractor |  |
| 02 Contractor Dashboard | More (bottom tab) | S03 More Menu | Contractor | Secondary menu: Expenses, Attendance, Tasks, Payroll, Reports, Profile · *Additional screen* |
| 02 Contractor Dashboard | Bell icon | 18 Notifications | Contractor |  |
| 02 Contractor Dashboard | Add Expense (quick action) | 09 Add Expense | Contractor | If no project is selected, choose one before saving |
| 02 Contractor Dashboard | Attendance (quick action) | 07 Attendance | Contractor |  |
| 02 Contractor Dashboard | Assign Task (quick action) | S08 Create / Edit Task | Contractor |  · *Additional screen* |
| 02 Contractor Dashboard | View Reports (quick action) | 15 Reports & Analytics | Contractor |  |
| S03 More Menu | Expenses | 08 Expenses & Budget | Contractor |  · *Additional screen* |
| S03 More Menu | Tasks | 13 Project Tasks | Contractor |  · *Additional screen* |
| S03 More Menu | Payroll | 12 Payroll | Contractor |  · *Additional screen* |
| S03 More Menu | Reports | 15 Reports & Analytics | Contractor |  · *Additional screen* |
| S03 More Menu | Profile | S12 Profile | Contractor |  · *Additional screen* |

### Projects
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 03 Project List | View details (project card) | 04 Project Details | Contractor |  |
| 03 Project List | + Create Project | 05 Create / Edit Project | Contractor |  |
| 05 Create / Edit Project | Save Project | 04 Project Details | Contractor | Open saved project after valid save |
| 05 Create / Edit Project | Cancel / Back | 03 Project List | Contractor | Does not save modifications |
| 04 Project Details | Workers & Attendance | 06 Worker Management | Contractor | Project context carried to destination |
| 04 Project Details | Attendance | 07 Attendance | Contractor | Project context carried to destination |
| 04 Project Details | Expenses & Budget | 08 Expenses & Budget | Contractor | Project context carried to destination |
| 04 Project Details | Materials & Suppliers | 10 Inventory | Contractor | Project context carried to destination |
| 04 Project Details | Tasks | 13 Project Tasks | Contractor | Project context carried to destination |
| 04 Project Details | Payroll | 12 Payroll | Contractor | Project context carried to destination |
| 04 Project Details | Progress Update | 14 Progress Updates | Contractor | Project context carried to destination |
| 04 Project Details | Reports | 15 Reports & Analytics | Contractor | Project context carried to destination · *Additional screen* |

### Workforce
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 06 Worker Management | + Add / Assign Worker | S04 Add / Assign Worker | Contractor | Use separate Add and Assign options within sub-screen · *Additional screen* |
| S04 Add / Assign Worker | Save / Assign | 06 Worker Management | Contractor | Worker assigned to chosen project · *Additional screen* |
| 07 Attendance | Scan QR | S05 QR Scanner | Contractor | Camera/scan view · *Additional screen* |
| S05 QR Scanner | Successful scan / Confirm | 07 Attendance | Contractor | Update attendance only after server validation · *Additional screen* |
| 07 Attendance | Attendance History | S14 Attendance History | Contractor |  · *Additional screen* |
| S14 Attendance History | Back | 07 Attendance | Contractor |  · *Additional screen* |

### Finance
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 08 Expenses & Budget | + Add Expense | 09 Add Expense | Contractor |  |
| 09 Add Expense | Save Expense | 08 Expenses & Budget | Contractor | Show saved expense in list |
| 09 Add Expense | Cancel / Back | 08 Expenses & Budget | Contractor | Discard unsaved input |
| 08 Expenses & Budget | View Reports | 15 Reports & Analytics | Contractor |  · *Additional screen* |
| 12 Payroll | Record Payment | S07 Record Wage Payment | Contractor |  · *Additional screen* |
| S07 Record Wage Payment | Confirm Payment | 12 Payroll | Contractor | Write auditable payment record · *Additional screen* |

### Inventory
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 10 Inventory | + Material / Transaction | 11 Stock Transaction | Contractor | Existing screen button opens transaction form |
| 10 Inventory | Add Material (new button) | S06 Add Material | Contractor | Split original combined button into two controls · *Additional screen* |
| S06 Add Material | Save Material | 10 Inventory | Contractor |  · *Additional screen* |
| 11 Stock Transaction | Save Stock Transaction | 10 Inventory | Contractor | Purchase adds stock; usage deducts stock |
| 10 Inventory | Suppliers (new option) | S13 Supplier Management | Contractor |  · *Additional screen* |
| S13 Supplier Management | Save Supplier / Back | 10 Inventory | Contractor |  · *Additional screen* |

### Tasks & progress
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 13 Project Tasks | + Assign Task | S08 Create / Edit Task | Contractor |  · *Additional screen* |
| S08 Create / Edit Task | Save Task | 13 Project Tasks | Contractor |  · *Additional screen* |
| 13 Project Tasks | Open task card | S09 Task Details | Contractor |  · *Additional screen* |
| S09 Task Details | Update Status / Back | 13 Project Tasks | Contractor |  · *Additional screen* |
| 14 Progress Updates | Upload Photo + Save | 04 Project Details | Contractor | Use system photo picker; return to project after successful save |

### Reports & alerts
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 15 Reports & Analytics | Back | 04 Project Details | Contractor | If entered from dashboard, return to dashboard |
| 18 Notifications | Low Stock notification | 10 Inventory | Contractor |  |
| 18 Notifications | Task Reminder notification | 13 Project Tasks | Contractor |  |
| 18 Notifications | Budget Warning notification | 08 Expenses & Budget | Contractor |  |
| 18 Notifications | Payment Due notification | 12 Payroll | Contractor |  |

### Supervisor
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 16 Supervisor Dashboard | Attendance | 07 Attendance | Supervisor | Only assigned projects |
| 16 Supervisor Dashboard | Use Materials | 11 Stock Transaction | Supervisor | Usage only; no supplier administration |
| 16 Supervisor Dashboard | Add Expense | 09 Add Expense | Supervisor | Only assigned projects |
| 16 Supervisor Dashboard | Update Progress | 14 Progress Updates | Supervisor | Only assigned projects |
| 16 Supervisor Dashboard | Tasks (bottom tab) | 13 Project Tasks | Supervisor | Only assigned tasks / assigned projects |

### Worker
| From | Tap / action | Destination | Roles | Notes |
|---|---|---|---|---|
| 17 Worker Dashboard | My Tasks (Tasks tab) | 13 Project Tasks | Worker | Filter to assigned tasks, read-only or limited updates |
| 17 Worker Dashboard | Wages (bottom tab) | S11 My Wages (read-only) | Worker | Own wages only · *Additional screen* |
| 17 Worker Dashboard | View My Attendance | S10 My Attendance (read-only) | Worker | Own attendance only · *Additional screen* |
| 17 Worker Dashboard | Profile (bottom tab) | S12 Profile | Worker | Own profile only · *Additional screen* |

## Important navigation and implementation rules
1. **Project context:** The selected `projectId` is passed from Project Details to Attendance, Expenses, Inventory, Payroll, Tasks, Progress and Reports.
2. **Back behavior:** Android back returns to the previous screen, except after certain successful save operations where the app deliberately returns to the relevant list/details.
3. **Save vs navigation:** Saving attendance updates records and displays a success message; it need not open a new screen. Export PDF opens Android sharing or file saving, not a new BuildTrack page.
4. **Role permissions:** Contractors oversee their projects. Supervisors act only on assigned projects. Workers see only their own tasks, attendance and wages. Apply Firestore Security Rules in addition to UI restrictions.
5. **Screen revision:** The Inventory wireframe currently shows one combined `[+ Material / Transaction]` control. For clarity, split it into `[+ Add Material]` and `[Purchase / Use]` in the final version.
6. **Not yet drawn:** Secondary S-prefixed screens are required if you want every click to have a visible destination in the final lab submission. Prioritize Registration, Add/Assign Worker, QR Scanner, Add Material, Record Wage Payment and Task Editor.
7. **Cross-module consistency:** A material purchase can create one linked expense; payroll payments can create one linked expense. Prevent duplicate accounting when recording transactions.

## Compact lab-report flow (copy directly)
```text
Login (01)
  ├── [Log In: Contractor] → Contractor Dashboard (02)
  │     ├── [Projects] → Project List (03)
  │     │      ├── [+ Create Project] → Create Project (05) → [Save] → Project Details (04)
  │     │      └── [View Details] → Project Details (04)
  │     │               ├── [Workers] → Worker Management (06)
  │     │               ├── [Attendance] → Attendance (07) → [Scan QR] → QR Scanner (S05)
  │     │               ├── [Expenses] → Expenses (08) → [+ Add Expense] → Add Expense (09)
  │     │               ├── [Materials] → Inventory (10) → [Purchase / Use] → Stock Transaction (11)
  │     │               ├── [Payroll] → Payroll (12) → [Record Payment] → Payment Entry (S07)
  │     │               ├── [Tasks] → Project Tasks (13) → [+ Assign Task] → Task Editor (S08)
  │     │               ├── [Progress] → Progress Updates (14)
  │     │               └── [Reports] → Reports & Analytics (15)
  │     └── [Bell] → Notifications (18)
  ├── [Log In: Supervisor] → Supervisor Dashboard (16)
  │     ├── [Attendance] → (07)     ├── [Use Materials] → (11)
  │     ├── [Add Expense] → (09)    └── [Update Progress] → (14)
  └── [Log In: Worker] → Worker Dashboard (17)
        ├── [My Tasks] → Project Tasks (13, filtered)
        ├── [My Attendance] → Attendance History (S10, read-only)
        ├── [Wages] → My Wages (S11, read-only)
        └── [Profile] → Profile (S12)
```