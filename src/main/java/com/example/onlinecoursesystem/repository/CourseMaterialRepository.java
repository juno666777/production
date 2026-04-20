package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseMaterialRepository extends JpaRepository<CourseMaterial, Long>, JpaSpecificationExecutor<CourseMaterial> {
    
    @Query("SELECT DISTINCT m FROM CourseMaterial m LEFT JOIN FETCH m.category LEFT JOIN FETCH m.tags WHERE m.id = :id")
    Optional<CourseMaterial> findByIdWithDetails(@Param("id") Long id);
    
    Page<CourseMaterial> findByCategoryId(Long categoryId, Pageable pageable);
    
    @Query("SELECT m FROM CourseMaterial m JOIN m.tags t WHERE t.id = :tagId")
    Page<CourseMaterial> findByTags_IdWithTags(@Param("tagId") Long tagId, Pageable pageable);
    
    @Query(value = "SELECT m FROM CourseMaterial m JOIN m.tags t WHERE t.id IN :tagIds", 
           countQuery = "SELECT COUNT(m) FROM CourseMaterial m JOIN m.tags t WHERE t.id IN :tagIds")
    Page<CourseMaterial> findByTagsIdInWithTags(@Param("tagIds") List<Long> tagIds, Pageable pageable);
    
    @Query("SELECT m FROM CourseMaterial m WHERE m.title LIKE %:keyword% OR m.content LIKE %:keyword%")
    Page<CourseMaterial> searchMaterials(@Param("keyword") String keyword, Pageable pageable);
    
    @Query("SELECT DISTINCT m FROM CourseMaterial m LEFT JOIN FETCH m.tags")
    Page<CourseMaterial> findAllWithTags(Pageable pageable);
    
    @Query("SELECT m FROM CourseMaterial m LEFT JOIN FETCH m.tags WHERE m.category.id = :categoryId")
    Page<CourseMaterial> findByCategory_IdWithTags(@Param("categoryId") Long categoryId, Pageable pageable);
}
