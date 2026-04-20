package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseTag;
import com.example.onlinecoursesystem.service.CourseTagService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class CourseTagController {

    private final CourseTagService courseTagService;

    public CourseTagController(CourseTagService courseTagService) {
        this.courseTagService = courseTagService;
    }

    @GetMapping
    public List<CourseTag> getAllTags() {
        return courseTagService.getAllTags();
    }

    @PostMapping
    public CourseTag createTag(@RequestBody CourseTag tag) {
        return courseTagService.createTag(tag);
    }
}
