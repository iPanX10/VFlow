# VFlow — Organize Your Life, One Flow at a Time.

<p align="center">
  <strong>A smarter way to organize your everyday life.</strong>
  <br />
  One space for your schedules, tasks, deadlines, notes, and productivity.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Go-00ADD8?style=for-the-badge&logo=go&logoColor=white" alt="Go" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Architecture-MVVM-8B5CF6?style=flat-square" alt="MVVM" />
  <img src="https://img.shields.io/badge/Database-Room%20%7C%20MySQL-4479A1?style=flat-square" alt="Database" />
  <img src="https://img.shields.io/badge/Development-In%20Progress-F59E0B?style=flat-square" alt="Development Status" />
</p>

---

## ✦ Overview

**VFlow** is an Android-based personal productivity and life management application designed to help users organize their academic, professional, organizational, and personal activities in one integrated platform.

In everyday life, schedules, assignments, work shifts, organizational activities, and personal responsibilities are often scattered across different applications. This makes it difficult to maintain an overview, manage priorities, and avoid overlapping commitments.

VFlow addresses this problem by bringing essential productivity tools into a single, structured, and intuitive experience.

Built with an **offline-first approach**, VFlow allows users to manage their important information locally, even without an active internet connection. Data synchronization with the backend is designed to keep information consistent when connectivity becomes available.

### Our Vision

To create a practical and reliable productivity ecosystem that helps people manage their time, stay organized, and make meaningful progress every day.

> **Organize Your Life, One Flow at a Time.**

---

## ✦ Core Features

VFlow is designed around five main productivity areas.

### 01. Dashboard

A centralized overview of daily activities and productivity.

- Personalized greeting based on the current time.
- Today's schedule with chronological ordering.
- Upcoming tasks and deadlines.
- Overdue task notifications.
- Daily progress overview.
- Productivity summary.
- Quick access to create new items.

### 02. Schedule Management

Manage academic, professional, organizational, and personal schedules.

- Create, edit, and delete schedules.
- Daily, weekly, and monthly views.
- Custom categories and colors.
- Recurring schedules.
- Schedule conflict detection.
- Location and additional descriptions.
- Flexible schedule management.

### 03. Task & Deadline Management

Keep assignments, responsibilities, and important deadlines under control.

- Create, update, and delete tasks.
- Task status management:
  - To Do
  - In Progress
  - Completed
  - Cancelled
- Automatic task prioritization.
- Manual priority selection.
- Deadline tracking.
- Category and status filtering.
- Sorting by priority and deadline.
- Overdue task detection.

### 04. Calendar

A visual representation of schedules and deadlines.

- Monthly calendar.
- Weekly calendar.
- Daily timeline.
- Schedule indicators.
- Task deadline markers.
- Schedule details.
- Quick schedule creation.

### 05. Notes

A dedicated space to store ideas and important information.

- Create and edit notes.
- Delete notes.
- Pin important notes.
- Organize notes by category.
- Search by title and content.
- Automatic saving.
- Offline note management.

---

## ✦ Additional Capabilities

| Feature | Description |
|---|---|
| Authentication | Account registration and login |
| Biometric Login | Secure fingerprint authentication |
| Smart Reminder | Configurable schedule and task reminders |
| Offline-First | Access and manage local data without internet |
| Data Synchronization | Push and pull synchronization with the backend |
| Profile Management | Manage personal information |
| Settings | Configure preferences and security |
| Productivity Analytics | Productivity summaries and performance metrics |
| Activity Log | Record completed daily activities |

*Some capabilities are planned for later development and are not necessarily available in the current build.*

---

## ✦ Automatic Task Prioritization

One of VFlow's productivity mechanisms is its rule-based automatic task prioritization system.

Instead of relying on AI, VFlow calculates task priority using a combination of deadline points and category weights.

**Priority Formula**

`Total Score = Deadline Points + (Category Importance × 6)`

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

Category importance uses a 1–5 scale, where 5 means very important.

### Priority Classification

| Total Score | Priority |
|---|---|
| 70 or above | Urgent |
| 50–69 | High |
| 30–49 | Medium |
| Below 30 | Low |

**Example:**

An Academic task with a deadline in two days:

`50 + (4 × 6) = 74 → Urgent`

Users can also manually select priorities and switch back to automatic prioritization whenever needed.

---

## ✦ Design Philosophy

VFlow adopts a **Modern Dark Indigo — Minimalist Glassmorphism** visual direction.

The interface is designed to feel clean, modern, comfortable, and consistent without unnecessary visual complexity.

### Visual Identity

| Design Token | Color |
|---|---|
| Primary Background | `#0D0B18` |
| Secondary Background | `#171426` |
| Card Background | `#211D35` |
| Primary Indigo | `#7775F5` |
| Secondary Violet | `#A49AFF` |
| Primary Text | `#FFFFFF` |
| Secondary Text | `#A5A1B8` |
| Success | `#55C99A` |
| Warning | `#F2B866` |
| Error | `#EF6A79` |

### Logo Concept

The VFlow identity is represented by a flowing ribbon-shaped letter **V**, symbolizing continuous movement, organization, and productivity.

Its visual identity combines:

- Indigo, violet, and cyan gradients.
- Three connected nodes representing activity flows.
- Rounded dark surfaces.
- Minimalist and futuristic visual language.

---

## ✦ Technology Stack

VFlow uses modern Android development technologies combined with a dedicated backend architecture.

### Android Application

| Technology | Purpose |
|---|---|
| Kotlin | Primary programming language |
| Jetpack Compose | Declarative UI development |
| Material 3 | UI components and design system |
| MVVM | Application architecture |
| Navigation Compose | Screen navigation |
| Hilt | Dependency injection |
| Room | Local database |
| DataStore | Application preferences |
| Retrofit | REST API communication |
| Coroutines | Asynchronous operations |
| Kotlin Flow | Reactive data streams |
| Coil | Image loading |
| AndroidX Biometric | Biometric authentication |
| Android Keystore | Secure credential storage |
| WorkManager | Background synchronization |
| AlarmManager | Scheduled reminders |

### Backend

| Technology | Purpose |
|---|---|
| Go | Backend programming language |
| Fiber | HTTP web framework |
| GORM | Object-relational mapping |
| MySQL | Relational database |
| JWT | Authentication and authorization |
| Argon2id | Password hashing |
| REST API | Client-server communication |
| Swagger / OpenAPI | API documentation |

---

## ✦ System Architecture

VFlow follows a layered architecture to maintain separation of concerns, scalability, and maintainability.

### Android Architecture

```text
┌──────────────────────────────┐
│        Presentation          │
│     Jetpack Compose UI       │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│          ViewModel           │
│      State & UI Logic        │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│           Use Case           │
│      Business Logic          │
└──────────────┬───────────────┘
               │
┌──────────────▼───────────────┐
│          Repository          │
└──────────────┬───────────────┘
               │
       ┌───────┴────────┐
       │                │
┌──────▼──────┐  ┌──────▼──────┐
│    Room     │  │   Retrofit  │
│ Local Data  │  │  REST API   │
└─────────────┘  └──────┬──────┘
                       │
                 Backend Server
```

The UI reads application data from Room, while Retrofit handles communication with the backend.

### Backend Architecture

```text
             Client Request
                   │
                   ▼
              API Routes
                   │
                   ▼
               Middleware
                   │
                   ▼
                Handler
                   │
                   ▼
                Service
                   │
                   ▼
              Repository
                   │
                   ▼
                 MySQL
```

Each layer has a dedicated responsibility to make the backend easier to maintain, test, and extend.

---

## ✦ Offline-First Synchronization

VFlow is designed to prioritize local data availability.

Users can continue managing schedules, tasks, and notes without depending on a constant internet connection.

### Synchronization Workflow

1. Each record receives a UUID generated on the device.
2. Changes are immediately stored in the local Room database.
3. Modified records are marked as pending synchronization.
4. WorkManager processes pending changes when internet connectivity becomes available.
5. The application pushes local changes to the server.
6. The application pulls updated server data using the latest synchronization cursor.
7. Version tracking helps identify conflicting updates.
8. Failed synchronization attempts are retried using exponential backoff.

### Key Principles

- Local data remains accessible offline.
- Synchronization should not create duplicate records.
- Soft deletion is used to propagate deleted records.
- Server-side versioning supports conflict detection.
- Data ownership is isolated between accounts.

---

## ✦ API Overview

VFlow uses a RESTful API with the following base path:

```text
/api/v1
```

### API Modules

| Module | Main Endpoints |
|---|---|
| Authentication | `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` |
| Profile | `/profile` |
| Categories | `/categories` |
| Schedules | `/schedules` |
| Tasks | `/tasks` |
| Notes | `/notes` |
| Activities | `/activities` |
| Reminders | `/reminders` |
| Notifications | `/notifications` |
| Synchronization | `/sync/push`, `/sync/pull` |
| Analytics | `/analytics/overview`, `/analytics/weekly`, `/analytics/monthly` |

### Example Request

```http
POST /api/v1/schedules
Authorization: Bearer <access_token>
Content-Type: application/json
```

```json
{
  "id": "6f1c2a9e-3b7d-4c11-9a55-2f8e1d0b7c44",
  "title": "Jaga Lab Manajemen Lanjut",
  "category_id": "b2a7d9c0-11e4-4f3a-8c21-7d5e9a0f1b22",
  "start_at": "2027-01-11T01:00:00Z",
  "end_at": "2027-01-11T03:00:00Z",
  "location": "Lab Manajemen Lanjut"
}
```

All authenticated endpoints require a valid Bearer access token, except the authentication endpoints that are explicitly public.

---

## ✦ Getting Started

### Prerequisites

Before starting development, prepare the following tools:

- Android Studio
- Kotlin
- Android SDK
- JDK compatible with the selected Android Gradle Plugin
- Go
- MySQL
- Git

### 1. Clone the Repository

```bash
git clone <YOUR_REPOSITORY_URL>
```

Navigate to the project directory:

```bash
cd VFlow
```

### 2. Open the Android Project

1. Open Android Studio.
2. Select **Open**.
3. Navigate to the VFlow project directory.
4. Wait for Gradle synchronization.
5. Select an Android emulator or connect a physical Android device.
6. Run the application.

### 3. Backend Setup

Navigate to the backend directory:

```bash
cd backend
```

Download Go dependencies:

```bash
go mod download
```

Configure the environment variables according to the backend configuration.

Example:

```env
APP_ENV=development
APP_PORT=8080

DB_HOST=localhost
DB_PORT=3306
DB_USER=root
DB_PASSWORD=your_password
DB_NAME=vflow

JWT_SECRET=your_secret_key
```

Run the backend:

```bash
go run .
```

*The commands above describe the intended development workflow. Adjust directory names and startup commands to match the actual repository structure.*

---

## ✦ Development Roadmap

VFlow is developed incrementally, prioritizing a stable foundation before expanding its functionality.

| Phase | Development Focus | Status |
|---|---|---|
| 01 | Project Foundation & MVVM | Planned |
| 02 | UI & Design System | Planned |
| 03 | Local Database & CRUD | Planned |
| 04 | Calendar & Core Productivity | Planned |
| 05 | Go Backend & REST API | Planned |
| 06 | Authentication & Biometrics | Planned |
| 07 | Offline Synchronization | Planned |
| 08 | Analytics & Activity Log | Planned |
| 09 | Testing & Release | Planned |

### MVP Scope

The initial MVP focuses on:

- User registration and login.
- Biometric authentication.
- Dashboard.
- Schedule management and recurring schedules.
- Calendar.
- Task management with automatic prioritization.
- Notes.
- Reminders.
- Local database.
- Basic API integration and synchronization.
- Profile and settings.

Advanced analytics, activity logs, attachments, password recovery, and more complex conflict resolution are scheduled for later development.

---

## ✦ Quality & Security

VFlow considers performance, reliability, and data protection essential parts of the development process.

### Security Principles

- HTTPS communication.
- Secure token storage.
- Argon2id password hashing.
- JWT-based authentication.
- Android Keystore integration.
- Biometric authentication.
- User-level data isolation.
- No passwords or authentication tokens in application logs.

### Performance Targets

| Metric | Target |
|---|---|
| Cold Start | Below 2 seconds |
| Local Operations | Below 300 ms |
| API Response | p95 below 500 ms |
| Crash-Free Sessions | At least 99% |

These are project targets, not measured performance claims.

---

## ✦ Future Development

Beyond the initial MVP, VFlow has opportunities to evolve into a more comprehensive productivity platform.

Potential future enhancements include:

- Google Calendar integration.
- AI-powered personal assistant.
- Smart schedule recommendations.
- Advanced productivity analytics.
- Cloud backup.
- Android home screen widgets.
- Data export.
- Habit tracking.
- Pomodoro timer.

These features are part of the long-term vision and are not included in the initial MVP commitment.

---

## ✦ Contributing

Contributions, suggestions, and feedback are welcome.

If you want to contribute:

1. Fork this repository.
2. Create a feature branch.

```bash
git checkout -b feature/your-feature
```

3. Commit your changes.

```bash
git add .
git commit -m "feat: add your feature"
```

4. Push your branch.

```bash
git push origin feature/your-feature
```

5. Open a Pull Request with a clear explanation of your changes.

Please keep contributions consistent with the existing architecture, coding conventions, and project requirements.

---

## ✦ Project Information

| Information | Details |
|---|---|
| Project Name | VFlow |
| Platform | Android |
| Product Category | Productivity & Life Management |
| Primary Language | Kotlin |
| UI Framework | Jetpack Compose |
| Architecture | MVVM |
| Backend | Go + Fiber |
| Database | Room + MySQL |
| Documentation | Product Requirements Document v1.2 |
| Development Status | In Progress |

---

## ✦ Author

**VFlow** is developed as an Android productivity application project.

<p align="center">
  <strong>Built with curiosity, consistency, and a passion for technology.</strong>
  <br /><br />
  <sub>Organize Your Life, One Flow at a Time.</sub>
</p>

---

<p align="center">
  © 2027 VFlow. All rights reserved.
</p>
