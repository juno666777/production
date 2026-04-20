package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseCategory;
import com.example.onlinecoursesystem.service.CourseCategoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CourseCategoryController {

    private final CourseCategoryService courseCategoryService;

    public CourseCategoryController(CourseCategoryService courseCategoryService) {
        this.courseCategoryService = courseCategoryService;
    }

    @GetMapping
    public List<CourseCategory> getAllCategories() {
        return courseCategoryService.getAllCategories();
    }

    @PostMapping
    public CourseCategory createCategory(@RequestBody CourseCategory category) {
        return courseCategoryService.createCategory(category);
    }
}
