# Mini Projects

A portfolio of Java and C++ projects that grew from desktop fundamentals into multithreaded Spring Boot web applications. Each project has its own folder and README with setup instructions.

**Author:** [Surya Lakkimsetti](https://github.com/suryalakkimsetti5186) · B.Tech Information Technology (2024 – 2028)

---

## Projects at a Glance

| Project | Stack | What it demonstrates |
|---|---|---|
| [Attendance Management System](./Attendance_system) | Java 21, Spring Boot, Spring Data JPA, MySQL | REST API design, multithreading, producer–consumer queue, live monitoring over SSE, rate limiting, automated tests |
| [Online Quiz System](./Quiz_system) | Java 21, Spring Boot, Spring Data JPA, MySQL | Session-based admin access, server-enforced quiz timer, scheduled tasks, concurrent session handling, automated tests |
| [Hostel Food Feedback System](./HostelFoodFeedback) | Java Swing, JDBC, MySQL | Desktop GUI and database connectivity |
| [Contact Management System](./ContactManagementSystem) | C++ | Singly linked list, pointers, dynamic memory allocation |

---

## Featured: Attendance Management System and Online Quiz System

Both projects started as Java Swing desktop applications and were rebuilt as full-stack Spring Boot web applications (Java 21, MySQL, a browser UI in HTML/CSS/JavaScript).

### Concepts implemented

| Area | How it is used |
|---|---|
| **Thread pools** | A custom `ThreadPoolTaskExecutor` (Attendance: 4 core / 8 max threads, queue capacity 50) runs `@Async` work such as live event broadcasts. |
| **Producer–consumer** | Request threads push audit events into a bounded `ArrayBlockingQueue`; a daemon consumer thread writes them to disk, so database requests never wait on file I/O. |
| **Parallel execution** | Attendance: `CompletableFuture` computes summary statistics in parallel on the thread pool. |
| **Scheduling and shared state** | Quiz: a `@Scheduled` task scans a `ConcurrentHashMap` of active sessions and expires timed-out quizzes on the server, so refreshing the browser cannot reset the timer. |
| **OS and JVM telemetry** | A live monitor reads CPU load, heap vs. physical memory, thread states (`ThreadMXBean`), and disk space through Java Management Extensions and NIO. |
| **File I/O** | Audit logs are appended to disk with `java.nio.file.Files`; reports are exported as CSV. |
| **Networking** | Server-Sent Events (`SseEmitter`) stream live updates to the browser; a per-IP sliding-window filter returns HTTP 429 on request floods and records latency. |
| **Testing** | JUnit 5, MockMvc, and H2 for service and integration tests. |

### Design notes

These projects run on the JVM, so the OS concepts above are application-level (threads, scheduling, I/O, system metrics). Kernel-level topics such as page tables and context switching are not implemented.

---

## Other Projects

**Hostel Food Feedback System** is a Java Swing desktop application where students rate meals and leave comments, stored in MySQL through JDBC.

**Contact Management System** is a menu-driven C++ console application that adds, displays, searches, and deletes contacts, using a singly linked list with manual memory management (`new` and `delete`).

---

## Repository Structure

```text
Mini-Projects
├── Attendance_system          Spring Boot web app (Java 21, MySQL)
│   ├── database/schema.sql
│   ├── pom.xml
│   └── src/{main,test}
├── Quiz_system                Spring Boot web app (Java 21, MySQL)
│   ├── database/schema.sql
│   ├── pom.xml
│   └── src/{main,test}
├── HostelFoodFeedback         Java Swing + JDBC desktop app
├── ContactManagementSystem    C++ console app (linked list)
└── README.md
```

---

## Running the Spring Boot Projects

Requirements: JDK 21, Maven, and MySQL running locally.

1. Set your database connection with environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). Never commit real passwords.
2. Run the tests: `mvn test`
3. Start the app: `mvn spring-boot:run`
4. Open the app in your browser:
   - Attendance system: `http://localhost:8080`
   - Quiz system: `http://localhost:8081`

See each project's own README for details.

---

## Technologies

Java 21 · Spring Boot · Spring Data JPA · JDBC · MySQL · Java Swing · C++ · JUnit 5 · MockMvc · Maven · Git · GitHub

---
