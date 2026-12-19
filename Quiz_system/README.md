# Online Quiz System

A full-stack **Spring Boot + Java + MySQL** web application migrated from the original Java Swing desktop version, enhanced with **Operating Systems**, **Computer Networks**, and **Multithreading** concepts.

## Features

### Student Portal
- Sign in with Student ID and Name (`POST /api/quiz/start`)
- Server-backed countdown quiz timer (`@Scheduled` expiration reaper + automatic submit on timeout)
- Attempt multiple-choice quizzes with persistent answer state across `Previous` / `Next` and question-number navigation
- Server-side scoring and automatic persistence to MySQL (`student_results` table)

### Admin Portal
- Session-authenticated Admin login (`surya` / `harika` / `navya`)
- Add, view, and delete questions (`questions` table)
- View, search, and export student quiz results to CSV (`GET /api/admin/results/export`)
- **Live Monitor** tab displaying real-time OS, Network, and Thread telemetry

### OS, Networks & Multithreading Concepts Implemented
- **Multithreading & Concurrency:**
  - Custom `ThreadPoolTaskExecutor` (`@Async("quizTaskExecutor")`) for non-blocking SSE event broadcasts
  - `@Scheduled` background tasks for quiz session timeout reaping and live telemetry pulses
  - Thread-safe `ConcurrentHashMap`, `AtomicInteger`, `AtomicLong`, and `CopyOnWriteArrayList`
  - **Producer–Consumer pattern** (`ArrayBlockingQueue` + dedicated daemon consumer thread `quiz-audit-consumer`)
- **Computer Networks:**
  - Real-time HTTP **Server-Sent Events (`SseEmitter`)** streaming live updates to the Admin Live Monitor (`/api/admin/monitor/stream`)
  - Per-IP sliding-window **Rate Limiter** (`NetworkRateLimitFilter`, `429 Too Many Requests`) + client IP & latency request logging
- **Operating Systems:**
  - Live **OS & JVM Telemetry** (`OperatingSystemMXBean`, `ThreadMXBean` thread states, heap/RAM, `FileStore` disk space) via `/api/admin/monitor/snapshot`
  - **File I/O (`java.nio.file.Files`)** writing audit logs to `logs/quiz-audit.log` and exporting downloadable `.csv` result files

## Technologies Used

- Java 21
- Spring Boot 3.3.4 (Spring Web, Spring Data JPA, Bean Validation, `@Async`, `@Scheduled`, `SseEmitter`)
- MySQL 8+ / MySQL Connector/J
- HTML5, CSS3, Vanilla JavaScript (`EventSource` SSE, Fetch API)
- JUnit 5, MockMvc, H2 (for automated tests)

## Project Structure

```text
Quiz_system
├── pom.xml
├── database
│   └── schema.sql
└── src
    ├── main
    │   ├── java/com/quiz
    │   │   ├── QuizSystemApplication.java
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── exception/
    │   │   ├── model/
    │   │   ├── repository/
    │   │   └── service/
    │   └── resources
    │       ├── application.properties
    │       └── static/
    │           ├── index.html
    │           ├── styles.css
    │           └── app.js
    └── test
        ├── java/com/quiz/...
        └── resources/application.properties
```

## Database Configuration

`src/main/resources/application.properties` defaults to your original MySQL setup:

- URL: `jdbc:mysql://localhost:3307/quiz_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
- Username: `root`
- Password: configurable via `DB_PASSWORD` environment variable
- Port: `8081` by default (`SERVER_PORT`)

## How to Run

1. Make sure MySQL is running on `localhost:3307` (or set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
2. Run automated tests:
   ```powershell
   mvn test
   ```
3. Start the Spring Boot application:
   ```powershell
   mvn spring-boot:run
   ```
4. Open `http://localhost:8081` in your browser.

## Author

**Surya Lakkimsetti**
