# BuildTrack 2.3 — Firestore data model

The final schema diagram represents 14 top-level Firestore collections, verified against `Firebase/firestore.rules`. Firestore document IDs are metadata; logical references are strings, not SQL foreign keys.

```mermaid
erDiagram
  users ||--o{ projects : "contractorId"
  projects ||--o{ invites : "projectId"
  projects ||--o{ workers : "projectId"
  projects ||--o{ expenses : "projectId"
  projects ||--o{ materials : "projectId"
  projects ||--o{ milestones : "projectId"
  projects ||--o{ attendance : "projectId"
  projects ||--o{ payroll_payments : "projectId"
  projects ||--o{ tasks : "projectId"
  projects ||--o{ progress_updates : "projectId"
  projects ||--o{ suppliers : "projectId"
  projects ||--o{ material_purchases : "projectId"
  projects ||--o{ stock_transactions : "projectId"
  workers ||--o{ attendance : "workerId"
  workers ||--o{ payroll_payments : "workerId"
  workers o|--o{ tasks : "assignedWorkerId"
  materials ||--o{ material_purchases : "materialId"
  materials ||--o{ stock_transactions : "materialId"
  invites o|--o| users : "inviteId"
  projects o|--o{ users : "staff projectId"
  workers o|--o| users : "staff workerId"
```

All project-scoped records also contain `contractorId`, used for ownership validation. Supervisor and worker user profiles contain a project assignment, contractor ID, invitation ID and worker ID (empty for supervisors). A claimed invitation adds `claimedBy` and `claimedAt`.

The purchase records store `supplierName` as a string; there is no supplier-ID foreign key. Payroll totals, project health, budget forecasts, alerts and reports are calculated, not stored as separate collections. Site gallery data lives in device-private files; legacy progress images and optional expense receipt thumbnails can be stored as Base64 fields in Firestore.

See [Final schema diagram](BuildTrack_Final_Firestore_Schema.svg) for the field-level schema.
