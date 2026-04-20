package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserReward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRewardRepository extends JpaRepository<UserReward, Long> {

    List<UserReward> findByUser(User user);
}

