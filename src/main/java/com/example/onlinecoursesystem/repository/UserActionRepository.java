package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.UserAction;
import com.example.onlinecoursesystem.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserActionRepository extends JpaRepository<UserAction, Long> {
    List<UserAction> findByUserOrderByCreatedAtDesc(User user);
}
