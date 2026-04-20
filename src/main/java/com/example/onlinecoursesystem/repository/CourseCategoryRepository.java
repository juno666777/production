package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseCategoryRepository extends JpaRepository<CourseCategory, Long> {
}
