package com.attendance.controller;

import com.attendance.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StudentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @BeforeEach
    void cleanDb() {
        studentRepository.deleteAll();
    }

    @Test
    void fullCrudAndCalculateWorkflow() throws Exception {
        mockMvc.perform(post("/api/students/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject1": 80, "subject2": 90, "subject3": 85}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(85.0))
                .andExpect(jsonPath("$.status").value("Eligible"));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": 101, "name": "Surya", "subject1": 80, "subject2": 90, "subject3": 85}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.totAttendance").value(85.0));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": 101, "name": "Duplicate", "subject1": 80, "subject2": 80, "subject3": 80}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Surya"));

        mockMvc.perform(get("/api/students/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.eligibleCount").value(1))
                .andExpect(jsonPath("$.classAverage").value(85.0));

        mockMvc.perform(get("/api/students/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attendance-report.csv")))
                .andExpect(content().string(containsString("101,Surya,80.0,90.0,85.0,85.0,Eligible")));

        mockMvc.perform(get("/api/monitor/snapshot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.osMetrics.availableProcessors").value(greaterThan(0)))
                .andExpect(jsonPath("$.threadMetrics.liveThreads").value(greaterThan(0)))
                .andExpect(jsonPath("$.networkMetrics.totalApiRequests").value(greaterThan(0)));

        mockMvc.perform(put("/api/students/101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": 101, "name": "Surya Updated", "subject1": 60, "subject2": 65, "subject3": 70}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totAttendance").value(65.0))
                .andExpect(jsonPath("$.status").value("Low Attendance"));

        mockMvc.perform(get("/api/students").param("search", "Updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/students/101"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/101"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsOutOfRangeAttendance() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": 102, "name": "Invalid", "subject1": 120, "subject2": 80, "subject3": 80}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.subject1").exists());
    }
}
