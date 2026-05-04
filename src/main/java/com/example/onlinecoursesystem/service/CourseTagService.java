package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseTag;
import com.example.onlinecoursesystem.repository.CourseTagRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseTagService {

    private final CourseTagRepository courseTagRepository;

    public CourseTagService(CourseTagRepository courseTagRepository) {
        this.courseTagRepository = courseTagRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "tags_v2")
    public List<CourseTag> getAllTags() {
        List<CourseTag> tags = courseTagRepository.findAll();
        tags.forEach(tag -> {
            if (tag.getMaterials() != null) {
                tag.getMaterials().size();
            }
        });
        return tags;
    }

    @CacheEvict(value = "tags_v2", allEntries = true)
    public CourseTag createTag(CourseTag tag) {
        return courseTagRepository.save(tag);
    }

    @Transactional
    @CacheEvict(value = "tags_v2", allEntries = true)
    public void deleteTag(Long id) {
        // 先删除关联表中的记录
        courseTagRepository.deleteMaterialTagAssociations(id);
        // 然后删除标签
        courseTagRepository.deleteById(id);
    }
}
