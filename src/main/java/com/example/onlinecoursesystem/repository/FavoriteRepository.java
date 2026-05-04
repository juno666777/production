package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.Favorite;
import com.example.onlinecoursesystem.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByUserOrderByCreatedAtDesc(User user);
    Optional<Favorite> findByUserAndMaterial(User user, CourseMaterial material);
    boolean existsByUserAndMaterial(User user, CourseMaterial material);
    void deleteByMaterial(CourseMaterial material);
}
