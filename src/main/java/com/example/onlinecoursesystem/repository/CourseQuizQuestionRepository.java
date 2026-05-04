package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseQuizQuestion;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseQuizQuestionRepository extends JpaRepository<CourseQuizQuestion, Long> {

    List<CourseQuizQuestion> findByMaterial_Id(Long materialId);
    void deleteByMaterial(CourseMaterial material);
}

