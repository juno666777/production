package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Post;
import com.example.onlinecoursesystem.domain.PostLike;
import com.example.onlinecoursesystem.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {
    Optional<PostLike> findByPostAndUser(Post post, User user);
    long countByPost(Post post);
    boolean existsByPostAndUser(Post post, User user);
}
