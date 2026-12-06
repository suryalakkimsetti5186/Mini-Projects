package com.attendance.dto;

public record StudentResponse(
        Integer id,
        String name,
        Double subject1,
        Double subject2,
        Double subject3,
        Double totAttendance,
        String status
) {
}
