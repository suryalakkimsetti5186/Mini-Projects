package com.quiz.service;

import com.quiz.dto.MonitorEvent;
import com.quiz.dto.QuizSubmissionRequest;
import com.quiz.dto.StudentResultResponse;
import com.quiz.exception.BadRequestException;
import com.quiz.model.Question;
import com.quiz.model.StudentResult;
import com.quiz.repository.QuestionRepository;
import com.quiz.repository.StudentResultRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class QuizService {

    private final QuestionRepository questionRepository;
    private final StudentResultRepository studentResultRepository;
    private final QuizSessionService quizSessionService;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    public QuizService(
            QuestionRepository questionRepository,
            StudentResultRepository studentResultRepository,
            QuizSessionService quizSessionService,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.questionRepository = questionRepository;
        this.studentResultRepository = studentResultRepository;
        this.quizSessionService = quizSessionService;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public StudentResultResponse submitQuiz(QuizSubmissionRequest request) {
        quizSessionService.validateAndCompleteSession(request.getSessionId());

        List<Question> questions = questionRepository.findAllByOrderByQidAsc();
        if (questions.isEmpty()) {
            throw new BadRequestException("No quiz questions are available");
        }

        Map<Integer, String> answers = request.getAnswers();
        int score = 0;
        int attempted = 0;

        for (Question question : questions) {
            String selected = answers.get(question.getQid());
            if (selected != null && !selected.isBlank()) {
                attempted++;
                if (selected.trim().equals(question.getCorrectOpt())) {
                    score++;
                }
            }
        }

        StudentResult result = new StudentResult(
                request.getStudentId().trim(),
                request.getStudentName().trim(),
                score,
                questions.size(),
                LocalDate.now(),
                attempted
        );

        StudentResultResponse response = toResponse(studentResultRepository.save(result));
        auditLogService.publish(
                "QUIZ_SUBMITTED",
                response.studentId() + " (" + response.name() + ") scored "
                        + response.score() + "/" + response.totalQuestions()
        );
        eventPublisher.publishEvent(new MonitorEvent("QUIZ_SUBMITTED", response.studentId()));
        return response;
    }

    @Transactional(readOnly = true)
    public List<StudentResultResponse> getResults(String studentId) {
        List<StudentResult> results;
        if (studentId == null || studentId.isBlank()) {
            results = studentResultRepository.findAllByOrderByIdDesc();
        } else {
            results = studentResultRepository.findByStudentIdIgnoreCaseOrderByIdDesc(studentId.trim());
        }
        return results.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public String exportResultsCsv(String studentId) {
        List<StudentResultResponse> results = getResults(studentId);
        StringBuilder csv = new StringBuilder();
        csv.append("Student ID,Student Name,Score,Total Questions,Attempted,Percentage,Quiz Date\n");
        for (StudentResultResponse r : results) {
            csv.append(escapeCsv(r.studentId())).append(',')
                    .append(escapeCsv(r.name())).append(',')
                    .append(r.score()).append(',')
                    .append(r.totalQuestions()).append(',')
                    .append(r.attemptedQuestions()).append(',')
                    .append(r.percentage()).append(',')
                    .append(r.quizDate()).append('\n');
        }
        auditLogService.publish("FILE_EXPORT", "Exported " + results.size() + " student results to CSV");
        return csv.toString();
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

    private StudentResultResponse toResponse(StudentResult result) {
        double percentage = result.getTotalQuestions() == 0
                ? 0.0
                : BigDecimal.valueOf((result.getScore() * 100.0) / result.getTotalQuestions())
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();

        return new StudentResultResponse(
                result.getId(),
                result.getStudentId(),
                result.getName(),
                result.getScore(),
                result.getTotalQuestions(),
                result.getQuizDate(),
                result.getAttemptedQuestions(),
                percentage
        );
    }
}
