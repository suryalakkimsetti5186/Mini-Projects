package com.attendance.repository;

import com.attendance.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    List<Student> findAllByOrderByIdAsc();

    List<Student> findByNameContainingIgnoreCaseOrderByIdAsc(String name);
}
