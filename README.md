# Smart Campus Assistant

A complete desktop campus portal for students and administrators, built with JavaFX and
MySQL. It combines course registration, results and GPA, attendance tracking, face
recognition check-in, QR backup passes, analytics and PDF reporting in one application.

The project ships with a portable MySQL server and a first-run demo dataset so the whole
system can be explored immediately.

---

## Feature tour

### Student portal
- Secure sign-in and self-registration with BCrypt password hashing.
- Dashboard with CGPA, attendance, registered courses and low-attendance alerts.
- Course registration and dropping, with duplicate and registration-window checks.
- Results, semester GPA, CGPA and degree classification on the Nigerian 5-point scale.
  Results are read-only for students; only staff can record or correct scores.
- Attendance history, per-course percentages and low-attendance warnings.
- Face enrollment for sign-in and in-class attendance; attendance itself is marked by a
  lecturer in the Face Check-in Kiosk, never by the student from this page.
- Signed QR backup passes for days when the camera is unavailable.
- Problem reports: submit an issue, track its status and read the support response.
- In-app notifications, dark mode and a responsive JavaFX interface.

### Administrator portal
- Campus overview with student, course, registration and attendance totals, plus an
  attendance-rate and unknown-face KPI.
- Enrolment-by-level bar chart and attendance-status pie chart.
- Student directory with search, create/edit/delete, profile dialog and cascading deletion.
- Course catalogue management (create, edit, search, delete).
- Attendance administration with filters, manual entry, QR check-in and deletion.
- Grade administration with edit/delete and result recording for registered students.
- PDF centre for transcripts, attendance reports and one-page student summaries.
- Student support inbox: review problem reports, change their status and reply to the student.
- Face check-in kiosk that marks students present automatically.
- Staff administration: super admins create sub-admins, and each staff member can enrol a
  Face ID for password-free sign-in.

---

## Technology

| Layer | Choice |
| --- | --- |
| Language / runtime | Java 21 |
| UI | JavaFX 21 (programmatic views, CSS themes) |
| Database | MySQL 8.4 (portable instance included) |
| Data access | JDBC with `mysql-connector-j` |
| Passwords | BCrypt (`jbcrypt`) |
| Face recognition | JavaCV + OpenCV LBPH and Haar cascade |
| PDF reports | OpenPDF |
| QR codes | ZXing |
| Build | Maven |
| Tests | JUnit 5 + live-MySQL smoke test |

---

## Quick start

### 1. Start the database

From the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File tools\start-db.ps1
```

The portable MySQL instance listens on `127.0.0.1:3307`. Its data lives in
`tools\mysql-data`, so it does not interfere with any MySQL already installed on the
machine.

### 2. Run the application

Double-click `run.bat`, or run:

```powershell
$env:JAVA_HOME = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr"
.\tools\apache-maven-3.9.16\bin\mvn.cmd javafx:run
```

`run.bat` detects the bundled Maven and the IntelliJ runtime automatically.

> **IntelliJ users:** run the shared **SmartCampusAssistant** configuration. It uses
> `com.smartcampus.Launcher` and puts the JavaFX jars on the module path, so you get neither
> *"JavaFX runtime components are missing"* nor
> *"Unsupported JavaFX configuration: classes were loaded from 'unnamed module'"*.
> Never run `com.smartcampus.App` directly.

### 3. Sign in

| Role | Username | Password |
| --- | --- | --- |
| Student | `student@campus.edu` or `CSC/2024/001` | `student123` |
| Administrator | `admin` or `admin@campus.edu` | `admin123` |

The demo student starts with results, a CGPA of about 4.25 and roughly 73% attendance,
including a course below the 75% threshold.

New students can register from the sign-in screen and start with a clean record.

---

## Downloadable build

A distributable ZIP is generated with the Maven Assembly plugin:

```powershell
.\tools\apache-maven-3.9.16\bin\mvn.cmd -DskipTests package
```

The archive is written to `target\smart-campus-assistant-1.0.0-distribution.zip`.

The ZIP contains the launcher script and every runtime dependency:

```text
Smart Campus Assistant/
├── SmartCampusAssistant.vbs   # silent launcher — double-click this (no terminal window)
├── SmartCampusAssistant.bat   # console launcher, useful when diagnosing startup errors
└── lib/                        # smart-campus-assistant-<version>.jar + all runtime dependencies
```

The launcher puts the JavaFX jars on the module path (`--module-path ... --add-modules
javafx.controls,javafx.swing`), which is the supported way to start JavaFX. A plain
`java -cp ...` start of `com.smartcampus.App` will fail with *"JavaFX runtime components are
missing"*, so always use the script or `mvn javafx:run`.

To run a downloaded copy:

1. Extract the ZIP.
2. Place the portable MySQL distribution inside a `tools\` folder next to the launcher if you
   want the automatic database start — the launcher runs `tools\start-db.ps1` when present.
3. Install Java 21 (JDK or JetBrains Runtime) and set `JAVA_HOME`.
4. Double-click `SmartCampusAssistant.vbs`. Use `SmartCampusAssistant.bat` only when you need
   to see console output.

## Native Windows installer

The installer source lives in `installer\SmartCampusAssistant.iss`. It packages the launchers
and all runtime jars into a classic Windows installer (`SmartCampusAssistant-Setup.exe`).

Build it with [Inno Setup](https://jrsoftware.org/) installed:

```powershell
ISCC.exe /S "C:\Path\To\SmartCampusAssistant\installer\SmartCampusAssistant.iss"
```

The installer installs to `C:\Program Files\Smart Campus Assistant` and adds a Start Menu
entry. The shortcuts start `SmartCampusAssistant.vbs`, so the app opens without a terminal
window; `SmartCampusAssistant.bat` is still installed for troubleshooting.

The same ZIP is attached to a GitHub Release whenever a `v*` tag is pushed (see
`.github/workflows/release.yml`).

---

## Academic rules

### Grading scale

| Score | Grade | Grade points |
| --- | --- | --- |
| 70–100 | A | 5 |
| 60–69 | B | 4 |
| 50–59 | C | 3 |
| 45–49 | D | 2 |
| 40–44 | E | 1 |
| 0–39 | F | 0 |

- GPA = sum(grade point × credit unit) / sum(credit units).
- Classification: First Class ≥ 4.50, Second Class Upper ≥ 3.50,
  Second Class Lower ≥ 2.40, Third Class ≥ 1.50, otherwise Pass.

### Attendance

- Statuses are **Present**, **Late** and **Absent**.
- Late arrivals count as attended.
- The warning threshold is 75%; it is configurable in `app.properties`.
- Attendance is recorded once per student, course and date; changing the status updates
  the existing record.
- Low-attendance notifications are generated at most once per course per day.

---

## Face ID and QR backup

### Face enrollment

1. Open **Face ID** from the student sidebar (or use the "Set up Face ID after creating my
   account" checkbox while registering).
2. Capture face samples. The student flow captures 30 automatic samples by default; the
   staff flow captures 5 samples and stores them in a separate staff model.
3. The model trains automatically once enough samples exist.
4. Students sign in with **Sign in with Face ID**, but attendance can only be marked by the
   lecturer from the admin **Face Kiosk**.

Face models are stored under `data/face_model.yml`, images under `data/faces`, and the
Haar cascade is extracted from the application resources on first use. A working webcam
and the Windows x86_64 OpenCV natives are required for live recognition. The rest of the
application works without a camera.

### QR backup

- Generate a pass from the student **Attendance** page.
- A pass is an HMAC-signed token valid only for the current day.
- An administrator can paste the token into **Attendance → QR check-in** to mark the
  student present.
- Treat the QR secret in `app.properties` as deployment configuration and change it for
  production use.

---

## Reports

The admin **Reports** page generates branded PDFs into `data/reports`:

- **Academic transcript** — results grouped by semester, semester GPAs, CGPA and
  classification.
- **Attendance report** — per-course summary and the full check-in log.
- **Student summary** — a one-page academic and attendance overview.

Reports open with the system PDF viewer from the same page.

---

## Student support reports

Students use **Report a Problem** in the sidebar to raise an issue about academics,
attendance, Face ID, course registration, their account, facilities or anything else.
Each report gets a reference such as `RPT-0007` and moves through three states:

| Status | Meaning |
| --- | --- |
| **Open** | Submitted and waiting for a staff reply. |
| **In progress** | A staff member is investigating. |
| **Resolved** | Staff have answered and closed the report. |

Students can read their own reports and the staff response but cannot change the status
or write the response. Staff use **Support** in the admin sidebar to search the inbox,
filter by status, open a report and send an update. Saving an update creates an in-app
notification for the student who raised it. Reports are deleted automatically if the
student account is removed.

---

## Project structure

```text
SmartCampusAssistant/
├─ pom.xml
├─ run.bat
├─ database/schema.sql            Canonical MySQL schema
├─ src/main/java/com/smartcampus/
│  ├─ App.java                    JavaFX application entry point
│  ├─ Launcher.java               Non-modular launcher
│  ├─ dao/                        JDBC data access objects
│  ├─ db/                         Connection bootstrap and demo seeding
│  ├─ model/                      Records and enums
│  ├─ service/                    Auth, GPA, attendance, QR, face, reports, support
│  ├─ ui/                         Student screens and application shell
│  ├─ ui/admin/                   Administrator screens
│  └─ util/                       Config, session, theme, passwords
├─ src/main/resources/
│  ├─ css/app.css, css/dark.css
│  ├─ db.properties, app.properties
│  └─ opencv/haarcascade_frontalface_default.xml
├─ src/test/java/                 Unit and integration tests
├─ data/                          Face models, face images and generated PDFs
└─ tools/                         Portable Maven, MySQL and helper scripts
```

---

## Configuration

### Database

`src/main/resources/db.properties` points at the portable server:

```properties
db.url=jdbc:mysql://127.0.0.1:3307/smart_campus?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
db.user=campus_app
db.password=campus123
```

Environment variables override the file without rebuilding:

- `SMART_CAMPUS_DB_URL`
- `SMART_CAMPUS_DB_USER`
- `SMART_CAMPUS_DB_PASSWORD`

The first application start creates the database if needed, runs `database/schema.sql`
and seeds the admin, catalogue and demo student. To start over, stop MySQL, delete
`tools\mysql-data`, and follow the setup steps again.

### Application

`src/main/resources/app.properties` controls the institution name, demo data, attendance
warning threshold, face confidence threshold, camera index, storage paths and QR secret.

---

## Building and testing

```powershell
$env:JAVA_HOME = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr"

# Compile
.\tools\apache-maven-3.9.16\bin\mvn.cmd -DskipTests compile

# Unit tests + live database smoke test
.\tools\apache-maven-3.9.16\bin\mvn.cmd test

# Package
.\tools\apache-maven-3.9.16\bin\mvn.cmd -DskipTests package
```

The test suite covers grading boundaries, GPA weighting, attendance percentages,
password hashing, QR signing/validation, and an end-to-end student lifecycle against
MySQL (registration, login, course registration, attendance, notifications, QR check-in,
grade updates, problem reports, PDF generation and cascading deletion). Database tests are
skipped automatically when MySQL is not reachable.

---

## Troubleshooting

| Problem | Fix |
| --- | --- |
| *"Unsupported JavaFX configuration: classes were loaded from unnamed module"* | You launched the app from the IDE without the module path. Use the **SmartCampusAssistant** run configuration, or run `run.bat` / the installed shortcut. |
| A black terminal window appears at startup | Start `SmartCampusAssistant.vbs` (Start Menu/desktop shortcut does this automatically). The `.bat` intentionally shows a console for diagnostics. |
| App says the database is not reachable | Run `tools\start-db.ps1`, then press **Retry connection**. |
| Port 3307 is already in use | Stop the other MySQL instance or change the port in `tools\my.ini`, `db.properties` and `src/main/resources/db.properties`. |
| `JAVA_HOME` or JavaFX errors | Point `JAVA_HOME` at a JDK 21+ installation. Use `run.bat` / `SmartCampusAssistant.bat`, which load JavaFX on the module path. Never run `com.smartcampus.App` directly. |
| Camera does not start | Check that no other application is using the webcam; change `face.camera.index` if needed. |
| Face recognition rejects a student | Re-enroll with more samples in even lighting; adjust `face.confidence.threshold` only if necessary. |
| Reports folder is empty | Generate a report from the admin **Reports** page; files are written to `data/reports`. |

---

## Security notes

This is a teaching and demonstration project. Before production use:

- change the demo passwords and the QR signing secret;
- use a dedicated database account with a strong password;
- serve MySQL over TLS and restrict network access;
- store face images and biometric data according to your institution's privacy policy;
- replace the bundled demo database with backed-up production data.

---

Built as a complete implementation of the Smart Campus Assistant seven-phase brief, with
PDF reports, QR backup attendance, dark mode and low-attendance notifications included.
