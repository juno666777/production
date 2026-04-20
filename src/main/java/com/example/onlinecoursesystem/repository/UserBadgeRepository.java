package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Badge;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserBadge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserBadgeRepository extends JpaRepository<UserBadge, Long> {

    List<UserBadge> findByUser(User user);

    Optional<UserBadge> findByUserAndBadge(User user, Badge badge);
}

