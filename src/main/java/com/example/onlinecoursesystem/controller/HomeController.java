package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.UserWrongQuestion;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.service.CourseCategoryService;
import com.example.onlinecoursesystem.service.CourseTagService;
import com.example.onlinecoursesystem.service.FavoriteService;
import com.example.onlinecoursesystem.service.QuizService;
import com.example.onlinecoursesystem.service.UserWrongQuestionService;
import com.example.onlinecoursesystem.service.AiService;
import com.example.onlinecoursesystem.repository.UserRepository;
import com.example.onlinecoursesystem.repository.UserActionRepository;
import com.example.onlinecoursesystem.repository.UserBadgeRepository;
import com.example.onlinecoursesystem.repository.RewardRepository;
import com.example.onlinecoursesystem.repository.UserRewardRepository;
import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final CourseMaterialService courseMaterialService;
    private final CourseCategoryService courseCategoryService;
    private final CourseTagService courseTagService;
    private final UserRepository userRepository;
    private final UserActionRepository userActionRepository;
    private final FavoriteService favoriteService;
    private final QuizService quizService;
    private final UserBadgeRepository userBadgeRepository;
    private final RewardRepository rewardRepository;
    private final UserRewardRepository userRewardRepository;
    private final UserWrongQuestionService wrongQuestionService;
    private final AiService aiService;


    public HomeController(CourseMaterialService courseMaterialService, 
                          CourseCategoryService courseCategoryService,
                          CourseTagService courseTagService,
                          UserRepository userRepository,
                          UserActionRepository userActionRepository,
                          FavoriteService favoriteService,
                          QuizService quizService,
                          UserBadgeRepository userBadgeRepository,
                          RewardRepository rewardRepository,
                          UserRewardRepository userRewardRepository,
                          UserWrongQuestionService wrongQuestionService,
                          AiService aiService) {
        this.courseMaterialService = courseMaterialService;
        this.courseCategoryService = courseCategoryService;
        this.courseTagService = courseTagService;
        this.userRepository = userRepository;
        this.userActionRepository = userActionRepository;
        this.favoriteService = favoriteService;
        this.quizService = quizService;
        this.userBadgeRepository = userBadgeRepository;
        this.rewardRepository = rewardRepository;
        this.userRewardRepository = userRewardRepository;
        this.wrongQuestionService = wrongQuestionService;
        this.aiService = aiService;
    }

    @GetMapping("/")
    @Transactional(readOnly = true)
    public String home(Model model, Authentication authentication) {
        // 最新课程资料
        model.addAttribute("materials", courseMaterialService.getAllMaterials());
        
        // 所有分类
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        
        // 统计数据
        Map<String, Long> stats = new HashMap<>();
        stats.put("materialCount", (long) courseMaterialService.getAllMaterials().size());
        stats.put("tagCount", (long) courseTagService.getAllTags().size());
        stats.put("categoryCount", (long) courseCategoryService.getAllCategories().size());
        stats.put("userCount", userRepository.count());
        model.addAttribute("stats", stats);
        
        // 热门标签（带使用次数）
        var popularTags = courseTagService.getAllTags().stream()
                .map(tag -> {
                    Map<String, Object> tagInfo = new HashMap<>();
                    tagInfo.put("id", tag.getId());
                    tagInfo.put("name", tag.getName());
                    // 根据关联的课程数量决定标签大小
                    int materialCount = tag.getMaterials() != null ? tag.getMaterials().size() : 0;
                    int sizeClass = Math.min(5, Math.max(1, materialCount / 2 + 1));
                    tagInfo.put("sizeClass", sizeClass);
                    return tagInfo;
                })
                .sorted((a, b) -> ((Integer) b.get("sizeClass")).compareTo((Integer) a.get("sizeClass")))
                .limit(20)
                .collect(Collectors.toList());
        model.addAttribute("popularTags", popularTags);
        
        // 个性化推荐逻辑
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("recommendations", courseMaterialService.getRecommendedMaterials(user));
                
                // 继续学习逻辑
                userActionRepository.findByUserOrderByCreatedAtDesc(user).stream()
                        .findFirst()
                        .ifPresent(action -> model.addAttribute("lastViewed", action.getMaterial()));
            });
        } else {
            // 未登录显示随机推荐
            model.addAttribute("recommendations", courseMaterialService.getRecommendedMaterials(null));
        }
        
        return "index";
    }

    @GetMapping("/profile")
    public String profile(Model model, Authentication authentication) {
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("user", user);
                model.addAttribute("recentActions", userActionRepository.findByUserOrderByCreatedAtDesc(user));
                model.addAttribute("favorites", favoriteService.getUserFavorites(user));
                // 勋章与商店信息
                int badgeValue = quizService.calculateUserBadgeValue(user);
                model.addAttribute("badgeValue", badgeValue);
                model.addAttribute("userBadges", userBadgeRepository.findByUser(user));
                model.addAttribute("rewards", rewardRepository.findAll());
                // 用户兑换记录
                model.addAttribute("userRewards", userRewardRepository.findByUser(user));
                // 错题本
                model.addAttribute("wrongQuestions", wrongQuestionService.getUserWrongQuestions(user));
            });
        }
        return "profile";
    }

    @GetMapping("/profile/错题本")
    public String wrongQuestions(Model model, Authentication authentication) {
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("user", user);
                model.addAttribute("wrongQuestions", wrongQuestionService.getUserWrongQuestions(user));
            });
        }
        return "wrong-questions";
    }

    @PostMapping("/profile/错题本/generate-explanation")
    @ResponseBody
    public Map<String, Object> generateExplanation(@RequestParam Long questionId, Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                try {
                    // 获取错题详情
                    Optional<UserWrongQuestion> wrongQuestionOpt = wrongQuestionService.getWrongQuestionById(questionId);
                    if (wrongQuestionOpt.isPresent()) {
                        UserWrongQuestion wrongQuestion = wrongQuestionOpt.get();
                        
                        // 构建AI提示词
                        String prompt = "请为以下错题生成详细解析：\n\n" +
                                "题目：" + wrongQuestion.getQuestion() + "\n" +
                                "选项A：" + wrongQuestion.getOptionA() + "\n" +
                                "选项B：" + wrongQuestion.getOptionB() + "\n" +
                                "选项C：" + wrongQuestion.getOptionC() + "\n" +
                                "选项D：" + wrongQuestion.getOptionD() + "\n" +
                                "正确答案：" + wrongQuestion.getCorrectAnswer() + "\n" +
                                "用户答案：" + wrongQuestion.getUserAnswer() + "\n\n" +
                                "请按照以下结构生成解析：\n" +
                                "1. 题目分析：简要分析题目的考点和考察意图\n" +
                                "2. 选项分析：对每个选项进行详细分析，说明正确或错误的原因\n" +
                                "3. 解题思路：提供解决此类问题的思路和方法\n" +
                                "4. 知识点延伸：介绍相关的知识点和扩展内容\n\n" +
                                "解析要详细、准确，帮助用户理解错误原因和正确解法。";
                        
                        // 使用AI生成解析
                        String explanation = aiService.chat(prompt);
                        if (explanation != null && !explanation.isEmpty()) {
                            result.put("success", true);
                            result.put("explanation", explanation);
                        } else {
                            result.put("success", false);
                            result.put("message", "AI生成解析失败，请稍后重试");
                        }
                    } else {
                        result.put("success", false);
                        result.put("message", "错题不存在");
                    }
                } catch (Exception e) {
                    result.put("success", false);
                    result.put("message", "生成解析失败，请稍后重试");
                }
            });
        } else {
            result.put("success", false);
            result.put("message", "请先登录");
        }
        return result;
    }

    @PostMapping("/profile/错题本/delete")
    @ResponseBody
    public Map<String, Object> deleteWrongQuestion(@RequestParam Long questionId, Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                try {
                    // 获取错题详情，确保是当前用户的错题
                    Optional<UserWrongQuestion> wrongQuestionOpt = wrongQuestionService.getWrongQuestionById(questionId);
                    if (wrongQuestionOpt.isPresent()) {
                        UserWrongQuestion wrongQuestion = wrongQuestionOpt.get();
                        if (wrongQuestion.getUser().getId().equals(user.getId())) {
                            // 删除错题
                            wrongQuestionService.deleteWrongQuestion(questionId);
                            result.put("success", true);
                            result.put("message", "错题删除成功");
                        } else {
                            result.put("success", false);
                            result.put("message", "无权删除他人的错题");
                        }
                    } else {
                        result.put("success", false);
                        result.put("message", "错题不存在");
                    }
                } catch (Exception e) {
                    result.put("success", false);
                    result.put("message", "删除错题失败，请稍后重试");
                }
            });
        } else {
            result.put("success", false);
            result.put("message", "请先登录");
        }
        return result;
    }


}
