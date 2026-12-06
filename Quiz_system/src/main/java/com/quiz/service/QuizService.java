package com.quiz.service;

import com.quiz.dto.QuizSubmissionRequest;
import com.quiz.dto.StudentResultResponse;
import com.quiz.exception.BadRequestException;
import com.quiz.model.Question;
import com.quiz.model.StudentResult;
import com.quiz.repository.QuestionRepository;
import com.quiz.repository.StudentResultRepository;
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

    public QuizService(QuestionRepository questionRepository, StudentResultRepository studentResultRepository) {
        this.questionRepository = questionRepository;
        this.studentResultRepository = studentResultRepository;
    }

    @Transactional
    public StudentResultResponse submitQuiz(QuizSubmissionRequest request) {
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

        return toResponse(studentResultRepository.save(result));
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
