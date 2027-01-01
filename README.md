# VFlow — Organize Your Life, One Flow at a Time.

<p align="center">
  <strong>A personal productivity workspace for your everyday flow.</strong>
  <br />
  Organize schedules, tasks, notes, and priorities in one focused Android experience.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Go-00ADD8?style=for-the-badge&logo=go&logoColor=white" alt="Go" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Architecture-MVVM-8B5CF6?style=flat-square" alt="MVVM" />
  <img src="https://img.shields.io/badge/Local%20Database-Room-4479A1?style=flat-square" alt="Room" />
  <img src="https://img.shields.io/badge/Server%20Database-MySQL-4479A1?style=flat-square" alt="MySQL" />
  <img src="https://img.shields.io/badge/Status-Active%20Development-F59E0B?style=flat-square" alt="Active Development" />
</p>

---

## ✦ Overview

**VFlow** is an Android personal productivity application built to bring everyday responsibilities into one organized workspace. It is designed for managing academic, professional, organizational, and personal activities without having to scatter schedules, tasks, and notes across multiple applications.

The application combines a native Android interface with local data persistence and a Go backend. Core productivity data is managed on-device through **Room**, while the backend provides account authentication and note synchronization.

> **Organize Your Life, One Flow at a Time.**

## ✦ Core Features

### 01. Dashboard
- Daily overview of schedules and tasks.
- Upcoming activities and deadline visibility.
- Quick access to create schedules, tasks, and notes.
- Task progress and status overview.

### 02. Schedule Management
- Create, edit, and delete schedules.
- Manage schedule date, start time, end time, category, and details.
- Support recurring schedule configuration.
- Detect schedule conflicts before saving.
- View and manage scheduled activities from the calendar.

### 03. Task Management
- Create, edit, and delete tasks.
- Track task status: To Do, In Progress, Completed, and Cancelled.
- Set deadlines and task categories.
- Automatic task priority calculation.
- Filter and organize tasks based on their status and priority.

### 04. Calendar
- Calendar-based overview of schedules and task deadlines.
- Navigate dates and inspect daily activities.
- Open existing schedule or task details.
- Create a schedule from a selected date.

### 05. Notes
- Create, edit, and delete notes.
- Organize notes with categories.
- Pin important notes.
- Search and manage saved notes.
- Store notes locally and synchronize them with the backend when connected.

### 06. Profile & Categories
- View productivity information.
- Manage personal categories.
- Configure category names, colors, and importance weights.
- Access account-related settings.

### 07. Reminders
- Reminder planning and notification components.
- Configure reminder preferences for supported activities.

*The repository is actively developed. Feature availability and integration may evolve between commits; this README describes the current codebase and its implemented foundations rather than claiming every planned capability is complete.*

---

## ✦ Automatic Task Prioritization

VFlow includes a rule-based priority mechanism that combines deadline urgency with category importance.

**Scoring concept**

`Total Score = Deadline Points + (Category Weight × 6)`

### Deadline Points

| Remaining Time | Points |
|---|---:|
| Overdue or within 24 hours | 70 |
| More than 24 hours up to 3 days | 50 |
| More than 3 days up to 7 days | 30 |
| More than 7 days | 10 |
| No deadline | 0 |

### Category Weights

| Category | Weight |
|---|---:|
| Academic | 4 |
| Professional | 4 |
| Organization | 3 |
| Personal | 1 |
| Custom Category | 3 |

### Priority Classification

| Total Score | Priority |
|---|---|
| 70 or above | Urgent |
| 50–69 | High |
| 30–49 | Medium |
| Below 30 | Low |

The priority rules are implemented in the Android domain layer and covered by unit tests. The exact scoring rules can be adjusted as the product evolves.

---

## ✦ Design Direction

VFlow uses a **Modern Dark Indigo** visual direction with restrained glass-inspired surfaces and accent colors.

The interface prioritizes readability, clear hierarchy, consistent spacing, and responsive interaction. Navigation uses animated selection states and content transitions to keep movement between primary sections smooth.

### Visual Palette

| Token | Color |
|---|---|
| Background | `#0D0B18` |
| Secondary Background | `#171426` |
| Card Background | `#211D35` |
| Indigo | `#7775F5` |
| Violet | `#A49AFF` |
| Primary Text | `#FFFFFF` |
| Secondary Text | `#A5A1B8` |
| Success | `#55C99A` |
| Warning | `#F2B866` |
| Error | `#EF6A79` |

---

## ✦ Technology Stack

### Android

| Technology | Purpose |
|---|---|
| Kotlin | Main application language |
| Jetpack Compose | Declarative UI |
| Material 3 | UI components |
| Compose Animation | Navigation and interface transitions |
| MVVM | Presentation architecture |
| Room | Local persistence |
| Kotlin Coroutines & Flow | Asynchronous and reactive data handling |
| KSP | Room compiler integration |
| AndroidX Test | Instrumented testing |
| JUnit | Unit testing |

### Backend

| Technology | Purpose |
|---|---|
| Go | Backend language |
| Fiber v2 | HTTP framework |
| GORM | ORM and database operations |
| MySQL | Relational database |
| JWT v5 | Access-token authentication |
| Argon2id | Password hashing |
| Google UUID | Unique identifiers |

---

## ✦ Project Structure

The repository is organized into an Android application and a standalone Go backend.

```text
VFlow/
├── app/
│   ├── src/
│   │   ├── androidTest/
│   │   │   └── ...                 # Instrumented tests
│   │   ├── main/
│   │   │   ├── java/com/aevon/vflow/
│   │   │   │   ├── data/           # Database and repositories
│   │   │   │   ├── domain/         # Productivity and validation rules
│   │   │   │   ├── reminder/       # Reminder planning and settings
│   │   │   │   ├── ui/
│   │   │   │   │   ├── calendar/
│   │   │   │   │   ├── components/
│   │   │   │   │   ├── home/
│   │   │   │   │   ├── notes/
│   │   │   │   │   ├── profile/
│   │   │   │   │   ├── schedule/
│   │   │   │   │   └── tasks/
│   │   │   │   ├── MainActivity.kt
│   │   │   │   └── VFlowApplication.kt
│   │   │   └── res/
│   │   └── test/
│   │       └── ...                 # Unit tests
│   └── build.gradle.kts
├── backend/
│   ├── auth.go                     # Registration and login
│   ├── main.go                     # Server and database initialization
│   ├── sync.go                     # Note synchronization
│   ├── go.mod
│   └── go.sum
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── README.md
```

---

## ✦ Architecture

### Android Application

The Android codebase separates UI, state coordination, domain rules, and data access.

```text
┌──────────────────────────────┐
│       Jetpack Compose        │
│        UI / Screens          │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│          ViewModel           │
│       UI State & Actions     │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│        Domain Rules          │
│  Priority / Schedule / Task  │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│       Data Repositories      │
└──────────────┬───────────────┘
               │
       ┌───────┴────────┐
       │                │
┌──────▼──────┐  ┌──────▼──────┐
│    Room     │  │ Backend API │
│ Local Data  │  │ Auth / Sync │
└─────────────┘  └─────────────┘
```

### Backend

```text
          Android Client
                │
                ▼
          Fiber Routes
                │
       ┌────────┴────────┐
       │                 │
   Auth Handler      Sync Handler
       │                 │
       └────────┬────────┘
                │
                ▼
              GORM
                │
                ▼
              MySQL
```

---

## ✦ Backend API

The backend currently exposes the following API routes.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/health` | Check server and database health |
| POST | `/api/v1/auth/register` | Register an account |
| POST | `/api/v1/auth/login` | Authenticate an account |
| POST | `/api/v1/sync/notes` | Synchronize account notes |

### Health Check

```http
GET /api/v1/health
```

Successful response:

```json
{
  "status": "ok"
}
```

### Authentication

Registration and login return an access token when successful. Protected synchronization requests use the token in the Authorization header:

```http
Authorization: Bearer <access_token>
```

Passwords are hashed with Argon2id. JWT access tokens are signed using HS256.

### Note Synchronization

The note synchronization endpoint accepts a collection of notes and returns the account's note records. The current conflict rule keeps the incoming record when its update timestamp is newer than the stored record.

---

## ✦ Getting Started

### Requirements

- Android Studio
- Android SDK (project compile and target SDK are configured in `app/build.gradle.kts`)
- JDK compatible with the project's Android Gradle Plugin
- Go toolchain compatible with `backend/go.mod`
- MySQL
- Laragon (recommended for the local MySQL workflow)
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/iPanX10/VFlow.git
cd VFlow
```

### 2. Run the Android Application

1. Open the project folder in Android Studio.
2. Allow Gradle to sync and download dependencies.
3. Start an Android emulator or connect an Android device.
4. Select the app run configuration.
5. Build and run the application.

### 3. Start the Local Database

1. Open Laragon.
2. Click **Start All**.
3. Make sure the MySQL service is running.
4. Create the `vflow` database if it does not already exist.

The backend's default local DSN is:

```text
root:@tcp(127.0.0.1:3306)/vflow?charset=utf8mb4&parseTime=True&loc=UTC
```

You can override it with the `DB_DSN` environment variable.

### 4. Run the Backend

Open a terminal at the repository root, then:

```powershell
cd backend
go mod download
go run .
```

The backend listens on:

```text
http://127.0.0.1:8080
```

The server automatically migrates the current `User` and `Note` models on startup. Set `JWT_SECRET` to a secure value for a controlled development environment. When it is not supplied, the backend creates a local `.jwt_secret` file.

### 5. Connect the Android Emulator to the Backend

After the backend is running, open another terminal and execute:

```powershell
adb reverse tcp:8080 tcp:8080
```

Run this command again whenever the emulator restarts. It forwards the emulator's localhost port to the backend running on the development machine.

---

## ✦ Testing

The repository contains Android unit tests and instrumented tests.

Current unit-test coverage includes:

- Dashboard rules.
- Schedule rules and validation.
- Task rules.
- Automatic priority calculation.
- Note rules.
- Default category behavior.

Run Android unit tests from the repository root:

```powershell
.\gradlew.bat test
```

Run instrumented tests on a connected device or emulator:

```powershell
.\gradlew.bat connectedAndroidTest
```

---

## ✦ Development Notes

- The Android application uses Room for local persistence.
- The backend currently provides account authentication and note synchronization endpoints.
- The current backend models are `User` and `Note`; other API modules described in the product vision are not represented as implemented backend routes yet.
- Local backend configuration should be kept out of version control.
- Do not commit database credentials, JWT secrets, or the generated `.jwt_secret` file.

---

## ✦ Roadmap

| Area | Direction |
|---|---|
| Android Foundation | Continue refining UI, state handling, and local data |
| Productivity | Improve schedule, task, calendar, and note workflows |
| Backend | Expand API coverage beyond authentication and note sync |
| Synchronization | Improve reliability and conflict handling |
| Security | Strengthen session and credential management |
| Quality | Expand automated tests and integration coverage |
| Release | Prepare stable builds and release documentation |

---

## ✦ Contributing

Suggestions, bug reports, and contributions are welcome.

1. Fork the repository.
2. Create a feature branch:

```bash
git checkout -b feature/your-feature
```

3. Commit your changes:

```bash
git add .
git commit -m "feat: describe your changes"
```

4. Push the branch:

```bash
git push origin feature/your-feature
```

5. Open a Pull Request with a clear summary and relevant testing details.

---

## ✦ Project Information

| Item | Details |
|---|---|
| Project | VFlow |
| Platform | Android |
| Category | Personal Productivity |
| Android Language | Kotlin |
| UI Toolkit | Jetpack Compose |
| Architecture Direction | MVVM |
| Local Database | Room |
| Backend | Go + Fiber |
| Server Database | MySQL |
| Repository | [iPanX10/VFlow](https://github.com/iPanX10/VFlow) |
| Status | Active Development |

---

## ✦ Author

<p align="center">
  <strong>Developed by <a href="https://github.com/iPanX10">iPanX10</a></strong>
  <br /><br />
  <sub>Built with curiosity, consistency, and a passion for technology.</sub>
  <br />
  <sub>Organize Your Life, One Flow at a Time.</sub>
</p>

---

<p align="center">
  © 2027 VFlow. All rights reserved.
</p>
