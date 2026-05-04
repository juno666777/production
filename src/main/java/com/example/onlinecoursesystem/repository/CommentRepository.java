package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Comment;
import com.example.onlinecoursesystem.domain.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostOrderByCreatedAtDesc(Post post);
    
    @Query("SELECT c FROM Comment c WHERE c.post = :post AND c.isDeleted = false ORDER BY c.createdAt DESC")
    List<Comment> findByPostAndNotDeleted(@Param("post") Post post);
}
