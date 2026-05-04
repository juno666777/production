package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.Comment;
import com.example.onlinecoursesystem.domain.Post;
import com.example.onlinecoursesystem.domain.PostLike;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.*;
import com.example.onlinecoursesystem.service.SimpleModerationService;
import com.example.onlinecoursesystem.service.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ForumService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ForumService.class);
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final SimpleModerationService moderationService;
    private final AiService aiService;

    public List<Post> getAllPosts() {
        return postRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<Post> getPostById(Long id) {
        return postRepository.findById(id);
    }

    @Transactional
    public Post createPost(Post post, User user) {
        SimpleModerationService.ModerationResult result = moderationService.moderate(post.getTitle() + " " + post.getContent());
        if (result.isFlagged()) {
            throw new RuntimeException(result.getMessage());
        }
        post.setUser(user);
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, String content, String imageUrl, User user) {
        SimpleModerationService.ModerationResult result = moderationService.moderate(content);
        if (result.isFlagged()) {
            throw new RuntimeException(result.getMessage());
        }

        Post post = postRepository.findById(postId).orElseThrow();
        Comment comment = new Comment();
        comment.setPost(post);
        comment.setUser(user);
        comment.setContent(content);
        comment.setImageUrl(imageUrl);
        comment.setIsReported(false);
        comment.setIsDeleted(false);
        comment.setReportCount(0);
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
        return commentRepository.findByPostAndNotDeleted(post);
    }

    @Transactional
    public boolean reportPost(Long postId, String reason, User reporter) {
        Post post = postRepository.findById(postId).orElseThrow();
        boolean aiDeleted = false;
        
        try {
            String systemPrompt = "你是一个严格的社区安全专家。你的任务是分析帖子标题和内容是否违反社区规则。\n" +
                    "违规标准：\n" +
                    "1. 辱骂/脏话：包含直白或谐音的辱骂、脏话（如：草、泥马、傻X等）。\n" +
                    "2. 人身攻击：针对个人的恶意攻击。\n" +
                    "3. 违法违规：暴力、色情、违法信息。\n" +
                    "你必须严格执行规则。如果内容包含上述任何一项，必须判定为违规。";
            
            String userQuestion = "待分析帖子标题：\"" + post.getTitle() + "\"\n" +
                    "待分析帖子内容：\"" + post.getContent() + "\"\n\n" +
                    "请仅回答以下固定格式，不要有任何其他文字：\n" +
                    "判定：[违规/不违规]";
            
            String aiResult = aiService.chat(systemPrompt, userQuestion);
            if (aiResult != null) {
                String cleanResult = aiResult.replaceAll("\\s+", "")
                        .replace("[", "").replace("]", "")
                        .replace("(", "").replace(")", "")
                        .replace("{", "").replace("}", "")
                        .replace("【", "").replace("】", "");
                
                log.info("AI Moderation Result for post {}: {} (Cleaned: {})", postId, aiResult, cleanResult);
                
                if (cleanResult.contains("判定：违规") && !cleanResult.contains("判定：不违规")) {
                    postRepository.delete(post);
                    aiDeleted = true;
                }
            }
        } catch (Exception e) {
            log.error("AI审核帖子失败: {}", e.getMessage(), e);
        }
        
        if (!aiDeleted) {
            int count = post.getReportCount() != null ? post.getReportCount() : 0;
            post.setReportCount(count + 1);
            post.setIsReported(true);
            post.setReportReason(reason);
            postRepository.save(post);
        }
        return aiDeleted;
    }

    @Transactional
    public boolean reportComment(Long commentId, String reason, User reporter) {
        Comment comment = commentRepository.findById(commentId).orElseThrow();
        boolean aiDeleted = false;
        
        try {
            String systemPrompt = "你是一个严格的社区安全专家。你的任务是分析用户评论是否违反社区规则。\n" +
                    "违规标准：\n" +
                    "1. 辱骂/脏话：包含直白或谐音的辱骂、脏话（如：草、泥马、傻X等）。\n" +
                    "2. 人身攻击：针对个人的恶意攻击。\n" +
                    "3. 违法违规：暴力、色情、违法信息。\n" +
                    "你必须严格执行规则。如果内容包含上述任何一项，必须判定为违规。";
            
            String userQuestion = "待分析评论内容：\"" + comment.getContent() + "\"\n\n" +
                    "请仅回答以下固定格式，不要有任何其他文字：\n" +
                    "判定：[违规/不违规]";
            
            String aiResult = aiService.chat(systemPrompt, userQuestion);
            if (aiResult != null) {
                // 统一转为大写并移除干扰字符
                String cleanResult = aiResult.replaceAll("\\s+", "")
                        .replace("[", "").replace("]", "")
                        .replace("(", "").replace(")", "")
                        .replace("{", "").replace("}", "")
                        .replace("【", "").replace("】", "");
                
                log.info("AI Moderation Result for comment {}: {} (Cleaned: {})", commentId, aiResult, cleanResult);
                
                if (cleanResult.contains("判定：违规") && !cleanResult.contains("判定：不违规")) {
                    comment.setIsDeleted(true);
                    aiDeleted = true;
                }
            }
        } catch (Exception e) {
            log.error("AI审核失败: {}", e.getMessage(), e);
        }
        
        int count = comment.getReportCount() != null ? comment.getReportCount() : 0;
        comment.setReportCount(count + 1);
        comment.setIsReported(true);
        comment.setReportReason(reason);
        commentRepository.save(comment);
        return aiDeleted;
    }

    @Transactional
    public void deleteComment(Long commentId, User user) {
        Comment comment = commentRepository.findById(commentId).orElseThrow();
        
        // 检查是否是管理员
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ROLE_ADMIN"));
        
        if (isAdmin) {
            comment.setIsDeleted(true);
            commentRepository.save(comment);
            log.info("Comment {} deleted by admin {}", commentId, user.getUsername());
        } else {
            throw new RuntimeException("没有权限删除此评论，仅限管理员操作");
        }
    }

    @Transactional
    public void deletePost(Long postId, User user) {
        Post post = postRepository.findById(postId).orElseThrow();
        
        // 检查是否是管理员
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ROLE_ADMIN"));
        
        // 只有管理员可以删除
        if (isAdmin) {
            postRepository.delete(post);
            log.info("Post {} deleted by admin {}", postId, user.getUsername());
        } else {
            throw new RuntimeException("没有权限删除此帖子，仅限管理员操作");
        }
    }
}
