# Attendance Management System

A full-stack **Spring Boot + Java + MySQL** web application migrated from the original Java Swing desktop version, enhanced with **Operating Systems**, **Computer Networks**, and **Multithreading** concepts.

## Features

- Add, edit, and delete student attendance records in MySQL (`student` table)
- Calculate subject average percentage (`(subject1 + subject2 + subject3) / 3`) and eligibility status (`>= 75%`)
- Live summary dashboard (Total Students, Class Average, Eligible count, Low Attendance count)
- Search records by Student ID or Name and export records as CSV (`GET /api/students/export`)
- **Live Monitor** tab displaying real-time OS, Network, and Thread telemetry

### OS, Networks & Multithreading Concepts Implemented
- **Multithreading & Concurrency:**
  - Custom `ThreadPoolTaskExecutor` (`attendanceTaskExecutor`) with `@Async` live event broadcasting and `CompletableFuture` parallel summary calculation (`GET /api/students/summary`)
  - `@Scheduled` telemetry heartbeat pulses and thread-safe `CopyOnWriteArrayList`, `ConcurrentHashMap`, and `AtomicLong`
  - **Producer–Consumer pattern** (`ArrayBlockingQueue` + daemon thread `attendance-audit-consumer`)
- **Computer Networks:**
  - Real-time HTTP **Server-Sent Events (`SseEmitter`)** streaming attendance updates and system telemetry (`/api/monitor/stream`)
  - Per-IP sliding-window **Rate Limiter** (`NetworkRateLimitFilter`, `429 Too Many Requests`) + client IP & latency request log
- **Operating Systems:**
  - Live **OS & JVM Telemetry** (`OperatingSystemMXBean`, `ThreadMXBean` thread states, heap/RAM, `FileStore` disk space) via `/api/monitor/snapshot`
  - **OS File I/O (`java.nio.file.Files`)** writing audit logs to `logs/attendance-audit.log` and exporting `attendance-report.csv`

## Technologies Used

- Java 21
- Spring Boot 3.3.4 (Spring Web, Spring Data JPA, Bean Validation, `@Async`, `@Scheduled`, `SseEmitter`)
- MySQL 8+ / MySQL Connector/J
- HTML5, CSS3, Vanilla JavaScript (`EventSource` SSE, Fetch API)
- JUnit 5, MockMvc, H2 (for automated tests)

## Project Structure

```text
Attendance_system
├── pom.xml
├── database
│   └── schema.sql
└── src
    ├── main
    │   ├── java/com/attendance
    │   │   ├── AttendanceSystemApplication.java
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── exception/
    │   │   ├── model/Student.java
    │   │   ├── repository/StudentRepository.java
    │   │   └── service/
    │   └── resources
    │       ├── application.properties
    │       └── static/
    │           ├── index.html
    │           ├── styles.css
    │           └── app.js
    └── test
        ├── java/com/attendance/...
        └── resources/application.properties
```

## How to Run

1. Make sure MySQL is running on `localhost:3307` (or set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables).
2. Run tests:
   ```powershell
   mvn test
   ```
3. Start the Spring Boot application:
   ```powershell
   mvn spring-boot:run
   ```
4. Open `http://localhost:8080` in your browser.

## Author

**Surya Lakkimsetti**

GitHub: https://github.com/suryalakkimsetti5186
