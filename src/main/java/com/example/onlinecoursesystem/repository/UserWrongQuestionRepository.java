package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.UserWrongQuestion;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserWrongQuestionRepository extends JpaRepository<UserWrongQuestion, Long> {

    /**
     * 根据用户ID获取错题列表
     */
    List<UserWrongQuestion> findByUser(User user);

    /**
     * 根据用户ID和课程资料ID获取错题列表
     */
    List<UserWrongQuestion> findByUserAndMaterialId(User user, Long materialId);

    /**
     * 检查用户是否已经做错过某道题
     */
    boolean existsByUserAndQuestion(User user, String question);

    void deleteByMaterial(CourseMaterial material);
}
