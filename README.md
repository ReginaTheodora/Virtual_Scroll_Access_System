# Virtual Scroll Access System (VSAS)

A Java desktop app for uploading, browsing and managing digital "scrolls" (files), with user accounts, role-based access and an admin panel.

Built by a four-person Scrum team for SOFT2412 (Agile Software Development Practices) at the University of Sydney, 2026.

---

## ✨ Features

**Accounts & access**
- Register, log in and log out, with passwords hashed using **PBKDF2**
- Three roles: **Guest** (browse only), **User** and **Admin**
- Profile page with editable details and avatars
- International phone number validation (Google libphonenumber)

**Scrolls**
- Upload any file type as a scroll
- Browse, search and filter scrolls
- Preview text and PDF scrolls in the app (Apache PDFBox)
- Download scrolls (logged-in users only)
- Edit or replace your own scrolls, and delete them

**Admin panel**
- Create new users and admins
- Delete users, along with their scrolls
- View upload and download statistics

**Data**
- All users and scrolls are saved to disk and reloaded on start-up
- Safe updates: when a file is replaced, the old file is deleted only after the save succeeds

---

## 🛠️ Tech stack

`Java 17` `Swing` `Gradle` `JUnit 5` `JaCoCo` `Jenkins` `Git` `Scrum`

---

## 🧪 Quality

- **560+ JUnit tests** covering both the services and the GUI screens
- **75% minimum line coverage**, enforced by JaCoCo (the build fails if coverage drops)
- **Jenkins CI pipeline:** Checkout → Build → Test → Coverage → Package, triggered automatically on new commits
- Clean separation of concerns: GUI screens only handle input and display, and all logic lives in service classes, so it can be unit tested without a GUI

---

## 🙋‍♀️ My contributions

I was a core developer across three sprints. My work included:

- **Admin panel:** let admins create users and admins (B2), and delete users together with their scrolls so a reused ID can't take over old files (B3)
- **Edit scroll:** built the edit-your-own-scroll feature, then extended it to let uploaders replace a scroll's file, with ownership checks and rollback if saving fails
- **Any-file upload:** allowed any binary file type to be uploaded as a scroll
- **Data persistence:** implemented saving and loading of user and scroll data, then made it more reliable
- **Guest experience:** displayed the logged-in user's name and role in the header, and showed guests a clear message that downloading requires logging in
- **Testing & CI:** raised test coverage across the admin statistics and scroll screens, and set up the team's **Jenkins** pipeline
- **Scrum:** drafted sprint task allocations and story point estimates, and set up the GitHub Project board

---

## ▶️ Getting started

**Requirements:** Java 17 or newer. No Gradle install needed, because the project uses the included wrapper.

```bash
./gradlew build     # compile, run tests and check coverage
./gradlew runGui    # start the desktop GUI
./gradlew run       # start the console version
```

**Default admin account:** if no admin exists yet, the app creates one on first start-up.
- User ID: `admin`
- Password: `admin`

**Tests and coverage**
```bash
./gradlew test                              # run all JUnit tests
./gradlew jacocoTestReport                  # generate the coverage report
./gradlew jacocoTestCoverageVerification    # fail if line coverage < 75%
```
- Test report: `build/reports/tests/test/index.html`
- Coverage report: `build/reports/jacoco/test/html/index.html`

---

## 📁 Project structure

```
├── src/main/java/vsas/        # Domain classes and services (users, scrolls, storage, hashing)
├── src/main/java/vsas/gui/    # Swing GUI screens, navigation and dialogs
├── src/test/java/vsas/        # JUnit tests for services and GUI
├── Jenkinsfile                # CI pipeline
└── build.gradle               # Build, dependencies and coverage rules
```

---

## 👥 Team

Built with Aarushi Sharma, Adeline Fedora Cahyadi and Jeonglan Sim.
