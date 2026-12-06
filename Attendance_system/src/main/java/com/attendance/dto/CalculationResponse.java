package com.attendance.dto;

public record CalculationResponse(
        Double subject1,
        Double subject2,
        Double subject3,
        Double average,
        String status
) {
}
