# BuildTrack 2.3 — Decision Support and Regression Test Checklist

Use only the **separate testing Firebase project**. Keep original code and Firestore rules safe.

## Setup and build

- [ ] Extract the ZIP to a new project folder.
- [ ] Copy the working testing project's `google-services.json` into `AndroidApp/app/`.
- [ ] In Android Studio, open `AndroidApp`, complete Gradle Sync and run `:app:assembleDebug`.
- [ ] Run `:app:testDebugUnitTest`, then `:app:lintDebug`.
- [ ] Run app on emulator or physical Android device; note any red Logcat lines.

## Screens and UI (visual target: orange / white construction dashboard)

- [ ] Welcome page has orange gradient and clear actions.
- [ ] **Login and Registration visually match the previous version**; account creation/login still work.
- [ ] Contractor Dashboard loads after sign-in, with visible orange hero, average progress and mini chart.
- [ ] Stats show *actual* active project, worker, spending and alert counts. Empty states don't crash.
- [ ] A project with no local cover photo displays the illustrated placeholder; saved local cover photo replaces it.
- [ ] Bottom tabs: Home scrolls to top; Projects opens list; Materials opens project inventory; Account opens dialog.
- [ ] With multiple projects, the Materials tab offers a project chooser; the bell shows alerts for all active/planned/delayed projects.
- [ ] Open a project card, Project Details groups actions into clearly labeled sections.
- [ ] Project list and expense cards render correctly on a small emulator (e.g., ~360dp width).
- [ ] Rotate device and return to dashboard; no navigation crash or disappearing saved Firestore data.

## Existing features (must not regress)

- [ ] Register + Login + Logout; contractor role verified.
- [ ] Create project; edit name, budget, dates, status and completion.
- [ ] Add expense; remaining budget updates; receipt image preview if applicable.
- [ ] Add material and Stock In/Out; no negative stock accepted.
- [ ] **Bricks demo:** quantity 20, minimum 10, planned daily use 5. Simulate twice: 20→15→10, then see low-stock alert/notification if allowed.
- [ ] Check `stock_transactions` and Firestore `materials` reflect the demo.
- [ ] Site photo gallery: select image, caption, stage, cover photo, reopen; verify dashboard and Project Details show cover image.
- [ ] Worker list, daily attendance, QR attendance, payroll, tasks, site progress, suppliers, purchases, reports, staff invitations still open and save test records.
- [ ] Check that local photo gallery continues working *without* Firebase Storage or billing.

## Submission safety

- [ ] Run the final build on your real phone or emulator.
- [ ] Review latest Firebase Security Rules against the **testing** Firebase project before publishing changes. Version 2.3 requires the new milestone and material field rules.
- [ ] Don't delete the prior working BuildTrack project or uninstall the existing app if it contains irreplaceable local photos.
- [ ] Preserve AI disclosure and prepare the demo video/screenshots.

For failures, capture **screen name, action, observed error, expected behavior, and Logcat**. A successful XML parse alone cannot guarantee an APK builds or that Firebase rules work.

## Decision-support tests (new)

- [ ] Set a test project budget to 500000 and completion to 40%; record expenses totaling 300000. Project intelligence shows estimated cost 750000 and potential overrun 250000. With zero completion, the forecast is unavailable rather than dividing by zero.
- [ ] Add Cement with stock 100, minimum 25, daily usage 15, lead time 3, coverage 7. Save and reopen. Reorder point 70, 2 days to reorder, 5 days to minimum, 7 days to exhaustion; order recommendation 75 for immediate placement, assuming no outstanding orders. Simulate twice: 100→85→70. Reorder alert appears in the notification center.
- [ ] Separate Bricks demo: 20 pieces, minimum 10, usage 5. Simulate twice; 20→15→10; threshold alert. No repeated threshold alert on every subsequent deduction; stock cannot go below zero. Allow notifications on Android 13+.
- [ ] Mark workers Present / Half Day / Absent; fully marked roster yields equivalent attendance using 1 / 0.5 / 0. Incomplete roster is labelled unavailable; no invented attendance.
- [ ] Add two milestones with relative weights 30 and 70. Complete only the 30-weight milestone: weighted completion 30%. Reopen: returns to 0%. Mark complete again, apply milestone % to project and verify actual project progress is 30%.
- [ ] Planned date is shown alongside actual date. An unfinished milestone with a past planned date triggers an overdue warning. Test edit persistence.
- [ ] Save two device-local site photos with different stages/captions; use Compare before & after photos to select the earlier and later images. Milestone cards show matching stage photos on the same device. No Cloud Storage dependency.
- [ ] Open dashboard bell. Verify alerts across multiple projects, excluding completed/archived projects. Open individual project alerts and compare with project intelligence. Refresh after changing records.
- [ ] Export the enhanced report PDF; open the resulting PDF using a viewer and inspect budget, forecast, health, schedule, attendance, milestones, recommendations and available photo pages. Text is wrapped. Up to 12 local photo pages are exported.
- [ ] Security regression: test on two contractors and invited worker/supervisor accounts. A contractor must not see another contractor's milestones or data; staff cannot write new contractor milestones or settings. Test using Firebase Emulator Suite or Rules Playground where possible.

All device and Firebase steps above remain to be performed; offline calculation tests are not a replacement for integration testing.
