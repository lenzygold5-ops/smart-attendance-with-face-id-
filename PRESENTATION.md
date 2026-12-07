# Smart Campus Assistant — Presentation Kit

## 30-second pitch

> Smart Campus Assistant is a desktop campus management system that replaces paper
> attendance and scattered student records. Students register courses, view grades and
> GPA, enrol their face and raise support reports. Lecturers mark attendance from a
> face-recognition kiosk, so students cannot check themselves in. Administrators manage
> students, courses, grades, staff accounts, support tickets and branded PDF reports
> from one JavaFX application backed by MySQL and OpenCV.

---

## Before the demo (5-minute checklist)

- Start MySQL: `powershell -ExecutionPolicy Bypass -File tools\start-db.ps1`
  (it listens on `127.0.0.1:3307`).
- Connect the webcam and close Zoom/Teams/Camera so the camera is free.
- Launch the app once via the desktop shortcut and confirm the login screen appears.
- Test one password login as student and one as admin, then sign out.
- Pre-generate one transcript so the Reports page is not empty:
  **Admin → Reports → select a student → Transcript PDF**.
- Confirm the demo student has one open report under **Report a Problem**, and that the
  admin **Support** inbox lists it.
- Keep these accounts ready:
  - Student: `student@campus.edu` / `student123`
  - Admin: `admin` / `admin123`
- If the camera is unreliable, have screenshots of the Face ID and kiosk pages ready.

---

## Live demo script (about 8–9 minutes)

### 1. Launch — 15 seconds

Double-click the desktop shortcut.

> "This is a native Windows install. It starts like a normal desktop app — no browser,
> no terminal — and connects to a local MySQL database. The face engine is OpenCV
> running through JavaCV."

### 2. Student sign-in — 30 seconds

Sign in with `student@campus.edu` / `student123`.

> "Students and staff share one portal. The role toggle routes each account to the
> right workspace. Face ID sign-in is also available once a face is enrolled."

### 3. Student dashboard — 1 minute

Point out CGPA, attendance percentage, the low-attendance warning, per-course
attendance bars and notices.

> "This is the student's whole semester in one view. The warning is generated when a
> course drops below 75% attendance, so students see the problem before exams."

### 4. My Courses — 30 seconds

> "Registered courses, credit units and lecturers. Registration drives the GPA and
> attendance calculations."

### 5. Grades & GPA — 45 seconds

Open **Grades & GPA**.

> "Results are stored per semester and converted with the Nigerian 5-point scale:
> A = 5 points down to F = 0. The app computes weighted GPA, CGPA and the degree
> classification automatically. This page is read-only for students — scores are
> recorded and corrected only from the admin Grades page, so nobody can edit their
> own result."

### 6. Attendance + QR backup — 45 seconds

Open **Attendance**.

> "Attendance is recorded by the lecturer's kiosk, not by the student. Present and
> late both count as attended. If the camera fails, the student can generate a signed
> QR backup pass that expires at the end of the day."

Optional: click **QR backup pass**, choose a course, click **Generate pass**, then
**Copy token**. Mention the admin can validate that token from **Attendance → QR
check-in**.

### 7. Report a problem — 45 seconds

Open **Report a Problem**.

> "Students can raise an issue here instead of emailing the registry. The demo student
> already has an open report about missing CSC202 attendance. Each report gets a
> reference and a status: open, in progress or resolved. Students can read the response,
> but they cannot resolve their own report."

Optional: submit a live report — category **Facilities & IT**, subject
"Projector not working in Lab 2", description "The projector in Lab 2 will not power on.
The class of 40 students cannot see the slides." Click **Submit report** and point out
the new reference. You will answer it from the admin inbox later.

### 8. Face ID enrolment — 45 seconds

Open **Face ID** (student).

> "Enrolment captures up to 30 samples while the student turns their head. The samples
> train a local LBPH model. Images stay on this machine — nothing is uploaded."

Optional: click **Open enrollment camera**, show the live preview, capture one sample.
Do not wait for all 30 during the presentation.

### 9. Switch to admin — 30 seconds

Sign out, then sign in as `admin` / `admin123`.

> "The navigation changes with the role. Students never see administration pages,
> and sub-admins see a reduced menu."

### 10. Admin overview — 45 seconds

> "KPIs for the whole campus: students, courses, attendance rate, students at risk and
> open support reports. This is the registrar's morning view."

### 11. Students and courses — 45 seconds

Open **Students**, search for the demo student, then open **Courses**.

> "Admins can add or edit students and courses. Face status is visible per student,
> so staff know who still needs to enrol."

### 12. Grades — 30 seconds

Open **Grades**, pick a student and a course.

> "This is the only place a score can be entered or corrected. When a result is saved,
> the student's GPA and dashboard update immediately — and the student's own grades page
> stays read-only."

### 13. Support inbox — 45 seconds

Open **Support**, keep **All statuses** or choose **Open**, then open the report about
CSC202 or the live Lab 2 report you just submitted.

> "Staff see every student report with the student's name, category and full
> description. I can move it to in progress, write a response and save. That sends an
> in-app notification to the student immediately."

Set the status to **In progress**, write a short response such as "We have logged this
with the lab technician and will update you by Friday.", and click **Save update**.

### 14. Face kiosk — 1.5 minutes

Open **Face Kiosk**, select a course, click **Start kiosk**.

> "This is the only place attendance can be marked. It runs under a staff account, so
> a student cannot start it and mark themselves present. A recognised face is marked
> present automatically; unknown faces are rejected."

If the camera is not available, show the kiosk page and explain the flow, then use
**Attendance → Manual entry** as the fallback.

### 15. Reports — 1 minute

Open **Reports**, select the student, click **Transcript PDF**, then open the generated
file. Repeat briefly with **Attendance PDF**.

> "Reports are generated locally as branded PDFs: transcripts, attendance reports and
> one-page student summaries. The registrar can open the folder directly."

### 16. Administrators / sub-admins — 45 seconds

Open **Administrators**.

> "Only the super admin can create staff accounts. Sub-admins can manage day-to-day
> data but cannot create other admins. Staff can enrol their own face for sign-in,
> and staff faces are kept in a separate model from student attendance."

### 17. Close — 20 seconds

> "The project ships with 24 automated tests, a Windows installer, a portable ZIP and
> a GitHub release workflow. The architecture is layered — UI, services, DAOs and
> models — so the face engine or database can be replaced without rewriting the app."

---

## Slide outline (if slides are required)

1. **Title** — Smart Campus Assistant, team, course.
2. **Problem** — manual attendance, proxy check-ins, scattered records.
3. **Solution** — one portal for students, lecturers and administrators.
4. **Key features** — face sign-in, kiosk attendance, read-only student results,
   GPA, reports, sub-admins, QR backup, student support reports.
5. **Architecture** — JavaFX UI → services → DAOs → MySQL; OpenCV/JavaCV for faces.
6. **Face pipeline** — Haar detection → grayscale/equalise → 200×200 → LBPH → threshold.
7. **Security and roles** — BCrypt, role-based navigation, staff-only grade entry,
   kiosk-only attendance, HMAC-signed QR, local face storage, staff-controlled report
   resolution.
8. **Demo** — the live flow above.
9. **Quality and deliverables** — 24 tests, installer, portable ZIP, CI release.
10. **Limitations and future work** — lighting sensitivity, LBPH vs deep embeddings,
    liveness detection, multi-camera, cloud sync.
11. **Conclusion / Q&A**.

---

## Likely questions and answers

**How does face recognition work?**
A Haar cascade finds the face, the crop is converted to grayscale, equalised and
resized to 200×200, then an LBPH recogniser compares texture histograms against the
enrolled samples. The confidence threshold is configurable (default 78). Student and
staff models are separate.

**What stops proxy attendance?**
The kiosk can only be started from an administrator/lecturer account. Students can
enrol their face, but they cannot open the kiosk or mark themselves present. QR backup
passes are signed and expire at the end of the day.

**Can students edit their own grades?**
No. The student **Grades & GPA** page is read-only. Scores are entered and corrected
only from the administrator **Grades** page, which is never shown to students.

**How do students report a problem?**
They open **Report a Problem**, choose a category, describe the issue and submit it. The
report receives a reference such as `RPT-0007`. Staff answer it from the admin **Support**
inbox; the student sees the status and response and receives an in-app notification.
Students cannot resolve their own report.

**Where are face images stored?**
Locally under the app's data folder. The database stores file paths and labels, not
image blobs. Enrolment can be reset and the local files are deleted.

**What if the camera fails?**
Password sign-in still works, the admin can mark attendance manually, and students can
use a signed QR pass.

**Why JavaFX instead of a web app?**
Direct access to the webcam and OpenCV, a native desktop install for campus labs, and
one codebase for Windows/macOS/Linux. A web version would add browser camera
permissions and a server-side recognition service.

**Is it scalable?**
The layered design and MySQL schema handle a department or campus. For thousands of
users, move face embeddings and matching to a server and use a vector index instead of
retraining a local LBPH model.

**How are passwords protected?**
BCrypt with per-password salts. Plain-text passwords are never stored.

**How was it tested?**
24 JUnit tests covering GPA, attendance, QR token validation, password hashing and a
database smoke test, plus manual end-to-end checks of enrolment, kiosk attendance,
problem reports and PDF generation.

**What are the limitations?**
LBPH is sensitive to lighting and pose; there is no liveness detection yet; the demo
uses seeded data; and the app is designed for a trusted campus network rather than the
public internet.

**What would you add next?**
Deep-learning face embeddings, liveness/anti-spoofing, timetable integration,
email/SMS notifications, and a web dashboard for remote access.

---

## Emergency fallbacks

| Problem | Fallback |
| --- | --- |
| Camera won't start | Use password login; explain the kiosk with screenshots; use **Manual entry**. |
| Face not recognised | Improve lighting, move closer, or sign in with the password. |
| Database unreachable | Run `tools\start-db.ps1`, then click **Retry connection**. |
| Report generation is slow | Open a pre-generated PDF from the **Reports** table. |
| Projector cuts off the window | Maximise the window; the layout adapts down to 1024×640. |

---

## Closing line

> "Smart Campus Assistant shows how a small, well-structured desktop application can
> combine identity, attendance, academic records and student support securely — with a
> face-recognition kiosk that staff control and students cannot game."
