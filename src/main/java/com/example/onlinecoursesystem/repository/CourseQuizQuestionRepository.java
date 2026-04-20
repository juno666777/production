package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseQuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseQuizQuestionRepository extends JpaRepository<CourseQuizQuestion, Long> {

    List<CourseQuizQuestion> findByMaterial_Id(Long materialId);
}

