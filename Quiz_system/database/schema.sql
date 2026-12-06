CREATE DATABASE IF NOT EXISTS quiz_system;
USE quiz_system;

CREATE TABLE IF NOT EXISTS questions (
    qid INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question_text VARCHAR(1000) NOT NULL,
    option1 VARCHAR(500) NOT NULL,
    option2 VARCHAR(500) NOT NULL,
    option3 VARCHAR(500) NOT NULL,
    option4 VARCHAR(500) NOT NULL,
    correctopt VARCHAR(500) NOT NULL
);

CREATE TABLE IF NOT EXISTS student_results (
    sno INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(64) NOT NULL,
    name VARCHAR(120) NOT NULL,
    score INT NOT NULL,
    total_questions INT NOT NULL,
    quiz_date DATE NOT NULL,
    attempted_questions INT NOT NULL
);
