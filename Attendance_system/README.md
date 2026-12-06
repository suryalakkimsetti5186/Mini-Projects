# Attendance Management System

A full-stack **Spring Boot + Java + MySQL** web application migrated from the original Java Swing desktop version.

## Features

- Add, edit, and delete student attendance records in MySQL (`student` table)
- Calculate subject average percentage (`(subject1 + subject2 + subject3) / 3`) and eligibility status (`>= 75%`)
- Live summary dashboard (Total Students, Class Average, Eligible count, Low Attendance count)
- Search records by Student ID or Name
- Input validation and structured JSON error handling via REST API

## Technologies Used

- Java 21
- Spring Boot 3.3.4 (Spring Web, Spring Data JPA, Bean Validation)
- MySQL 8+ / MySQL Connector/J
- HTML5, CSS3, Vanilla JavaScript (served by Spring Boot)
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
    │   │   ├── controller/StudentController.java
    │   │   ├── dto/
    │   │   ├── exception/
    │   │   ├── model/Student.java
    │   │   ├── repository/StudentRepository.java
    │   │   └── service/StudentService.java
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

## REST API Endpoints

- `GET /api/students` (optional `?search=...`) — List all student records
- `GET /api/students/{id}` — Get a single student record
- `POST /api/students` — Create a new student record
- `PUT /api/students/{id}` — Update an existing student record
- `DELETE /api/students/{id}` — Delete a student record
- `POST /api/students/calculate` — Preview average percentage without saving

## Database Configuration

`src/main/resources/application.properties` defaults to your original MySQL settings:

- URL: `jdbc:mysql://localhost:3307/attendance_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
- Username: `root`
- Password: configurable via `DB_PASSWORD` environment variable (defaults to the original configuration)

You can also run `database/schema.sql` manually in MySQL if needed, or let Hibernate create/update the `student` table automatically on startup.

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
