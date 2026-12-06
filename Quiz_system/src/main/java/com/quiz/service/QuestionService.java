package com.quiz.service;

import com.quiz.dto.AdminQuestionResponse;
import com.quiz.dto.QuestionRequest;
import com.quiz.dto.QuizQuestionResponse;
import com.quiz.exception.BadRequestException;
import com.quiz.exception.ResourceNotFoundException;
import com.quiz.model.Question;
import com.quiz.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;

    public QuestionService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminQuestionResponse> getAllAdminQuestions() {
        return questionRepository.findAllByOrderByQidAsc().stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QuizQuestionResponse> getQuizQuestions() {
        return questionRepository.findAllByOrderByQidAsc().stream()
                .map(q -> new QuizQuestionResponse(
                        q.getQid(),
                        q.getQuestionText(),
                        q.getOption1(),
                        q.getOption2(),
                        q.getOption3(),
                        q.getOption4()
                ))
                .toList();
    }

    @Transactional
    public AdminQuestionResponse createQuestion(QuestionRequest request) {
        String text = request.getQuestionText().trim();
        String opt1 = request.getOption1().trim();
        String opt2 = request.getOption2().trim();
        String opt3 = request.getOption3().trim();
        String opt4 = request.getOption4().trim();
        String correct = request.getCorrectOpt().trim();

        if (!correct.equals(opt1) && !correct.equals(opt2) && !correct.equals(opt3) && !correct.equals(opt4)) {
            throw new BadRequestException("Correct option must match one of the four options");
        }

        Question question = new Question(text, opt1, opt2, opt3, opt4, correct);
        return toAdminResponse(questionRepository.save(question));
    }

    @Transactional
    public void deleteQuestion(Integer qid) {
        Question existing = questionRepository.findById(qid)
                .orElseThrow(() -> new ResourceNotFoundException("Question ID " + qid + " not found"));
        questionRepository.delete(existing);
    }

    private AdminQuestionResponse toAdminResponse(Question q) {
        return new AdminQuestionResponse(
                q.getQid(),
                q.getQuestionText(),
                q.getOption1(),
                q.getOption2(),
                q.getOption3(),
                q.getOption4(),
                q.getCorrectOpt()
        );
    }
}
