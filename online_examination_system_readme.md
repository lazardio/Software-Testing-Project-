# Online Examination System (SE430)

A simple, lightweight Java-based **Online Examination System** designed to fulfill all 20 functional and non-functional requirements (`R01`–`R20`) using clean core Java logic, a Java Swing desktop interface, and JUnit 5 unit testing.

## Project Structure

- `src/exam/ExamSystemService.java` — Core business logic implementing all 20 requirements (authentication, question CRUD, exam rules, boundaries, timer/auto-submit, scoring, classification, history, and statistics).
- `src/exam/AppUI.java` — Java Swing graphical user interface for both Instructor and Student workflows.
- `src/exam/ExamSystemServiceTest.java` — JUnit 5 (`junit-jupiter:5.10.2`) unit test suite covering `R01`–`R20` (`5/5 PASS`).
- `src/exam/SimpleTestRunner.java` — Custom automated console test runner verifying all 20 requirements and boundary conditions (`46/46 PASS`).

## Requirements Covered (`R01`–`R20`)

- **Authentication:** Student registration (`R01`) and login validation (`R02`).
- **Question Bank:** Add (`R03`), edit (`R04`), and delete unused questions (`R05`).
- **Exam Management:** Create exams (`R06`), validate duration boundaries `10–120` minutes (`R07`), and validate question count boundaries (`R08`).
- **Exam Taking:** View available exams (`R09`), start exam & block duplicate attempts (`R10`), reject late starts (`R11`), save answers (`R12`), and navigate between questions (`R13`).
- **Submission & Grading:** Manual submission (`R14`), automatic timeout submission (`R15`), percentage calculation (`R16`), and grade classification (`R17`: `Fail` < 50, `Good` 50–79.99, `Excellent` ≥ 80).
- **Results & Analytics:** View individual results with ownership protection (`R18`), view student history (`R19`), and instructor exam statistics (`R20`).

## Note on Data Storage

For simplicity, speed, and zero external setup overhead, this implementation uses an **in-memory service model** during runtime instead of an external database server. All data resets when the application restarts.

## How to Run

1. Open the `OnlineExamSystem` project folder in **IntelliJ IDEA** (JDK 27 / Java 21+ configured with `org.junit.jupiter:junit-jupiter:5.10.2`).
2. **Run the UI:** Open `src/exam/AppUI.java` and click the green **Run** button next to `main`.
3. **Run JUnit 5 Tests & Coverage:** Right-click `src/exam/ExamSystemServiceTest.java` → **More Run/Debug → Run 'ExamSystemServiceTest' with Coverage**.
4. **Run Console Tests:** Open `src/exam/SimpleTestRunner.java` and click the green **Run** button next to `main`.

## Test Execution Results

### JUnit 5 (`ExamSystemServiceTest.java`)
- **Result:** `5/5 tests passed` (`exit code 0`)
- **Coverage (IntelliJ IDEA Coverage Runner):**
  - `ExamSystemService`: **96% methods**, **96% lines**
  - `exam` package overall: **75% classes (6/8)**, **37% methods (36/97)**, **45% lines (233/509)**, **50% branches (118/232)** *(Swing UI and console runner are excluded from JUnit execution)*

### Console Verification (`SimpleTestRunner.java`)
```text
TOTAL PASSED: 46 | FAILED: 0
```