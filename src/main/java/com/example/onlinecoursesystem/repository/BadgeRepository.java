package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Badge;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BadgeRepository extends JpaRepository<Badge, Long> {

    Optional<Badge> findByMaterial(CourseMaterial material);
    void deleteByMaterial(CourseMaterial material);
}

