package com.quiz.repository;

import com.quiz.model.StudentResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentResultRepository extends JpaRepository<StudentResult, Integer> {

    List<StudentResult> findAllByOrderByIdDesc();

    List<StudentResult> findByStudentIdIgnoreCaseOrderByIdDesc(String studentId);
}
