package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseQuizAttempt;
import com.example.onlinecoursesystem.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseQuizAttemptRepository extends JpaRepository<CourseQuizAttempt, Long> {

    List<CourseQuizAttempt> findByUserAndMaterialOrderByCreatedAtDesc(User user, CourseMaterial material);
    void deleteByMaterial(CourseMaterial material);
}

