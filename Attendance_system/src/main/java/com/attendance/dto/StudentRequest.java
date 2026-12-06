package com.attendance.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class StudentRequest {

    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be a positive number")
    private Integer id;

    @NotBlank(message = "Student name is required")
    @Size(max = 120, message = "Student name must not exceed 120 characters")
    private String name;

    @NotNull(message = "Subject 1 attendance is required")
    @DecimalMin(value = "0.0", message = "Subject 1 attendance must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Subject 1 attendance must be between 0 and 100")
    private Double subject1;

    @NotNull(message = "Subject 2 attendance is required")
    @DecimalMin(value = "0.0", message = "Subject 2 attendance must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Subject 2 attendance must be between 0 and 100")
    private Double subject2;

    @NotNull(message = "Subject 3 attendance is required")
    @DecimalMin(value = "0.0", message = "Subject 3 attendance must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Subject 3 attendance must be between 0 and 100")
    private Double subject3;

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
}
