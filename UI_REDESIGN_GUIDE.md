# BuildTrack 2.2 — UI walkthrough

## The visual reference

This native Android redesign follows the chosen mobile construction UI concept: intense orange at the top, warm golden gradient lower down, large rounded off-white content cards, crisp black/white typography, and a fixed icon-based bottom navigation. Layouts respond to the Android device width and remain vertically scrollable.

## Screen-by-screen

1. **Welcome (`activity_main.xml`)** — orange gradient, original offline architectural illustration, clear entry actions. Login/Registration screens themselves stay unchanged.
2. **Contractor Dashboard (`activity_contractor_dashboard.xml`)** — live progress percentage and graph, orange hero card, stats, project cover/illustration cards, four-tab bottom navigation, quick actions and notifications button. Counts and progress are **real Firestore data**, not fake demo metrics. The chart draws the recent project completion percentages; empty state shows a placeholder illustration.
3. **Project List (`activity_projects.xml`, `item_project.xml`)** — warm section header and rounded project summary cards.
4. **Project Details (`activity_project_details.xml`)** — site cover or original architecture illustration, budget/status/progress card, grouped actions for Materials & Budget, Site Progress, People & Operations, project administration.
5. **Expenses (`activity_expenses.xml`, `item_expense.xml`)** — budget/spending split cards, remaining budget, orange add-expense action and clean expense records.
6. **Inventory (`activity_inventory.xml`, `item_material.xml`)** — smart inventory overview; per-material stock bar, minimum, daily use and forecast; controls for stock adjustment and simulation remain working.
7. **Daily Consumption (`activity_material_usage.xml`)** — stock forecast and distinct orange Demo Mode with Simulate Next Day.
8. **Site Photos / Workers / Attendance / QR / Payroll / Tasks / Suppliers / Reports** — common `UiKit.root`, input fields, rounded action buttons, cards, helper headings, and consistent warm styling. Their business logic is unchanged.

## Source of reusable UI

- `PremiumUi.kt`: colors and styles for dynamic Android views; deliberately never invoked from Login/Register.
- `UiKit.kt`: shared premium native UI elements for project-scoped screens.
- `ProgressSparkView.kt`: Canvas chart with dynamic Firestore completion values.
- `ConstructionSketchView.kt`: original device-rendered blueprint illustration, used only when a user photo is not available.
- `res/values/premium_colors.xml`: shared brand palette.
- `res/drawable/pr_*.xml`: gradients, rounded shapes, vector icons and progress indicators.

## Design compromises

The source screenshot is a visual mood board, not a ready-made Android layout. The redesign reproduces its hierarchy and visual language rather than copying exact assets. The app uses Android XML/Canvas and no paid UI/image services. Some complex forms remain deliberately straightforward to preserve validation, accessibility and stability. Test on small phones; scroll where necessary.


## Version 2.3 update
The bell now opens the centralized notification center; Project Intelligence opens the new health/budget/schedule/stock analysis cards. Project Details adds Project Intelligence and Construction Timeline actions. See `DECISION_SUPPORT_GUIDE.md`. The orange styling and unchanged authentication screens carry forward.
