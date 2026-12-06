CREATE DATABASE IF NOT EXISTS attendance_system;
USE attendance_system;

CREATE TABLE IF NOT EXISTS student (
    id INT NOT NULL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    subject1 DOUBLE NOT NULL,
    subject2 DOUBLE NOT NULL,
    subject3 DOUBLE NOT NULL,
    tot_attendance DOUBLE NOT NULL
);
