package com.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class QuestionRequest {

    @NotBlank(message = "Question text is required")
    @Size(max = 1000, message = "Question text must not exceed 1000 characters")
    private String questionText;

    @NotBlank(message = "Option 1 is required")
    @Size(max = 500, message = "Option 1 must not exceed 500 characters")
    private String option1;

    @NotBlank(message = "Option 2 is required")
    @Size(max = 500, message = "Option 2 must not exceed 500 characters")
    private String option2;

    @NotBlank(message = "Option 3 is required")
    @Size(max = 500, message = "Option 3 must not exceed 500 characters")
    private String option3;

    @NotBlank(message = "Option 4 is required")
    @Size(max = 500, message = "Option 4 must not exceed 500 characters")
    private String option4;

    @NotBlank(message = "Correct option is required")
    @Size(max = 500, message = "Correct option must not exceed 500 characters")
    private String correctOpt;

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getOption1() {
        return option1;
    }

    public void setOption1(String option1) {
        this.option1 = option1;
    }

    public String getOption2() {
        return option2;
    }

    public void setOption2(String option2) {
        this.option2 = option2;
    }

    public String getOption3() {
        return option3;
    }

    public void setOption3(String option3) {
        this.option3 = option3;
    }

    public String getOption4() {
        return option4;
    }

    public void setOption4(String option4) {
        this.option4 = option4;
    }

    public String getCorrectOpt() {
        return correctOpt;
    }

    public void setCorrectOpt(String correctOpt) {
        this.correctOpt = correctOpt;
    }
}
