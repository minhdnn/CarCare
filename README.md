# CarCare

An offline-first Android companion built with Kotlin and Jetpack Compose for tracking vehicle maintenance, fuel and EV charging efficiency, operating expenses, ODO checkpoints, and upcoming service notes across multiple vehicles.

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-2.7.0%20(DB%20v8)-0F9D58?style=flat-square)
![SDK](https://img.shields.io/badge/SDK-24%E2%80%9336-informational?style=flat-square)

---

## Key Features

### 1. Multi-Vehicle Garage & Safe Deletion Workflow
- **Fleet Management:** Add, edit, switch, and set a default vehicle across a multi-vehicle garage (`VehicleSwitcherSheet` & `GarageAndSettingsSheet`), each with custom plate number, specs, accent color, and ODO tracking.
- **Pre-Deletion Backup Safeguard:** Deleting a vehicle prompts a confirmation dialog that warns about data loss and provides a direct **Backup Data Now** shortcut before removal.

### 2. Gas / Diesel & Electric (EV) Powertrains with Locked Units
- **Powertrain & Unit Configuration (`VehicleUnitConfig`):** Choose powertrain (**Gas / Diesel** or **Electric EV**), currency (`VND`, `USD`, `EUR`, `GBP`, `JPY`, `AUD`, `CAD`, `SGD`), distance unit (`km` / `mi`), and energy/volume unit (`L` / `gal` / `kWh`) when creating a vehicle (locked afterward to preserve historical consistency).
- **Currency-Aware Decimal Precision:** Displays up to 2 decimal places for `USD`, `EUR`, `GBP`, `AUD`, `CAD`, and `SGD`, while keeping `VND` and `JPY` whole-number formatted.
- **Efficiency Metrics:** Computes fuel and energy economy in **L/100km**, **MPG**, **kWh/100km**, **mi/kWh**, and mixed-unit fallbacks (`L/100mi`, `gal/100km`).
- **EV-Aware Rule Seeding (`CarCareSeeder`):** Electric vehicles automatically exclude combustion-only maintenance items (engine oil, oil filter, CVT fluid, engine air filter, fuel injectors, spark plugs) while retaining EV-relevant rules (12V/HV battery, tires, brakes, coolant, wipers).

### 3. Overview Dashboard, Quick Actions & Car Care Grid
- **Hero Telemetry Card:** Displays active vehicle ODO, latest checkpoint timestamp, current-month total spend, and latest fuel/charging efficiency with quick navigation into ODO checkpoints and expense analytics.
- **Customizable Quick Actions (`CustomizeQuickActionsDialog`):** Configure and reorder shortcuts across 9 primary categories (`FUEL`, `SERVICE`, `SELF_MAINTENANCE`, `REPAIR`, `INSURANCE`, `INSPECTION`, `CAR_CARE`, `ACCESSORIES`, `OTHER`) as well as custom preset shortcuts.
- **Car Care Check-In & Batch Logging:** Tap any pinned care item for one-tap logging with instant **Undo** (`CareCheckInService`), use **Multi-Select Batch Check-In** (`BatchCareCheckInDialog`), or reorder/pin/unpin tasks (`ReorderCarCareTasksDialog`).

### 4. Fuel / Charging Analytics & Operating Cost Breakdown
- **Fuel / Charging Sub-Tab (`FuelScreen` & `FuelMeasurementCard`):** Interactive spending Canvas chart (with dashed provisional projection for open latest fill-ups based on recent pace), overall fuel/charging KPIs, and interval consumption measurement anchored between **ODO Checkpoints** (`ODO_CHECKPOINT`) or **Maintenance Milestones** (`MAINTENANCE`) via `FuelIntervalMeasurementUseCase`.
- **Operating Cost Overview (`CostAnalyticsSubTab`):** Filter by **All-Time**, **Year**, or **Month**; compare actual spending against day-prorated monthly and annual averages (`OperatingCostAnalyzer`, `ExpenseAnalyticsCalculator`); inspect category and tag breakdowns; and export CSV reports.

### 5. Expense Tags, Secondary Labels & Default Mappings
- Organize spending with structured primary **Expense Tags** (`ExpenseTagEntity`), free-form **Secondary Labels** (`ExpenseLabelEntity` + `RecordSecondaryLabelCrossRef`), and automatic default tag mappings scoped by category, shortcut, or vehicle (`ExpenseTagDefaultMappingEntity`, `DefaultExpenseTagResolver`).

### 6. Centralized Location Catalog
- Manage preferred locations inside **Settings & Data** (`LocationSettingsDialog`) across 4 categories (`GAS_STATION`, `EV_CHARGER`, `SERVICE_REPAIR`, `CAR_CARE_OTHER`)—add or remove places, reset to localized defaults, and choose or clear default locations.

### 7. Searchable History, Duplicate Guard & Data Cleanup
- **History Timeline (`HistoryScreen`):** Full-text search, category filter chips, month-grouped expense timeline, collapsible same-day Car Care rows, duplicate-entry detection (`DuplicateWarningDialog`), and full record editing (`EditRecordDialog`).
- **Zero-Cost Cleanup & 30-Day Trash (`CarCareCleanupDialog`):** Finds zero-cost Car Care records older than 1 month and moves them to a **30-day recoverable Trash bin** (`CarCareCleanupPolicy`) with restore and permanent delete controls.

### 8. Upcoming Service Notes & 30-Day Note Trash
- **Reminders Tab (`RemindersScreen`):** Maintain per-vehicle service to-do notes (`MaintenanceTodoNote`) with completion strike-through feedback and a **30-day recoverable Trash bin** (`MaintenanceTodoTrashPolicy`).

### 9. Bilingual UI, Adaptive Layout & Portable Backup (v5)
- **Runtime Localization & Theming:** Instant toggle between **Vietnamese** and **English**, independent date format (`dd/MM/yyyy` or `MM/dd/yyyy`), `System` / `Light` / `Dark` themes (`carCareColors`), and adaptive `NavigationBar` / `NavigationRail` layouts.
- **Backup v5 & CSV Export (`BackupManager`):** Storage Access Framework (SAF) JSON export/import with a pre-restore summary preview (`BackupRestoreDialog`) covering vehicles, powertrains, tasks, records (including trashed records), ODO checkpoints, tags/labels/mappings, location catalogs, quick actions, and todo notes—with backward-compatible import for legacy `v2`–`v4` backups and `"DIY"` → `"CAR_CARE"` normalization—plus zero-permission CSV export.

---

## Navigation & Screens

| Destination | Component | Responsibilities |
| --- | --- | --- |
| **Overview** | `DashboardScreen` | Active vehicle telemetry, ODO & checkpoint trigger, customizable Quick Actions, Car Care task grid, recent activity |
| **Expenses** | `FuelScreen` + `CostAnalyticsSubTab` | Segmented sub-tabs for **Fuel / Charging** (6-month chart, efficiency KPIs, interval measurement) and **Cost Overview** (prorated monthly/annual charts, category & tag breakdown, CSV export) |
| **History** | `HistoryScreen` | Full-text search, primary category chips, month-grouped timeline, grouped same-day Car Care entries, record editor |
| **Reminders** | `RemindersScreen` | Upcoming service to-do notes with completion animation and 30-day recoverable Trash |
| **Garage & Settings** | `GarageAndSettingsSheet` | Modal sheet with **Fleet** (switch/add/edit/default/delete with backup prompt) and **Settings & Data** (theme, language, date format, quick actions, ODO checkpoints, locations, tags, backup/restore, CSV export, cleanup & trash, care catalog) |

---

## Architecture & Tech Stack

Built with **MVVM** and a shared pure-Kotlin domain layer backed by local Room persistence:

- **UI:** Jetpack Compose (BOM `2024.09.00`), Material Design 3, Canvas charts, adaptive `BoxWithConstraints` (`NavigationBar` / `NavigationRail`)
- **State & Async:** `CarCareViewModel`, `StateFlow` / `collectAsStateWithLifecycle`, Kotlin Coroutines
- **Local Persistence:** Room `2.7.0` (`AppDatabase` v8 with migrations `5→6`, `6→7`, `5→7`, `7→8`, 11 entities, 10 DAOs) + `SharedPreferences`
- **Build & Tooling:** AGP `9.1.1`, Kotlin `2.2.10`, KSP `2.3.5`, Java 11+, Secrets Gradle Plugin `2.0.1`
- **Testing:** JUnit 4 + Robolectric `4.16.1` + Kotlin Coroutines Test

```text
app/src/main/java/com/example/
├── MainActivity.kt               # Edge-to-edge host, adaptive navigation, SAF export/import, dialog routing
├── data/
│   ├── backup/                   # BackupManager (JSON v5 export & v2–v5 backward-compatible restore)
│   ├── defaults/                 # HondaCityMaintenanceDefaults
│   ├── local/                    # AppDatabase (v8) and 10 Room DAOs
│   ├── model/                    # Room entities, VehicleUnitConfig, ExpenseCategories, LocationCatalog, QuickActions, TodoNotes
│   └── repository/               # CarCareRepository, CheckpointRepository, ExpenseTagRepository
├── domain/                       # FuelIntervalMeasurementUseCase, OperatingCostAnalyzer, ExpenseAnalyticsCalculator,
│                                 # CareCheckInService, CarCareSeeder, CarCareCleanupPolicy, DefaultExpenseTagResolver,
│                                 # CarCareOrderHelper, MaintenanceTodoTrashPolicy
└── ui/
    ├── common/                   # Shared components, Canvas charts, Lucide & category icons, formatters, tag badges
    ├── dialogs/                  # Vehicle, fuel/charging, expense, batch check-in, checkpoints, locations, tags, backup & settings sheets
    ├── i18n/                     # AppStrings (Vietnamese & English localization)
    ├── navigation/               # CarCareDialogHost
    ├── screens/                  # DashboardScreen (+ dashboard/HeroTelemetryCard), FuelScreen, CostAnalyticsSubTab, HistoryScreen, RemindersScreen
    ├── theme/                    # Light/Dark Color & carCareColors tokens, Typography, Shapes
    └── viewmodel/                # CarCareViewModel
```

---

## Getting Started

### Prerequisites
- Android Studio Ladybug or newer
- JDK 11+ (JDK 17 recommended)
- Android SDK (`compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`)

### Build & Run

```bash
# Build debug APK
./gradlew :app:assembleDebug
```

Open the project in Android Studio and run the `app` configuration on an emulator or physical device. All core features work 100% offline with no API keys required.

### Run Unit & Robolectric Tests

```bash
./gradlew :app:testDebugUnitTest
```

The test suite (`app/src/test/java/com/example/`) includes 13 test classes covering domain analytics, annual/monthly proration, fuel/EV interval consumption, strict monotonic ODO validation, number formatting, back navigation, Compose UI, EV seeding & location catalog behavior, 30-day trash retention, backup compatibility, and Robolectric database migrations.
