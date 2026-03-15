# 📱 Employee Attendance Management App

An Android application for managing employee attendance with selfie capture, GPS-based geofencing, and leave applications — all backed by Firebase.

---

## 🚀 Features

- **User Authentication** — Register and login with email & password via Firebase Auth
- **Mark Attendance** — Capture a selfie + GPS location; attendance is only allowed within a defined geofence radius (200m) around the office
- **Attendance History** — View a log of all past attendance records
- **Leave Application** — Submit leave requests with type, date range, and reason
- **Map View** — Visualize location data on a map
- **Image Preview** — Preview captured selfie before submission
- **Device ID Tracking** — Records the device's Android ID alongside attendance

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java |
| Platform | Android (minSdk 24, targetSdk 34) |
| Backend | Firebase (Auth, Realtime Database, Storage) |
| Location | Google Play Services — FusedLocationProviderClient |
| Image Loading | Glide |
| Build System | Gradle 9.1 |

---

## 📁 Project Structure

```
app/src/main/java/com/example/project/
├── MainActivity.java               # Entry/splash point
├── LoginActivity.java              # Email/password login
├── RegisterActivity.java           # New user registration (name, email, enrollment no.)
├── DashboardActivity.java          # Home screen with navigation buttons
├── AttendanceActivity.java         # Selfie capture + GPS location + geofence check
├── AttendanceHistoryActivity.java  # List of past attendance records
├── LeaveApplicationActivity.java   # Leave request form
├── MapLocationActivity.java        # Map view for location
└── ImagePreviewActivity.java       # Preview captured selfie
```

---

## ⚙️ Setup & Installation

### Prerequisites

- Android Studio (Hedgehog or newer recommended)
- JDK 8+
- A Firebase project

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/your-username/your-repo-name.git
   cd your-repo-name
   ```

2. **Connect Firebase**
   - Go to [Firebase Console](https://console.firebase.google.com/) and create a new project
   - Add an Android app with package name `com.example.project`
   - Download the `google-services.json` file
   - Place it in the `app/` directory

3. **Enable Firebase Services**
   - In the Firebase Console, enable:
     - **Authentication** → Email/Password sign-in method
     - **Realtime Database** → Start in test mode (update rules for production)
     - **Storage** (optional, if storing images)

4. **Configure Office Location** *(for geofencing)*

   Open `AttendanceActivity.java` and update the office coordinates:
   ```java
   private static final double OFFICE_LATITUDE = YOUR_LATITUDE;
   private static final double OFFICE_LONGITUDE = YOUR_LONGITUDE;
   private static final float GEOFENCE_RADIUS = 200; // meters
   ```

5. **Build & Run**
   - Open the project in Android Studio
   - Sync Gradle
   - Run on a physical device or emulator (API 24+)

---

## 🔐 Permissions

The app requests the following permissions at runtime:

| Permission | Purpose |
|---|---|
| `INTERNET` | Firebase communication |
| `ACCESS_FINE_LOCATION` | GPS-based geofencing |
| `ACCESS_COARSE_LOCATION` | Fallback location |
| `CAMERA` | Selfie capture for attendance |

---

## 🗄️ Firebase Realtime Database Structure

```
├── Users/
│   └── {userId}/
│       ├── name
│       ├── email
│       └── enrollment
│
├── Attendance/
│   └── {userId}/
│       └── {date}/
│           ├── timestamp
│           ├── location
│           ├── deviceId
│           └── selfieBase64
│
└── LeaveApplications/
    └── {userId}/
        └── {applicationId}/
            ├── leaveType
            ├── fromDate
            ├── toDate
            └── reason
```

---

## 📸 Screenshots

> Add your screenshots here after running the app.

---

## 🤝 Contributing

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

---

## 📄 License

This project is open source and available under the [MIT License](LICENSE).
