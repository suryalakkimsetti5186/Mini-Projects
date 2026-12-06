# Online Quiz System

A full-stack **Spring Boot + Java + MySQL** web application migrated from the original Java Swing desktop version.

## Features

### Student Portal
- Sign in with Student ID and Name
- Attempt multiple-choice quizzes with persistent answer state across `Previous` / `Next` and question-number navigation
- Server-side scoring and automatic persistence to MySQL (`student_results` table)
- Immediate score, attempted count, and percentage summary

### Admin Portal
- Session-authenticated Admin login (`surya` / `harika` / `navya`)
- Add new questions (`questions` table) with option validation
- View all questions and delete questions by ID or from the table
- View and search student quiz results by Student ID

## Technologies Used

- Java 21
- Spring Boot 3.3.4 (Spring Web, Spring Data JPA, Bean Validation)
- MySQL 8+ / MySQL Connector/J
- HTML5, CSS3, Vanilla JavaScript (served by Spring Boot)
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
- Port: `8081` by default (configurable via `SERVER_PORT` environment variable)

You can run `database/schema.sql` manually in MySQL or let Hibernate create/update the `questions` and `student_results` tables on startup.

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
