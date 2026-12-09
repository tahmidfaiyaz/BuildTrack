# BuildTrack 2.3 — Smart Construction Management & Decision Support

## Upgrade summary
All six requested enhancements are implemented in source, using the existing orange design and Spark-compatible Firebase Authentication / Firestore. Login/registration Kotlin and XML files remain unchanged. This is a testing candidate, not a verified release APK. No paid AI service, Cloud Storage, Cloud Functions or new Gradle dependency has been added.

## Start here
1. Extract this package into a new folder, keep your working version intact.
2. Copy `google-services.json` from the working **testing** app into `AndroidApp/app/`. Check its project ID against the testing Firebase console.
3. Back up the active testing Firestore rules and review/publish `Firebase/firestore.rules` in the testing project only. This is required: new `milestones` collection plus optional material settings.
4. Open `AndroidApp` in Android Studio; Gradle Sync; Build, then run. Log in with your existing testing contractor account.
5. Run the tests in `TEST_CHECKLIST.md`. The old original Firebase project and data remain unchanged. If reverting to the older testing APK, keep the newer rules unless you have a specific reason to revert them; reverting rules can reject records with new fields. Do not uninstall or clear app data if you want to preserve local photos.

## Feature map
| Feature | Open from | Source |
|---|---|---|
| Project health, schedule and budget charts | Dashboard → Project intelligence OR Project Details → Project health & intelligence | InsightsActivity, ProjectInsights, DecisionMath, DecisionChartView |
| Reorder recommendation | Project → Smart inventory → select material → daily usage settings | MaterialUsageActivity, ProjectInsights, DecisionMath |
| Construction timeline | Project Details → Construction milestone timeline | MilestonesActivity |
| Before/after | Project Details → Site photo gallery → Compare before & after photos | SitePhotosActivity, SitePhotoStore |
| Central alerts | Dashboard bell (all active projects) or individual project alerts | AlertsActivity, ProjectInsights |
| PDF report | Project Details → Reports & analytics | ReportsActivity |

## Demonstration script (6–8 minutes)
- Start on premium orange dashboard. Show the live project summaries. Open one project with a cover photo.
- Explain health scoring: available components are weighted, missing indicators excluded and weights renormalized. Show the actual progress and schedule bars. Use a project with dates spanning today.
- Budget example: set budget BDT 500,000, completion 40%, expenses BDT 300,000. Forecast = 300,000 / 0.4 = 750,000; potential overrun 250,000. Check spending history for any other expenses before using those exact numbers.
- Inventory example: Cement stock 100 bags, daily 15, minimum 25, supplier delivery lead time 3 days, target coverage 7 days after delivery. Reorder point = 70; 2 days until order threshold; 5 days until minimum; 7 days until zero; suggested immediate purchase = 75 bags. Simulate next day twice, reducing stock 100→85→70. Check dashboard bell / project intelligence for reorder alert. Continue simulating until stock reaches the minimum (day 5), or use a separate Bricks example stock 20, daily 5, min 10 and simulate twice to demonstrate local Android notification. Demo action **actually deducts stock in testing Firestore**; it is not a fake animation or an unattended scheduled job.
- Create Foundation milestone weight 30 and Structure weight 70. Mark Foundation complete today. Timeline shows 30% weighted completion, planned vs actual dates. Add two gallery photos with corresponding stage labels; compare earlier and later photo. Optionally apply milestone % to the project (this updates the project completion field explicitly; it is not automatic).
- Open the bell to demonstrate real computed risks and recommendations. Export a PDF report, open it in a viewer, show photo evidence and the analytics.

## Algorithms to explain in viva
- Budget cost estimate = current recorded expenses / completion fraction. Unavailable for zero completion or zero expenses. It is a proportional-cost estimate, not a guaranteed final cost. It does not account for unrecorded commitments or nonlinear costs.
- Planned schedule progress = elapsed days / total project days × 100, clamped 0–100. The plan is assumed linear; it is not a critical path schedule. Schedule score = actual progress / expected progress, capped at 100 (100 before planned progress is due).
- Budget score = approved budget / estimated final cost × 100, capped at 100; when there is spending but no completion, score is unavailable unless approved budget is already exhausted. If progress is recorded but no spending, score is 100; ensure data are complete before relying on the score.
- Materials score = fraction of recorded materials above minimum and not yet at their reorder threshold. Materials without a configured daily rate are evaluated by current minimum only.
- Attendance score = (Present + 0.5 × Half Day) / roster × 100, once every worker's attendance for today has been recorded. Otherwise unavailable.
- Health score = 0.30×budget + 0.30×schedule + 0.25×materials + 0.15×attendance. Missing indicators are excluded; present weights are renormalized. 80+ healthy; 50–79 attention; below 50 at risk. Weights and boundaries are design choices, not construction industry standards.
- Reorder point = minimum/safety stock + daily usage × supplier lead days. Days until threshold = ceil((stock − threshold)/daily usage), floored at zero; no forecast if usage is zero and threshold not reached. Purchase now to cover safety stock plus target days after delivery, subtracting projected nonnegative arrival stock. No pending purchase orders or shortage backorders are included in this estimate.
- Weighted milestone progress = total weights completed / total configured weights × 100. Weights are relative, not required to sum to 100. The contractor explicitly applies the result to project completion. Photos link locally by shared construction-stage label, not by a remote image ID.
- Existing stock simulation uses atomic Firestore transactions and an audited stock movement. The local Android notification is attempted only when stock crosses from above minimum to at/below minimum; permission is required on Android 13+.

## Firestore changes
`materials`: optional integer `leadTimeDays` (0–365, default 3) and `coverageDays` (1–365, default 7); existing `dailyUsage`, `simulationDay`, quantity, minimum and ownership fields unchanged.

`milestones`: document fields `projectId`, `contractorId`, `title`, `stage`, integer `weight` (1–100), `plannedDate` (YYYY-MM-DD), `status` (Pending/Completed), `actualDate` (empty or YYYY-MM-DD), `createdAt`, `updatedAt`. Owner-filtered reads; validated contractor-only creation/updates under a non-archived owned project. No hard delete. The timeline allows editing and reopening.

## Honest limitations
- All new analytics are contractor-side, calculated when opened/refreshed from current records. They are heuristics, not ML or certified project risk scores.
- Central notification center displays computed current alerts; it is not a persistent read/unread push inbox. Android low-stock notifications are local device notifications triggered by stock changes. No background scheduler or paid Firebase services.
- Site photos are private device files and do not sync; no Firebase Storage. Older progress/receipt thumbnails remain part of the inherited app implementation. PDF embeds up to 12 available local gallery photos and can be shared by the user; check the report for sensitive information before sharing.
- Android source syntax and arithmetic have been checked, but full Android compilation, Firebase security-rule validation and device functionality require local testing. Do not represent these checks as a successful APK build.
