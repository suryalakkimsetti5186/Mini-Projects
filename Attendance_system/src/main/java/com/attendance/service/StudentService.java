package com.attendance.service;

import com.attendance.dto.CalculationRequest;
import com.attendance.dto.CalculationResponse;
import com.attendance.dto.StudentRequest;
import com.attendance.dto.StudentResponse;
import com.attendance.exception.DuplicateStudentException;
import com.attendance.exception.ResourceNotFoundException;
import com.attendance.model.Student;
import com.attendance.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class StudentService {

    private static final double ELIGIBILITY_THRESHOLD = 75.0;

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents(String search) {
        List<Student> students;
        if (search == null || search.isBlank()) {
            students = studentRepository.findAllByOrderByIdAsc();
        } else {
            String trimmed = search.trim();
            students = studentRepository.findAllByOrderByIdAsc().stream()
                    .filter(s -> s.getName().toLowerCase().contains(trimmed.toLowerCase())
                            || String.valueOf(s.getId()).contains(trimmed))
                    .toList();
        }
        return students.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Integer id) {
        Student student = findOrThrow(id);
        return toResponse(student);
    }

    @Transactional
    public StudentResponse createStudent(StudentRequest request) {
        if (studentRepository.existsById(request.getId())) {
            throw new DuplicateStudentException("Student with ID " + request.getId() + " already exists");
        }
        double average = calculateAverage(request.getSubject1(), request.getSubject2(), request.getSubject3());
        Student student = new Student(
                request.getId(),
                request.getName().trim(),
                roundTwoDecimals(request.getSubject1()),
                roundTwoDecimals(request.getSubject2()),
                roundTwoDecimals(request.getSubject3()),
                average
        );
        return toResponse(studentRepository.save(student));
    }

    @Transactional
    public StudentResponse updateStudent(Integer id, StudentRequest request) {
        Student existing = findOrThrow(id);
        double average = calculateAverage(request.getSubject1(), request.getSubject2(), request.getSubject3());
        existing.setName(request.getName().trim());
        existing.setSubject1(roundTwoDecimals(request.getSubject1()));
        existing.setSubject2(roundTwoDecimals(request.getSubject2()));
        existing.setSubject3(roundTwoDecimals(request.getSubject3()));
        existing.setTotAttendance(average);
        return toResponse(studentRepository.save(existing));
    }

    @Transactional
    public void deleteStudent(Integer id) {
        Student existing = findOrThrow(id);
        studentRepository.delete(existing);
    }

    public CalculationResponse previewCalculation(CalculationRequest request) {
        double s1 = roundTwoDecimals(request.getSubject1());
        double s2 = roundTwoDecimals(request.getSubject2());
        double s3 = roundTwoDecimals(request.getSubject3());
        double average = calculateAverage(s1, s2, s3);
        return new CalculationResponse(s1, s2, s3, average, resolveStatus(average));
    }

    public double calculateAverage(double subject1, double subject2, double subject3) {
        return roundTwoDecimals((subject1 + subject2 + subject3) / 3.0);
    }

    private Student findOrThrow(Integer id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student with ID " + id + " not found"));
    }

    private StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getName(),
                student.getSubject1(),
                student.getSubject2(),
                student.getSubject3(),
                student.getTotAttendance(),
                resolveStatus(student.getTotAttendance())
        );
    }

    private String resolveStatus(double average) {
        return average >= ELIGIBILITY_THRESHOLD ? "Eligible" : "Low Attendance";
    }

    private double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
