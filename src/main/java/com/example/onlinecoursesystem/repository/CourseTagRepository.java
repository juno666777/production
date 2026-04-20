package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CourseTagRepository extends JpaRepository<CourseTag, Long> {
    @Modifying
    @Query(value = "DELETE FROM material_tags WHERE tag_id = :tagId", nativeQuery = true)
    void deleteMaterialTagAssociations(Long tagId);
}
  