package com.attendance.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "student")
public class Student {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "subject1", nullable = false)
    private Double subject1;

    @Column(name = "subject2", nullable = false)
    private Double subject2;

    @Column(name = "subject3", nullable = false)
    private Double subject3;

    @Column(name = "tot_attendance", nullable = false)
    private Double totAttendance;

    public Student() {
    }

    public Student(Integer id, String name, Double subject1, Double subject2, Double subject3, Double totAttendance) {
        this.id = id;
        this.name = name;
        this.subject1 = subject1;
        this.subject2 = subject2;
        this.subject3 = subject3;
        this.totAttendance = totAttendance;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getSubject1() {
        return subject1;
    }

    public void setSubject1(Double subject1) {
        this.subject1 = subject1;
    }

    public Double getSubject2() {
        return subject2;
    }

    public void setSubject2(Double subject2) {
        this.subject2 = subject2;
    }

    public Double getSubject3() {
        return subject3;
    }

    public void setSubject3(Double subject3) {
        this.subject3 = subject3;
    }

    public Double getTotAttendance() {
        return totAttendance;
    }

    public void setTotAttendance(Double totAttendance) {
        this.totAttendance = totAttendance;
    }
}
