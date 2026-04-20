package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.service.LearningAnalyticsService;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/analytics")
public class LearningAnalyticsController {
    
    private final LearningAnalyticsService learningAnalyticsService;
    private final CourseMaterialService courseMaterialService;
    private final UserRepository userRepository;

    public LearningAnalyticsController(LearningAnalyticsService learningAnalyticsService, CourseMaterialService courseMaterialService, UserRepository userRepository) {
        this.learningAnalyticsService = learningAnalyticsService;
        this.courseMaterialService = courseMaterialService;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public String analyticsDashboard(Model model, Authentication authentication) {
        // 先显示空页面，不进行分析
        model.addAttribute("isAnalyzed", false);
        
        if (authentication != null) {
            var user = org.springframework.security.core.userdetails.User.class.cast(authentication.getPrincipal());
            var userEntity = userRepository.findByUsername(user.getUsername()).orElse(null);
            
            if (userEntity != null) {
                model.addAttribute("userId", userEntity.getId());
                // 获取推荐课程（这个操作很快）
                var recommendedMaterials = courseMaterialService.getRecommendedMaterials(userEntity);
                model.addAttribute("recommendedMaterials", recommendedMaterials);
            }
        }
        
        return "analytics-dashboard";
    }
    
    @GetMapping("/analyze")
    @ResponseBody
    public Map<String, Object> analyzeUser(Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        
        if (authentication != null) {
            var user = org.springframework.security.core.userdetails.User.class.cast(authentication.getPrincipal());
            var userEntity = userRepository.findByUsername(user.getUsername()).orElse(null);
            
            if (userEntity != null) {
                // 分析用户学习行为
                Map<String, Object> analysis = learningAnalyticsService.analyzeUserBehavior(userEntity);
                result.put("analysis", analysis);
                
                // 生成个性化学习计划
                String learningPlan = learningAnalyticsService.generatePersonalizedLearningPlan(userEntity);
                result.put("learningPlan", learningPlan);
                
                result.put("success", true);
            } else {
                result.put("success", false);
                result.put("message", "用户不存在");
            }
        } else {
            result.put("success", false);
            result.put("message", "请先登录");
        }
        
        return result;
    }
    
    @GetMapping("/learning-path")
    @ResponseBody
    public Map<String, Object> generateLearningPath(Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        
        if (authentication != null) {
            var user = org.springframework.security.core.userdetails.User.class.cast(authentication.getPrincipal());
            var userEntity = userRepository.findByUsername(user.getUsername()).orElse(null);
            
            if (userEntity != null) {
                // 生成基于知识图谱的智能学习路径和思维导图
                Map<String, Object> learningPath = learningAnalyticsService.generateLearningPathWithMindMap(userEntity);
                result.putAll(learningPath);
            } else {
                result.put("success", false);
                result.put("message", "用户不存在");
            }
        } else {
            result.put("success", false);
            result.put("message", "请先登录");
        }
        
        return result;
    }
}
