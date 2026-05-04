package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.Post;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.UserRepository;
import com.example.onlinecoursesystem.service.ForumService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.example.onlinecoursesystem.service.FileUploadService;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
@Controller
@RequestMapping("/forum")
@RequiredArgsConstructor
public class ForumController {
    private final ForumService forumService;
    private final UserRepository userRepository;
    private final FileUploadService fileUploadService;

    @GetMapping
    public String listPosts(Model model, Authentication authentication) {
        List<Post> posts = forumService.getAllPosts();
        model.addAttribute("posts", posts);
        
        if (authentication != null) {
            User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
            model.addAttribute("currentUser", user);
        }
        
        return "forum/list";
    }

    @GetMapping("/new")
    public String newPostForm(Model model) {
        model.addAttribute("post", new Post());
        return "forum/new";
    }

    @PostMapping("/new")
    public String createPost(@ModelAttribute Post post, 
                            @RequestParam(value = "image", required = false) MultipartFile image,
                            Authentication authentication) throws IOException {
        if (authentication == null) return "redirect:/login";
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        
        if (image != null && !image.isEmpty()) {
            String imageUrl = fileUploadService.uploadImage(image);
            post.setImageUrl(imageUrl);
        }
        
        try {
            forumService.createPost(post, user);
        } catch (Exception e) {
            return "redirect:/forum/new?error=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
        }
        return "redirect:/forum";
    }

    @GetMapping("/{id}")
    public String postDetail(@PathVariable Long id, Model model, Authentication authentication) {
        Post post = forumService.getPostById(id).orElseThrow();
        model.addAttribute("post", post);
        model.addAttribute("comments", forumService.getCommentsByPost(post));
        
        boolean isLiked = false;
        boolean isAdmin = false;
        String currentUsername = null;
        
        if (authentication != null) {
            currentUsername = authentication.getName();
            User user = userRepository.findByUsername(currentUsername).orElseThrow();
            isLiked = forumService.isLikedByUser(id, user);
            isAdmin = user.getRoles().stream()
                    .anyMatch(role -> role.getName().equals("ROLE_ADMIN"));
        }
        
        model.addAttribute("isLiked", isLiked);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("currentUsername", currentUsername);
        
        return "forum/detail";
    }

    @PostMapping("/{id}/comment")
    public String addComment(@PathVariable Long id, 
                            @RequestParam String content, 
                            @RequestParam(value = "image", required = false) MultipartFile image,
                            Authentication authentication) throws IOException {
        if (authentication == null) return "redirect:/login";
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        
        String imageUrl = null;
        if (image != null && !image.isEmpty()) {
            imageUrl = fileUploadService.uploadImage(image);
        }
        
        try {
            forumService.addComment(id, content, imageUrl, user);
        } catch (Exception e) {
            return "redirect:/forum/" + id + "?error=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
        }
        return "redirect:/forum/" + id;
    }

    @PostMapping("/{id}/like")
    public String toggleLike(@PathVariable Long id, Authentication authentication) {
        if (authentication == null) return "redirect:/login";
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        forumService.toggleLike(id, user);
        return "redirect:/forum/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deletePost(@PathVariable Long id, Authentication authentication) {
        if (authentication == null) return "redirect:/login";
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        forumService.deletePost(id, user);
        return "redirect:/forum";
    }

    @PostMapping("/{id}/report")
    @ResponseBody
    public Map<String, Object> reportPost(@PathVariable Long id,
                                          @RequestParam String reason,
                                          Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        if (authentication == null) {
            result.put("success", false);
            result.put("message", "Please login first");
            return result;
        }
        
        try {
            User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
            boolean deleted = forumService.reportPost(id, reason, user);
            result.put("success", true);
            result.put("aiDeleted", deleted);
            result.put("message", deleted ? "AI判定帖子违规，已自动删除" : "举报已提交，AI判定暂未违规，已转交人工审核");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Report failed");
        }
        return result;
    }

    @PostMapping("/comment/{commentId}/report")
    @ResponseBody
    public Map<String, Object> reportComment(@PathVariable Long commentId,
                                              @RequestParam String reason,
                                              Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        if (authentication == null) {
            result.put("success", false);
            result.put("message", "Please login first");
            return result;
        }
        
        try {
            User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
            boolean deleted = forumService.reportComment(commentId, reason, user);
            result.put("success", true);
            result.put("aiDeleted", deleted);
            result.put("message", deleted ? "AI判定内容违规，已自动删除" : "举报已提交，AI判定暂未违规，已转交人工审核");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Report failed");
        }
        return result;
    }

    @PostMapping("/comment/{commentId}/delete")
    @ResponseBody
    public Map<String, Object> deleteComment(@PathVariable Long commentId,
                                 Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        
        if (authentication == null) {
            result.put("success", false);
            result.put("message", "Please login first");
            return result;
        }
        
        try {
            User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
            forumService.deleteComment(commentId, user);
            result.put("success", true);
            result.put("message", "Deleted successfully");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Delete failed");
        }
        return result;
    }
}
