# 💓 HealthPulse

Android app that reads your weekly health data from **Health Connect** and shows it as charts. You can also log a workout from the app, it gets written back to Health Connect and the dashboard refreshes right away.

Built with Jetpack Compose, Hilt and Clean Architecture. All the charts are drawn with Compose `Canvas`, no chart library used.

<table>
  <tr>
    <td align="center">
      <img width="250" alt="permissions" src="screenshots/permissions_required.png"/>
      <br><strong>Permission Screen</strong>
    </td>
    <td align="center">
      <img width="250" alt="health_connect_permissions" src="screenshots/hc_permission_sheet.png"/>
      <br><strong>Health Connect Access</strong>
    </td>
    <td align="center">
      <img width="250" alt="dashboard" src="screenshots/dashboard.png"/>
      <br><strong>Weekly Dashboard</strong>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img width="250" alt="charts_and_workouts" src="screenshots/dashboard_workouts.png"/>
      <br><strong>Charts & Workouts</strong>
    </td>
    <td align="center">
      <img width="250" alt="log_workout" src="screenshots/log_workout_sheet.png"/>
      <br><strong>Log Workout</strong>
    </td>
    <td></td>
  </tr>
</table>

🎥 Demo videos: [Permission flow](screenshots/hc_permission_flow.mp4) · [Log workout and refresh](screenshots/log_workout.mp4)

---

## 🚀 Features

### 🔐 **Health Connect Setup**
- Checks `HealthConnectClient.getSdkStatus()` and handles all three cases: not supported, needs install/update (opens Play Store) and available
- Runtime permissions using `PermissionController.createRequestPermissionResultContract()`
- Permissions are checked again on `ON_RESUME`, so if the user revokes access from settings the app goes back to the permission screen
- Privacy policy screen hooked to the `ACTION_SHOW_PERMISSIONS_RATIONALE` intent and the Android 14+ `VIEW_PERMISSION_USAGE` alias

### 📊 **Weekly Dashboard**
- Last 7 days of **steps**, **sleep** and **active calories**
- Steps and calories use `aggregateGroupByPeriod` with one bucket per day, sleep and workouts are read with `readRecords` + `TimeRangeFilter`
- Summary cards for totals and averages
- Pull to refresh, loading, empty and error states with retry

### 📈 **Canvas Charts**
- Animated bar chart for steps with a dashed 8,000 step goal line
- Line / area chart for calories that reveals from left to right
- Sleep bars with an 8 h goal line
- Day labels follow device locale, every chart has a content description for TalkBack

### 🏃 **Log Workout**
- Bottom sheet with workout type, duration and optional calories
- Inserts an `ExerciseSessionRecord` (and `ActiveCaloriesBurnedRecord` when calories are entered) with manual entry `Metadata`, `clientRecordId` and zone offsets
- Dashboard data is fetched again straight after saving, snackbar shows the result
- Save button is locked while saving so double taps don't create duplicate records

## 🛠️ Technologies Used

### **Core**
- **Kotlin**, **Jetpack Compose**, **Material 3** (light and dark)
- **Health Connect** - `androidx.health.connect:connect-client`
- Min SDK 28, Target SDK 36

### **Architecture**
- **Clean Architecture** - `data`, `domain`, `presentation`
- **MVVM** with `StateFlow` and a sealed `DashboardUiState`
- **Hilt** for dependency injection
- **Navigation Compose** with type safe routes
- **Kotlin Coroutines** - repository work runs on an injected IO dispatcher

### **Testing**
- JUnit4 + `kotlinx-coroutines-test`
- Fake repository and clock, no mocking library
- Covers the ViewModel (all states, refresh after logging a workout), use cases and the chart scaling math

## 📁 Project Structure

```
app/src/main/java/com/developersphere/healthpulse/
├── data/
│   ├── healthconnect/     # HealthConnectManager + record mappers
│   └── repository/        # HealthRepositoryImpl
├── di/                    # Hilt modules (client, dispatcher, repository)
├── domain/
│   ├── model/             # DailySteps, WeeklySummary, Workout, HealthResult...
│   ├── repository/        # HealthRepository
│   └── usecase/           # availability check, weekly summary, log workout
├── navigation/
├── presentation/
│   ├── dashboard/         # screen, viewmodel, ui state
│   │   ├── chart/         # canvas charts + ChartScale
│   │   └── components/    # cards, log workout sheet, status messages
│   └── privacy/           # privacy policy + rationale activity
└── ui/theme/
```

## 🔧 Setup & Installation

- Android Studio Ladybug or later, JDK 17+
- A device or emulator on Android 9+ with Health Connect. On Android 14+ it is part of the system, on older versions install the Health Connect app from Play Store
- Clone, open in Android Studio and run the `app` configuration

```
./gradlew assembleDebug
./gradlew test
```

> Steps and sleep come from other apps writing to Health Connect (Google Fit, Samsung Health, a smartwatch etc.). On a fresh emulator only the workouts you log from HealthPulse will show up.

## 🔮 Future Enhancements

- [ ] Pick start time while logging a workout
- [ ] Heart rate and weight charts
- [ ] Weekly goal settings
- [ ] Home screen widget
