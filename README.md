# Gokula-Health — Livestock Health Management App (Android, Kotlin)

Offline-first app for small dairy farmers: cattle profiles, milk diary, vaccination
reminders, heat-cycle prediction, yield trend graph and a shareable health-card PDF.

* Language: Kotlin  |  UI: Jetpack Compose (Material 3)
* Architecture: MVVM  (Screen → ViewModel → Repository → Room DB)
* Min SDK 26 (Android 8.0)  |  Target SDK 34  |  No internet / server needed

## How to open and run
1. Install **Android Studio Ladybug (2024.2.1) or newer** (it includes JDK 17+).
2. `File ▸ Open…` and select the `GokulaHealth` folder.
3. Wait for **Gradle Sync** to finish (internet is needed once, to download libraries).
4. Press ▶ **Run 'app'** on an emulator or a phone (Android 8.0+).

> If Android Studio says the Gradle wrapper jar is missing, just accept its prompt
> ("Use Gradle wrapper / Sync") – it will download Gradle 8.9 automatically.

## App flow (same as the workflow slide)
```
Login/Register ─► Add Cattle Profile ─► Enter Data (milk, vaccine, health, heat)
      ▲                                              │
      │                                              ▼
 Farmer acts  ◄── Reminder fired (AlarmManager) ◄── Data stored offline (Room)
```
Bottom tabs: 🐄 Cattle · 🥛 Milk · 💉 Vaccines · 🩺 Health (+ Heat cycle) · 📄 Reports

## Folder structure
```
app/src/main/java/com/gokula/health/
├── GokulaApp.kt            App start: DB, repository, notification channel
├── MainActivity.kt         Single activity, asks notification permission
├── data/                   DATA LAYER
│   ├── Entities.kt         Cattle, MilkYield, Vaccination, HealthEvent, HeatCycle tables
│   ├── Daos.kt             SQL queries
│   ├── GokulaDatabase.kt   Room database
│   ├── GokulaRepository.kt Business rules (21-day heat, repeat vaccines, alarms)
│   └── SessionManager.kt   Phone-number login (offline)
├── reminder/               AlarmManager + notification + reboot receiver
├── util/                   Dates, milk analytics (7-day/30-day avg, >15% drop),
│                           image saving, PDF export, dropdown presets
├── viewmodel/ViewModels.kt LOGIC LAYER (one ViewModel per screen)
└── ui/                     UI LAYER
    ├── theme/              Colours from the design slide
    ├── components/         Cards, badges, date picker, dropdowns, milk chart
    ├── navigation/         NavHost + bottom bar
    └── screens/            Login, CattleList, CattleForm, CattleDetail,
                            Milk, Vaccination, Health(+Heat), Reports
```

## Feature → where it is implemented
| Feature (slide 6)    | Code |
|----------------------|------|
| Cattle profiles      | `CattleFormScreen`, `Cattle` entity |
| Milk yield diary     | `MilkScreen`, `MilkAnalytics.stats()` |
| Vaccination alerts   | `VaccinationScreen`, `ReminderScheduler` |
| Heat cycle tracker   | `HealthScreen` (Heat tab), `GokulaRepository.recordHeat()` (+21 days) |
| Yield trend graph    | `MilkTrendChart`, `MilkAnalytics.trend()` (red dot = drop > 15%) |
| Health report PDF    | `PdfExporter`, buttons on Detail and Reports screens |

## Notes
* Reminders fire at 8:00 AM on the due date and 8:00 AM the day before. They are
  re-created after a phone restart (`BootReceiver`).
* When a repeating vaccine is marked "given", the next dose is created automatically.
* The graph is drawn with Compose Canvas (replaces MPAndroidChart → no extra library, smaller APK).
* Phase 2 ideas from the slides (not in v1.0): Hindi/Kannada/Tamil strings, Gemini AI advisor,
  Google Drive backup, herd analytics.
