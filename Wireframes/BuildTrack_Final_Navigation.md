# BuildTrack 2.3 — Final navigation flow

The wireframes represent the principal implemented screens; forms and secondary dialogs are abbreviated. The entry labels on each mockup describe its navigation source.

```mermaid
flowchart TD
  A[Welcome] --> L[Login]
  A --> R[Contractor registration]
  A --> J[Join team with invitation]
  R --> L
  J --> L
  L -->|Contractor| D[Contractor dashboard]
  L -->|Supervisor| S[Supervisor dashboard]
  L -->|Worker| W[Worker dashboard]
  D --> P[Projects]
  D --> C[Create project]
  D --> I[Project intelligence]
  D --> N[Alerts]
  D --> M[Inventory: select project]
  P --> X[Project workspace]
  X --> E[Expenses and budget]
  X --> EE[Record expense]
  X --> M
  X --> I
  X --> MS[Milestone timeline]
  X --> PH[Site photo gallery]
  X --> SU[Suppliers and purchases]
  X --> WO[Workers]
  X --> PAY[Payroll]
  X --> T[Tasks]
  X --> PR[Progress and notes]
  X --> RE[Reports and analytics]
  X --> INV[Invite team member]
  X --> N
  X --> ED[Edit / archive / restore]
  E --> EE
  M --> ADD[Add material]
  M --> ADJ[Stock in / out]
  M --> DAY[Daily consumption simulation]
  M --> HIST[Stock history]
  M --> PU[Purchases]
  SU --> PU
  PU --> AP[Record material purchase]
  I --> MS
  I --> RE
  MS --> PH
  WO --> AW[Add worker]
  WO --> AT[Daily attendance]
  WO --> PAY
  AT --> QR[QR attendance]
  PAY --> RP[Record payment]
  S --> TT[Team tasks]
  S --> TA[Manage attendance]
  S --> SP[Site progress notes]
  W --> TT
  W --> WA[My attendance]
  W --> WP[My wage and payment summary]
```

## Scope notes

- The contractor dashboard has Home, Projects, Materials and Account navigation.
- Team access is limited to the assigned project and role. The worker and supervisor dashboards use the same activity with role-specific actions.
- Site photos are device-local; material simulation is manually triggered; QR identifies a worker.
- Back navigation and form validation are omitted from the diagram for readability.
