package com.attendance.service;

import com.attendance.dto.CalculationRequest;
import com.attendance.dto.CalculationResponse;
import com.attendance.dto.StudentRequest;
import com.attendance.dto.StudentResponse;
import com.attendance.exception.DuplicateStudentException;
import com.attendance.exception.ResourceNotFoundException;
import com.attendance.model.Student;
import com.attendance.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private StudentService studentService;

    @BeforeEach
    void setUp() {
        Executor directExecutor = Runnable::run;
        studentService = new StudentService(studentRepository, auditLogService, eventPublisher, directExecutor);
    }

    @Test
    void createStudentCalculatesRoundedAverageAndEligibility() {
        StudentRequest request = new StudentRequest();
        request.setId(101);
        request.setName("Surya");
        request.setSubject1(80.0);
        request.setSubject2(90.0);
        request.setSubject3(86.0);

        when(studentRepository.existsById(101)).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentResponse response = studentService.createStudent(request);

        verify(auditLogService).publish(any(), any());
        assertThat(response.id()).isEqualTo(101);
        assertThat(response.name()).isEqualTo("Surya");
        assertThat(response.totAttendance()).isEqualTo(85.33);
        assertThat(response.status()).isEqualTo("Eligible");
    }

    @Test
    void createStudentThrowsWhenIdAlreadyExists() {
        StudentRequest request = new StudentRequest();
        request.setId(101);
        request.setName("Surya");
        request.setSubject1(75.0);
        request.setSubject2(75.0);
        request.setSubject3(75.0);

        when(studentRepository.existsById(101)).thenReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(request))
                .isInstanceOf(DuplicateStudentException.class)
                .hasMessageContaining("101");
    }

    @Test
    void previewCalculationMarksBelow75AsLowAttendance() {
        CalculationRequest request = new CalculationRequest();
        request.setSubject1(70.0);
        request.setSubject2(74.0);
        request.setSubject3(72.0);

        CalculationResponse response = studentService.previewCalculation(request);

        assertThat(response.average()).isEqualTo(72.0);
        assertThat(response.status()).isEqualTo("Low Attendance");
    }

    @Test
    void getStudentByIdThrowsWhenMissing() {
        when(studentRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudentById(999))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void getParallelSummaryComputesAggregatesAndCsvExports() {
        Student s1 = new Student(101, "Surya", 80.0, 90.0, 85.0, 85.0);
        Student s2 = new Student(102, "Ananya, K", 60.0, 70.0, 65.0, 65.0);
        when(studentRepository.findAllByOrderByIdAsc()).thenReturn(List.of(s1, s2));

        Map<String, Object> summary = studentService.getParallelSummary();
        String csv = studentService.exportStudentsCsv(null);

        assertThat(summary.get("totalStudents")).isEqualTo(2);
        assertThat(summary.get("eligibleCount")).isEqualTo(1L);
        assertThat(summary.get("lowAttendanceCount")).isEqualTo(1L);
        assertThat(summary.get("classAverage")).isEqualTo(75.0);
        assertThat(csv).contains("101,Surya,80.0,90.0,85.0,85.0,Eligible");
        assertThat(csv).contains("102,\"Ananya, K\",60.0,70.0,65.0,65.0,Low Attendance");
    }
}
