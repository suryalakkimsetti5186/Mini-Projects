package com.quiz.service;

import com.quiz.dto.QuizSubmissionRequest;
import com.quiz.dto.StudentResultResponse;
import com.quiz.exception.BadRequestException;
import com.quiz.model.Question;
import com.quiz.model.StudentResult;
import com.quiz.repository.QuestionRepository;
import com.quiz.repository.StudentResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private StudentResultRepository studentResultRepository;

    @Mock
    private QuizSessionService quizSessionService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private QuizService quizService;

    @Test
    void submitQuizGradesAnswersAndSavesAttemptedCount() {
        Question q1 = new Question("2 + 2 = ?", "3", "4", "5", "6", "4");
        q1.setQid(1);
        Question q2 = new Question("Capital of France?", "Berlin", "Madrid", "Paris", "Rome", "Paris");
        q2.setQid(2);
        Question q3 = new Question("Java keyword for inheritance?", "extends", "implements", "super", "import", "extends");
        q3.setQid(3);

        when(questionRepository.findAllByOrderByQidAsc()).thenReturn(List.of(q1, q2, q3));
        when(studentResultRepository.save(any(StudentResult.class))).thenAnswer(inv -> inv.getArgument(0));

        QuizSubmissionRequest request = new QuizSubmissionRequest();
        request.setStudentId("23IT001");
        request.setStudentName("Surya");
        request.setSessionId("sess-1");
        request.setAnswers(Map.of(1, "4", 2, "Madrid"));

        StudentResultResponse response = quizService.submitQuiz(request);

        verify(quizSessionService).validateAndCompleteSession("sess-1");
        verify(auditLogService).publish(any(), any());
        assertThat(response.studentId()).isEqualTo("23IT001");
        assertThat(response.score()).isEqualTo(1);
        assertThat(response.attemptedQuestions()).isEqualTo(2);
        assertThat(response.totalQuestions()).isEqualTo(3);
        assertThat(response.percentage()).isEqualTo(33.33);
    }

    @Test
    void submitQuizThrowsWhenNoQuestionsExist() {
        when(questionRepository.findAllByOrderByQidAsc()).thenReturn(List.of());

        QuizSubmissionRequest request = new QuizSubmissionRequest();
        request.setStudentId("23IT001");
        request.setStudentName("Surya");
        request.setAnswers(Map.of());

        assertThatThrownBy(() -> quizService.submitQuiz(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("No quiz questions");
    }

    @Test
    void exportResultsCsvFormatsHeaderAndRows() {
        StudentResult result = new StudentResult("23IT001", "Surya, L", 2, 3, LocalDate.of(2026, 12, 19), 3);
        when(studentResultRepository.findAllByOrderByIdDesc()).thenReturn(List.of(result));

        String csv = quizService.exportResultsCsv(null);

        assertThat(csv).startsWith("Student ID,Student Name,Score,Total Questions,Attempted,Percentage,Quiz Date\n");
        assertThat(csv).contains("23IT001,\"Surya, L\",2,3,3,66.67,2026-12-19");
    }
}
