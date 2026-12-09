# Version 2.3 schema extension
The earlier ERD remains the historical design reference. The deployed implementation is Cloud Firestore, not SQL.

- Existing `materials` document: optional `leadTimeDays` integer 0–365 (default 3); optional `coverageDays` integer 1–365 (default 7). Legacy documents still work.
- New `milestones` document: generated document ID; `projectId` references `projects`; `contractorId` references `users` UID; `title` string; `stage` string enum; `weight` integer 1–100; `plannedDate` ISO date string; `status` Pending or Completed; `actualDate` empty or ISO date; `createdAt`, `updatedAt` timestamps.
- Project health scores, budget forecasts, and alerts are calculated from existing documents when opened/refreshed; no new scores/alert collection is required.
- Site photos stay in app-private local storage, scoped by UID and project ID; timeline matches photo stage labels. No cloud image collection for the new gallery.
