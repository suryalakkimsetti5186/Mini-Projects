package com.attendance.service;

import com.attendance.dto.CalculationRequest;
import com.attendance.dto.CalculationResponse;
import com.attendance.dto.MonitorEvent;
import com.attendance.dto.StudentRequest;
import com.attendance.dto.StudentResponse;
import com.attendance.exception.DuplicateStudentException;
import com.attendance.exception.ResourceNotFoundException;
import com.attendance.model.Student;
import com.attendance.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class StudentService {

    private static final double ELIGIBILITY_THRESHOLD = 75.0;

    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final Executor taskExecutor;

    public StudentService(
            StudentRepository studentRepository,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher,
            @Qualifier("attendanceTaskExecutor") Executor taskExecutor
    ) {
        this.studentRepository = studentRepository;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
        this.taskExecutor = taskExecutor;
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
        StudentResponse saved = toResponse(studentRepository.save(student));
        auditLogService.publish("STUDENT_CREATED", "Added ID " + saved.id() + " (" + saved.name() + ", avg " + saved.totAttendance() + "%)");
        eventPublisher.publishEvent(new MonitorEvent("ATTENDANCE_CHANGED", "created:" + saved.id()));
        return saved;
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
        StudentResponse updated = toResponse(studentRepository.save(existing));
        auditLogService.publish("STUDENT_UPDATED", "Updated ID " + updated.id() + " (avg " + updated.totAttendance() + "%)");
        eventPublisher.publishEvent(new MonitorEvent("ATTENDANCE_CHANGED", "updated:" + updated.id()));
        return updated;
    }

    @Transactional
    public void deleteStudent(Integer id) {
        Student existing = findOrThrow(id);
        studentRepository.delete(existing);
        auditLogService.publish("STUDENT_DELETED", "Deleted student ID " + id);
        eventPublisher.publishEvent(new MonitorEvent("ATTENDANCE_CHANGED", "deleted:" + id));
    }

    public CalculationResponse previewCalculation(CalculationRequest request) {
        double s1 = roundTwoDecimals(request.getSubject1());
        double s2 = roundTwoDecimals(request.getSubject2());
        double s3 = roundTwoDecimals(request.getSubject3());
        double average = calculateAverage(s1, s2, s3);
        return new CalculationResponse(s1, s2, s3, average, resolveStatus(average));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getParallelSummary() {
        List<Student> students = studentRepository.findAllByOrderByIdAsc();

        CompletableFuture<Long> eligibleFuture = CompletableFuture.supplyAsync(
                () -> students.stream().filter(s -> s.getTotAttendance() >= ELIGIBILITY_THRESHOLD).count(),
                taskExecutor
        );
        CompletableFuture<Double> avgFuture = CompletableFuture.supplyAsync(
                () -> students.isEmpty()
                        ? 0.0
                        : roundTwoDecimals(students.stream().mapToDouble(Student::getTotAttendance).average().orElse(0.0)),
                taskExecutor
        );

        long eligibleCount = eligibleFuture.join();
        double classAverage = avgFuture.join();
        int totalStudents = students.size();

        return Map.of(
                "totalStudents", totalStudents,
                "eligibleCount", eligibleCount,
                "lowAttendanceCount", totalStudents - eligibleCount,
                "classAverage", classAverage
        );
    }

    @Transactional(readOnly = true)
    public String exportStudentsCsv(String search) {
        List<StudentResponse> students = getAllStudents(search);
        StringBuilder csv = new StringBuilder();
        csv.append("ID,Name,Subject 1,Subject 2,Subject 3,Average,Status\n");
        for (StudentResponse s : students) {
            csv.append(s.id()).append(',')
                    .append(escapeCsv(s.name())).append(',')
                    .append(s.subject1()).append(',')
                    .append(s.subject2()).append(',')
                    .append(s.subject3()).append(',')
                    .append(s.totAttendance()).append(',')
                    .append(escapeCsv(s.status())).append('\n');
        }
        auditLogService.publish("FILE_EXPORT", "Exported " + students.size() + " attendance records to CSV");
        return csv.toString();
    }

    public double calculateAverage(double subject1, double subject2, double subject3) {
        return roundTwoDecimals((subject1 + subject2 + subject3) / 3.0);
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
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
