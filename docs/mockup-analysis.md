# Stage 2: Gemini Mockup Analysis

> **Inspected Source:** [`mockup/sap_basis_infrastructure_ai_operations_platform.tsx`](../mockup/sap_basis_infrastructure_ai_operations_platform.tsx) (2,568 lines, 142,544 bytes — unmodified)
> **Tech Stack Used in Mockup:** React (single-file TSX prototype), Tailwind CSS (including v4 utilities such as `shadow-xs`), `lucide-react` icons, and custom inline SVG spark area charts.

---

## 1. Mockup Inventory

| File | Size | Lines | Purpose |
| :--- | :--- | :--- | :--- |
| `mockup/sap_basis_infrastructure_ai_operations_platform.tsx` | 142,544 bytes | 2,568 | Complete single-file interactive UI/UX wireframe prototype containing design tokens, mock datasets, reusable UI primitives, all 11 pages, modals, and a built-in Design Specs drawer. |

No separate `.html`, `.css`, `.js`, or image asset files were present in `mockup/`. Because the mockup is already written in React + Tailwind CSS + Lucide React, it translates cleanly into modular React components in `frontend/src/`.

---

## 2. Design System: Colors, Typography & Surfaces

### 2.1 Color Palette
The mockup uses an enterprise Slate/Navy/Blue foundation with semantic status colors and strict color-coding for **Data Provenance** (Local Windows vs. Simulated SAP):

| Role | Tailwind Class | Hex / Value | Usage |
| :--- | :--- | :--- | :--- |
| **Sidebar Surface** | `bg-slate-900` / `bg-slate-950/50` | `#0F172A` | Fixed left navigation rail & footer strip |
| **Sidebar Border / Hover** | `border-slate-800` / `hover:bg-slate-800/80` | `#1E293B` | Dividers, inactive nav hover states |
| **Page Canvas** | `bg-slate-50` | `#F8FAFC` | Main workspace background |
| **Card & Header Surface** | `bg-white` | `#FFFFFF` | Cards, tables, sticky top header |
| **Card & Table Borders** | `border-slate-200` / `divide-slate-100` | `#E2E8F0` / `#F1F5F9` | Subtle structural borders |
| **Primary Text / Muted Text** | `text-slate-900` / `text-slate-500` | `#0F172A` / `#64748B` | Headings vs. subtitles/labels |
| **Primary Brand / Action** | `bg-blue-600` / `hover:bg-blue-700` | `#2563EB` | Active sidebar item, primary CTAs, CPU chart |
| **Local Host Telemetry Accent** | `bg-blue-50 text-blue-700 border-blue-200` | `#EFF6FF` / `#1D4ED8` | `LOCAL WINDOWS TELEMETRY` / `LOCAL HOST` badges |
| **Simulated SAP Accent** | `bg-amber-50 text-amber-800 border-amber-300` | `#FFFBEB` / `#92400E` / `#F59E0B` | `SIMULATED SAP DATA` badges, simulation banners, SAP card borders (`border-amber-300/80`) |
| **Success / Healthy** | `bg-emerald-50 text-emerald-700 border-emerald-200` | `#ECFDF5` / `#047857` | `Running`, `Active`, `Online`, `Connected`, `Successful` |
| **Warning / Degraded / PRIV** | `bg-amber-50 text-amber-800 border-amber-200` | `#FFFBEB` / `#92400E` | `Warning`, `Degraded`, `PRIV`, `Latency Warning` |
| **Critical / Failed / Error** | `bg-rose-50 text-rose-700 border-rose-200` | `#FFF1F2` / `#BE123C` | `Failed`, `Critical`, `Error`, `Stopped`, `Timeout` |
| **Info / Waiting** | `bg-sky-50 text-sky-700 border-sky-200` | `#F0F9FF` / `#0369A1` | `Waiting`, `INFO` log entries |
| **Secondary Chart Accents** | Indigo `#4F46E5`, Emerald `#059669` | — | Memory usage chart & Disk usage chart |
| **AI Output Badge** | `bg-purple-50 text-purple-700 border-purple-200` | — | AI diagnostic badge |
| **Console / Log Viewer** | `bg-slate-950 text-emerald-400` | `#020617` / `#34D399` | Script execution output modal |

### 2.2 Typography & Hierarchy
* **Primary UI Font:** `font-sans antialiased` (clean geometric sans-serif).
* **Technical / Data Font:** `font-mono` used consistently for:
  * SAP T-codes (`SM50`, `SM37`, `SM59`, `ST22`, `SM21`, `RZ10`)
  * Numeric KPIs (`34.2%`, `11.8 GB`, `310 ms`), timestamps, PIDs, SID (`S4H`), job IDs, program names, and log lines.
* **Scale:**
  * Page Titles: `text-xl sm:text-2xl font-bold tracking-tight` (Overview) or `text-xl font-bold tracking-tight` (`SectionHeader`).
  * Section / Card Titles: `text-base font-bold` or `text-sm font-bold`.
  * Table Headers & Micro-labels: `text-xs` (`12px`) and `text-[11px]` / `text-[10px]` uppercase `tracking-wider` for sidebar groups and KPI headers.

### 2.3 Radii, Elevation & Spacing
* **Cards & Panels:** `rounded-lg border border-slate-200 p-4` or `p-5` with `shadow-xs`.
* **Inner Sub-cards & Inputs:** `rounded-md` with `p-2.5` or `p-3`.
* **Buttons:** `rounded-md px-3.5 py-1.5` or `py-2 text-xs font-semibold`.
* **Status Pills:** `rounded-full px-2.5 py-0.5 text-xs font-medium`.
* **Main Canvas Container:** `max-w-[1440px] w-full mx-auto p-4 sm:p-6 space-y-6`.

---

## 3. Application Shell & Navigation Architecture

### 3.1 Layout Structure
1. **Fixed Dark Navy Left Sidebar (`w-64`, `bg-slate-900`):**
   * **Brand Header (`h-16`):** Blue `SB` square badge (`bg-blue-600`), title `SAP Basis Ops`, subtitle `AI & Infra Lab v0.1`, mobile close button.
   * **Grouped Scrollable Navigation (`NAV_ITEMS` — 11 pages across 4 groups):**
     * **OPERATIONS:**
       1. `Overview` (`overview`, hybrid)
       2. `Infrastructure Monitoring` (`infrastructure`, local)
     * **SAP LANDSCAPE (SIM)** *(has `MOCK` pill in group header)*:
       3. `SAP Environment Simulator` (`simulator`, simulated)
       4. `Work Process Monitor` (`work-processes`, simulated, badge `SM50`)
       5. `Background Jobs` (`background-jobs`, simulated, badge `SM37`)
       6. `RFC Connections` (`rfc-connections`, simulated, badge `SM59`)
     * **DIAGNOSTICS & AI:**
       7. `SAP Log Analyzer` (`log-analyzer`, simulated)
       8. `AI Troubleshooting` (`ai-troubleshooting`, simulated)
     * **ADMINISTRATION:**
       9. `Automation Center` (`automation`, hybrid)
       10. `Reports` (`reports`, hybrid)
       11. `Settings` (`settings`, system)
   * **Sidebar Footer:** `UI/UX Design Specs` drawer trigger button.
2. **Sticky Top Header (`h-16`, `bg-white border-b border-slate-200`):**
   * **Left:** Mobile hamburger menu toggle (`lg:hidden`), platform title (`SAP Basis Infrastructure & AI Operations Platform`), dark pill `LOCAL LAB` with green dot.
   * **Right:** Data provenance legend (`Host: Local Windows | SAP: Simulated (S4H)` on `xl:flex`), notification bell with unread indicator & dropdown alert popover, and user profile pill (`BA` / `Basis Admin` / `WIN-LAB-NODE01`).
3. **Sub-header Context Banner:** Compact `bg-slate-100` informational strip explaining the separation between local Windows metrics and simulated SAP telemetry.
4. **Main Workspace Canvas:** `flex-1 lg:pl-64` pushing content right of the sidebar on desktop, capped at `max-w-[1440px]`.
5. **Global Overlays:**
   * **Script Log Modal** (dark console viewer for Automation Center).
   * **Design Specs Slide-Over Drawer** (documents palette & provenance rules in the prototype).
   * **Bottom-Right Action Toast** (`bg-slate-900 text-white` with emerald check icon, auto-dismisses after 3.5s).

---

## 4. Page-by-Page Breakdown (All 11 Pages)

| # | Page | Layout & Key Sections | Interactive Elements & Tables/Charts |
| :--- | :--- | :--- | :--- |
| 1 | **Overview** | Welcome banner with 2 quick CTAs (`Analyze SAP Logs`, `AI Troubleshooter`); 4-column KPI strip (`Windows CPU`, `Windows Memory`, `Windows Disk`, `SAP Simulator Status`); 12-col split (`xl:col-span-7` Infrastructure Health vs `xl:col-span-5` SAP Environment Health); 2-col bottom row (`Recent Alerts`, `Recent Activity`). | 3 mini `SparkAreaChart` graphs (CPU, Memory, Disk); Windows Host Services table (top 4 rows); clickable SAP rows jumping to SM50/SM37/SM59; inline scenario selector dropdown; `Diagnose` buttons escalating alerts directly to AI Troubleshooting. |
| 2 | **Infrastructure Monitoring** | `SectionHeader` with timeframe switcher (`1H`, `6H`, `24H`); 4-col Host Specification strip (Hostname/OS, CPU, RAM, Uptime); 2-col large historical charts (CPU, RAM); 12-col split (`lg:col-span-4` Logical Disk Volumes progress bars + `lg:col-span-8` Windows Services Monitor table). | Timeframe toggle (`1H`/`6H`/`24H`), service search input, full Windows Services table (`Display Name`, `Startup`, `PID`, `CPU`, `Memory`, `Status`). |
| 3 | **SAP Environment Simulator** | `SectionHeader`; full-width amber warning banner (`SIMULATED SAP LANDSCAPE ACTIVE — NO LIVE SAP SERVER CONNECTED`) with 4 scenario buttons (`Normal Operations`, `High Dialog Load`, `DB Lock Contention & Update Halt`, `RFC Gateway Timeout Incident`); 3-col topology cards (System Identity, Application Instances `ASCS00` + `PAS D00`, HANA DB memory bar); Software Components table. | Scenario switcher dynamically updates Overview KPIs, instance status, HANA memory, and dialog response time; `SPAM/SAINT` software components table (`SAP_BASIS`, `SAP_ABA`, `S4CORE`, `SAP_GWFND`). |
| 4 | **Work Process Monitor (`SM50`)** | `SectionHeader` with `Refresh Table` button; 4 clickable process summary cards (`DIA`, `BTC`, `UPD`, `SPO`); dual filter bar (`Type` pills + `Status` pills: `ALL`, `RUNNING`, `WAITING`, `PRIV`); full SM50 table. | Clicking summary cards or filter pills filters table rows; `Priv` rows highlighted in soft amber (`bg-amber-50/50`). Columns: `WP`, `Type`, `OS PID`, `Status`, `Runtime`, `CPU`, `Client / User`, `Program`, `Current Action / DB Table`. |
| 5 | **Background Jobs (`SM37`)** | `SectionHeader`; status filter tabs (`All Jobs`, `Running`, `Successful`, `Failed`); full SM37 table. | Status tabs filter rows; failed jobs show inline red error snippet and an `AI Root Cause` CTA button that jumps to AI Troubleshooting preloaded with that error; non-failed jobs show `Job Log`. |
| 6 | **RFC Connections (`SM59`)** | `SectionHeader`; full SM59 destinations table. | `Test Connection` button per row (shows spinning refresh state and updates `lastChecked` and latency); failed RFCs show an `AI Fix` button jumping directly to AI Troubleshooting. |
| 7 | **SAP Log Analyzer** | `SectionHeader`; 12-col top row (`lg:col-span-5` dashed file upload dropzone + `lg:col-span-7` sample log presets & 4 severity counter tiles: `CRITICAL`, `ERRORS`, `WARNINGS`, `INFO`); filter bar (`ALL` + severity buttons + search input); log entries table. | Switch between presets (`dev_w0`, `SM21_System_Log_Export.log`), filter by severity or keyword, and click `Troubleshoot` on `CRITICAL`/`ERROR`/`WARNING` rows to jump to AI Troubleshooting. |
| 8 | **AI Troubleshooting** | `SectionHeader`; error input box with sample preset chips (`TSV_TNEW_PAGE_ALLOC_FAILED`, `RFC_COMMUNICATION_FAILURE`, `SQL_ERROR_129_HANA_ALLOC`) + `Analyze Incident` button; 12-col output (`lg:col-span-8` Technical Explanation + Ranked Probable Root Causes with confidence % + Numbered Runbook Steps; `lg:col-span-4` Relevant SAP T-Codes sidebar). | Quick-load error chips, free-text error textarea, and clickable `Open Sim →` links on `SM50` / `SM59` T-code cards that navigate directly to the corresponding simulator page. |
| 9 | **Automation Center** | `SectionHeader`; 2-column grid of playbook cards (`SCR-01` through `SCR-04`) showing source badge, status pill, description, target, last run, `View Logs` button, and `Run Script` button. | `View Logs` opens dark terminal modal with execution output; `Run Script` triggers loading state, updates `lastRun` & status, and displays a toast. |
| 10 | **Reports** | `SectionHeader` with `+ Generate Report` button; category filter pills (`ALL`, `Infrastructure Health`, `SAP Simulation`, `Log Analysis`); reports table. | Category filter + `PDF` and `CSV` export buttons per report row. |
| 11 | **Settings** | `SectionHeader`; 2-column form (`Local Windows Agent Configuration` + `Monitoring & Alert Thresholds` sliders for CPU/RAM warning %); `Save Configuration` action bar. | Hostname input, polling interval dropdown (`5s`, `10s`, `30s`), CPU & RAM range sliders (`50%–95%`), and save confirmation indicator. |

---

## 5. Reusable UI Components Inventory

### Components Already Defined in the Mockup (to Extract into `frontend/src/components/`)
1. **`Sidebar` (`Sidebar.jsx`)** — Fixed dark navy navigation rail (`w-64`), grouped links, `MOCK` badge, SAP T-code badges, mobile slide-out drawer + backdrop.
2. **`TopHeader` (`TopHeader.jsx`)** — Sticky white header bar, mobile menu trigger, `LOCAL LAB` pill, data provenance legend, alerts notification popover, user/host badge.
3. **`DataSourceBadge` (`DataSourceBadge.jsx`)** — Blue (`REAL WINDOWS DATA` / `LOCAL HOST`), Amber (`SIMULATED DATA` / `SIMULATED`), or Slate (`HYBRID LAB VIEW`) provenance pill with colored indicator dot.
4. **`StatusPill` (`StatusPill.jsx`)** — Normalized semantic status badge (`Running`/`Active`/`Online`/`Connected`/`Successful` → emerald; `Warning`/`PRIV`/`Degraded` → amber; `Failed`/`Critical`/`Error`/`Stopped`/`Timeout` → rose; `Waiting`/`Info` → sky).
5. **`SectionHeader` (`SectionHeader.jsx`)** — Standardized page title, provenance badge, subtitle, and right-aligned action/control slot.
6. **`KpiCard` (`KpiCard.jsx`)** — Standardized summary tile (label, compact provenance badge, monospace value, secondary metric, progress bar, footer metadata) — repeated across Overview & Infrastructure pages.
7. **`MetricAreaChart` (`MetricAreaChart.jsx`)** — Replaces the mockup's inline SVG `SparkAreaChart` using **Recharts** (`ResponsiveContainer`, `AreaChart`, `Area`, `CartesianGrid`, `XAxis`, `Tooltip`) while preserving the exact `#2563EB` / `#4F46E5` / `#059669` colors, dashed `#E2E8F0` gridlines, and gradient fill.
8. **`DataTable` / Styled Table Wrapper** — Consistent `bg-white rounded-lg border border-slate-200 overflow-x-auto` table pattern with `bg-slate-50` headers and `divide-y divide-slate-100` rows.
9. **`ConsoleModal` (`ConsoleModal.jsx`)** — Dark terminal output modal (`bg-slate-950 text-emerald-400 font-mono`) for Automation script logs.
10. **`ToastNotification` (`ToastNotification.jsx`)** — Fixed bottom-right status toast.

### Additional Reusable Components Needed for Production (Stages 4–10)
11. **`LoadingState` & `ErrorBanner`** — Clean skeleton/spinner states and retryable error banners for live FastAPI calls (missing in the static wireframe).
12. **`EmptyState`** — Helpful message when search/filters match zero rows or no logs have been uploaded yet.

---

## 6. Responsive Behavior Analysis

* **Desktop (`xl:` ≥ 1280px):**
  * Fixed 256px (`w-64`) sidebar permanently visible (`lg:translate-x-0`, content offset with `lg:pl-64`).
  * Top header displays full host/SAP provenance legend (`hidden xl:flex`).
  * Overview KPI grid renders 4 columns (`xl:grid-cols-4`); Infrastructure vs. SAP split renders 7/5 (`xl:grid-cols-12`).
* **Laptop / Small Desktop (`lg:` ≥ 1024px):**
  * Sidebar remains docked; Infrastructure charts and 12-col split sections (`lg:grid-cols-2`, `lg:grid-cols-12`) display side-by-side.
* **Tablet (`sm:`/`md:` 640px–1023px):**
  * Sidebar collapses off-canvas (`-translate-x-full`) and opens via the header hamburger button with a dark translucent backdrop (`bg-slate-900/50`).
  * KPI grids step down to 2 columns (`sm:grid-cols-2`), host spec strip to `grid-cols-2 md:grid-cols-4`, and header stacks cleanly (`flex-col sm:flex-row`).
* **Mobile (< 640px):**
  * Single-column stacked cards (`grid-cols-1`), compact padding (`p-4`), and **horizontal scroll wrappers (`overflow-x-auto`)** on all data tables so wide SAP tables (`SM50`, `SM37`, `SM59`, Log Analyzer, Reports) remain usable without breaking page layout.

---

## 7. Integration Notes & Gaps to Address in Stages 3–10

1. **Preserve Visual Identity, Replace Prototype Stubs:** Keep the exact Slate/Navy/Blue/Amber visual system and 11-page structure, while replacing hardcoded arrays and `setTimeout` mocks with real FastAPI endpoints and SQLite persistence.
2. **Chart Library Alignment:** Migrate `SparkAreaChart` from raw SVG to **Recharts** (already installed in `frontend/package.json`) with identical colors, gradients, and grid styling.
3. **Clear `REAL WINDOWS DATA` vs `SIMULATED DATA` Labeling:** Keep the mockup's blue vs. amber badge styling and update badge copy where needed so real Windows 11 metrics (`psutil`) and simulated SAP telemetry are unmistakable.
4. **Production Requirements Missing from Mockup (to Implement in Stages 4–10):**
   * **Infrastructure Monitoring:** Add live **Running Processes** table (`GET /api/infrastructure/processes`) alongside Windows Services, and fetch real Windows 11 host specs/CPU/RAM/disk/uptime instead of `WIN-LAB-NODE01` / `32.0 GB` mock strings.
   * **SAP Log Analyzer:** Wire real `.log`/`.txt` file upload (`<input type="file">` + drag-and-drop), SQLite **Analysis History**, and real **CSV/JSON** export downloads.
   * **AI Troubleshooting:** Connect to `POST /api/ai/troubleshoot` (rule-based engine + optional backend `OPENAI_API_KEY`), add the **Verification Checklist**, and display a clear advisory notice that AI recommendations require human verification.
   * **Automation Center & Reports:** Restrict execution strictly to allowlisted backend scripts with persisted `AutomationHistory`, and replace simulated PDF/CSV report toasts with real downloadable **CSV/JSON** reports from SQLite.
   * **No Dead Buttons:** Remove or convert any wireframe-only placeholders (such as the static Design Specs drawer or fake "Simulated Download" toasts) so every control triggers real functionality.
