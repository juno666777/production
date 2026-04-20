package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseCategory;
import com.example.onlinecoursesystem.repository.CourseCategoryRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseCategoryService {

    private final CourseCategoryRepository courseCategoryRepository;

    public CourseCategoryService(CourseCategoryRepository courseCategoryRepository) {
        this.courseCategoryRepository = courseCategoryRepository;
    }



    @Cacheable(value = "categories")
    public List<CourseCategory> getAllCategories() {
        return courseCategoryRepository.findAll();
    }

    @CacheEvict(value = "categories", allEntries = true)
    public CourseCategory createCategory(CourseCategory category) {
        return courseCategoryRepository.save(category);
    }

    @CacheEvict(value = "categories", allEntries = true)
    public void deleteCategory(Long id) {
        courseCategoryRepository.deleteById(id);
    }
}
