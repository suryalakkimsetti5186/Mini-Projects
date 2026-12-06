package com.quiz;

import com.quiz.repository.QuestionRepository;
import com.quiz.repository.StudentResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class QuizSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private StudentResultRepository studentResultRepository;

    @BeforeEach
    void cleanDb() {
        studentResultRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void adminAndStudentEndToEndFlow() throws Exception {
        // Admin endpoints reject unauthenticated calls
        mockMvc.perform(get("/api/admin/questions"))
                .andExpect(status().isUnauthorized());

        // Invalid admin credentials
        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "surya", "password": "wrong"}
                                """))
                .andExpect(status().isUnauthorized());

        // Valid admin login
        MvcResult loginResult = mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "surya", "password": "2007"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        // Add question
        MvcResult createdQuestion = mockMvc.perform(post("/api/admin/questions")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "questionText": "Which language runs on the JVM?",
                                  "option1": "Java",
                                  "option2": "Python",
                                  "option3": "Ruby",
                                  "option4": "C",
                                  "correctOpt": "Java"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correctOpt").value("Java"))
                .andReturn();

        String qid = createdQuestion.getResponse().getContentAsString().replaceAll(".*\"qid\":(\\d+).*", "$1");

        // Student fetches questions without correctOpt exposed
        mockMvc.perform(get("/api/quiz/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].correctOpt").doesNotExist());

        // Student submits quiz
        mockMvc.perform(post("/api/quiz/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": "23IT001",
                                  "studentName": "Surya",
                                  "answers": { "%s": "Java" }
                                }
                                """.formatted(qid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(1))
                .andExpect(jsonPath("$.totalQuestions").value(1))
                .andExpect(jsonPath("$.percentage").value(100.0));

        // Admin views and searches student results
        mockMvc.perform(get("/api/admin/results").session(adminSession).param("studentId", "23IT001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].score").value(1));

        // Admin deletes question
        mockMvc.perform(delete("/api/admin/questions/" + qid).session(adminSession))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/admin/questions/" + qid).session(adminSession))
                .andExpect(status().isNotFound());
    }
}
