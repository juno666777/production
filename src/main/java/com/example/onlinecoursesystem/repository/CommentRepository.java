package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Comment;
import com.example.onlinecoursesystem.domain.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostOrderByCreatedAtDesc(Post post);
}
