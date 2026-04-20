package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.Comment;
import com.example.onlinecoursesystem.domain.Post;
import com.example.onlinecoursesystem.domain.PostLike;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.CommentRepository;
import com.example.onlinecoursesystem.repository.PostLikeRepository;
import com.example.onlinecoursesystem.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ForumService {
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;

    public List<Post> getAllPosts() {
        return postRepository.findAll();
    }

    public Optional<Post> getPostById(Long id) {
        return postRepository.findById(id);
    }

    @Transactional
    public Post createPost(Post post, User user) {
        post.setUser(user);
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, String content, String imageUrl, User user) {
        Post post = postRepository.findById(postId).orElseThrow();
        Comment comment = new Comment();
        comment.setPost(post);
        comment.setUser(user);
        comment.setContent(content);
        comment.setImageUrl(imageUrl);
        return commentRepository.save(comment);
    }

    @Transactional
    public void toggleLike(Long postId, User user) {
        Post post = postRepository.findById(postId).orElseThrow();
        Optional<PostLike> existingLike = postLikeRepository.findByPostAndUser(post, user);
        if (existingLike.isPresent()) {
            postLikeRepository.delete(existingLike.get());
        } else {
            PostLike like = new PostLike();
            like.setPost(post);
            like.setUser(user);
            postLikeRepository.save(like);
        }
    }

    public boolean isLikedByUser(Long postId, User user) {
        Post post = postRepository.findById(postId).orElseThrow();
        return postLikeRepository.existsByPostAndUser(post, user);
    }

    public List<Comment> getCommentsByPost(Post post) {
        return commentRepository.findByPostOrderByCreatedAtDesc(post);
    }

    @Transactional
    public void deletePost(Long postId, User user) {
        Post post = postRepository.findById(postId).orElseThrow();
        
        // 检查是否是管理员
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ROLE_ADMIN"));
        
        // 只有作者或管理员可以删除
        if (post.getUser().getId().equals(user.getId()) || isAdmin) {
            postRepository.delete(post);
        } else {
            throw new RuntimeException("没有权限删除此帖子");
        }
    }
}
