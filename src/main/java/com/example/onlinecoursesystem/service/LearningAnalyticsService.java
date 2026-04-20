package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserAction;
import com.example.onlinecoursesystem.repository.UserActionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class LearningAnalyticsService {
    private static final Logger log = LoggerFactory.getLogger(LearningAnalyticsService.class);
    
    private final UserActionRepository userActionRepository;
    private final AiService aiService;

    public LearningAnalyticsService(UserActionRepository userActionRepository, AiService aiService) {
        this.userActionRepository = userActionRepository;
        this.aiService = aiService;
    }

    // 分析用户学习行为
    public Map<String, Object> analyzeUserBehavior(User user) {
        Map<String, Object> analysis = new HashMap<>();

        // 获取用户行为数据
        List<UserAction> actions = userActionRepository.findByUserOrderByCreatedAtDesc(user);
        if (actions.isEmpty()) {
            analysis.put("status", "no_data");
            analysis.put("message", "用户暂无学习行为数据");
            return analysis;
        }
        
        // 1. 学习频率分析
        Map<String, Long> dailyFrequency = actions.stream()
                .collect(Collectors.groupingBy(
                        action -> action.getCreatedAt().toLocalDateTime().toLocalDate().toString(),
                        Collectors.counting()
                ));
        analysis.put("dailyFrequency", dailyFrequency);
        
        // 2. 学习时长分析（假设每个行为持续5分钟）
        long totalLearningMinutes = actions.size() * 5;
        analysis.put("totalLearningMinutes", totalLearningMinutes);
        
        // 3. 课程偏好分析
        Map<String, Long> categoryPreference = actions.stream()
                .filter(action -> action.getMaterial() != null && action.getMaterial().getCategory() != null)
                .collect(Collectors.groupingBy(
                        action -> action.getMaterial().getCategory().getName(),
                        Collectors.counting()
                ));
        analysis.put("categoryPreference", categoryPreference);
        
        // 4. 标签偏好分析
        Map<String, Long> tagPreference = actions.stream()
                .filter(action -> action.getMaterial() != null && action.getMaterial().getTags() != null)
                .flatMap(action -> action.getMaterial().getTags().stream())
                .collect(Collectors.groupingBy(
                        tag -> tag.getName(),
                        Collectors.counting()
                ));
        analysis.put("tagPreference", tagPreference);
        
        // 5. AI 生成学习建议
        try {
            String aiAnalysis = generateAIAnalysis(actions, categoryPreference, tagPreference);
            analysis.put("aiAnalysis", aiAnalysis);
        } catch (Exception e) {
            log.error("AI analysis failed: {}", e.getMessage());
            analysis.put("aiAnalysis", "AI分析暂时不可用");
        }
        
        analysis.put("status", "success");
        analysis.put("totalActions", actions.size());
        return analysis;
    }

    // 生成AI学习分析
    private String generateAIAnalysis(List<UserAction> actions, Map<String, Long> categoryPreference, Map<String, Long> tagPreference) {
        StringBuilder analysisPrompt = new StringBuilder();
        analysisPrompt.append("请基于以下用户学习行为数据，生成一份详细的学习分析报告和建议：\n");
        
        // 学习频率
        analysisPrompt.append("学习频率：\n");
        categoryPreference.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> {
                    analysisPrompt.append("- ").append(entry.getKey()).append("：").append(entry.getValue()).append("次\n");
                });
        
        // 标签偏好
        analysisPrompt.append("\n标签偏好：\n");
        tagPreference.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> {
                    analysisPrompt.append("- ").append(entry.getKey()).append("：").append(entry.getValue()).append("次\n");
                });
        
        // 最近学习内容
        analysisPrompt.append("\n最近学习内容：\n");
        actions.stream()
                .limit(5)
                .forEach(action -> {
                    if (action.getMaterial() != null) {
                        analysisPrompt.append("- ").append(action.getMaterial().getTitle()).append("\n");
                    }
                });
        
        analysisPrompt.append("\n请生成：\n1. 学习特点分析\n2. 学习建议\n3. 推荐的学习资源类型");
        
        return aiService.chat(analysisPrompt.toString());
    }

    // 生成个性化学习计划
    public String generatePersonalizedLearningPlan(User user) {
        Map<String, Object> analysis = analyzeUserBehavior(user);
        if ("no_data".equals(analysis.get("status"))) {
            return "您还没有学习记录，开始学习后将为您生成个性化学习计划。";
        }
        
        try {
            StringBuilder planPrompt = new StringBuilder();
            planPrompt.append("请基于以下用户学习行为分析，生成一份个性化学习计划：\n");
            planPrompt.append("\n学习偏好分类：\n");
            ((Map<String, Long>) analysis.get("categoryPreference")).entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(3)
                    .forEach(entry -> {
                        planPrompt.append("- ").append(entry.getKey()).append("\n");
                    });
            
            planPrompt.append("\n学习偏好标签：\n");
            ((Map<String, Long>) analysis.get("tagPreference")).entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(5)
                    .forEach(entry -> {
                        planPrompt.append("- ").append(entry.getKey()).append("\n");
                    });
            
            planPrompt.append("\n请生成一份为期4周的学习计划，包括：\n1. 每周学习目标\n2. 推荐学习资源类型\n3. 学习时间安排建议\n4. 学习方法建议");
            
            return aiService.chat(planPrompt.toString());
        } catch (Exception e) {
            log.error("Generate learning plan failed: {}", e.getMessage());
            return "生成学习计划失败，请稍后重试。";
        }
    }

    // 分析课程内容相似度
    public List<Map<String, Object>> analyzeContentSimilarity(String content, List<com.example.onlinecoursesystem.domain.CourseMaterial> materials) {
        List<Map<String, Object>> similarityList = new ArrayList<>();
        
        try {
            for (com.example.onlinecoursesystem.domain.CourseMaterial material : materials) {
                if (material.getContent() == null) continue;
                
                String prompt = "请计算以下两段内容的相似度，用0-100的数字表示，只返回数字：\n\n内容1：\n" + 
                        content.substring(0, Math.min(content.length(), 500)) + "\n\n内容2：\n" + 
                        material.getContent().substring(0, Math.min(material.getContent().length(), 500));
                
                String response = aiService.chat(prompt);
                try {
                    int similarity = Integer.parseInt(response.trim());
                    if (similarity > 50) { // 只返回相似度大于50的
                        Map<String, Object> item = new HashMap<>();
                        item.put("materialId", material.getId());
                        item.put("title", material.getTitle());
                        item.put("similarity", similarity);
                        similarityList.add(item);
                    }
                } catch (NumberFormatException e) {
                    // 忽略非数字响应
                }
            }
            
            // 按相似度排序
            similarityList.sort((a, b) -> Integer.compare((Integer) b.get("similarity"), (Integer) a.get("similarity")));
        } catch (Exception e) {
            log.error("Content similarity analysis failed: {}", e.getMessage());
        }
        
        return similarityList;
    }
    
    // 生成基于知识图谱的智能学习路径和思维导图
    public Map<String, Object> generateLearningPathWithMindMap(User user) {
        Map<String, Object> result = new HashMap<>();
        
        Map<String, Object> analysis = analyzeUserBehavior(user);
        if ("no_data".equals(analysis.get("status"))) {
            result.put("success", false);
            result.put("message", "您还没有学习记录，开始学习后将为您生成智能学习路径。");
            return result;
        }
        
        try {
            StringBuilder pathPrompt = new StringBuilder();
            pathPrompt.append("请基于以下用户学习行为分析，生成一份基于知识图谱的智能学习路径和思维导图数据：\n");
            
            // 学习偏好分类
            pathPrompt.append("\n学习偏好分类：\n");
            ((Map<String, Long>) analysis.get("categoryPreference")).entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(3)
                    .forEach(entry -> {
                        pathPrompt.append("- " + entry.getKey() + "\n");
                    });
            
            // 学习偏好标签
            pathPrompt.append("\n学习偏好标签：\n");
            ((Map<String, Long>) analysis.get("tagPreference")).entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(5)
                    .forEach(entry -> {
                        pathPrompt.append("- " + entry.getKey() + "\n");
                    });
            
            // 生成思维导图数据结构
            pathPrompt.append("\n请生成：\n");
            pathPrompt.append("1. 基于知识图谱的智能学习路径，包括核心知识点及其关联关系\n");
            pathPrompt.append("2. 思维导图数据，格式如下：\n");
            pathPrompt.append("{\n");
            pathPrompt.append("  \"name\": \"学习路径\",\n");
            pathPrompt.append("  \"children\": [\n");
            pathPrompt.append("    {\n");
            pathPrompt.append("      \"name\": \"核心知识点1\",\n");
            pathPrompt.append("      \"children\": [\n");
            pathPrompt.append("        {\"name\": \"子知识点1\"},\n");
            pathPrompt.append("        {\"name\": \"子知识点2\"}\n");
            pathPrompt.append("      ]\n");
            pathPrompt.append("    },\n");
            pathPrompt.append("    {\n");
            pathPrompt.append("      \"name\": \"核心知识点2\",\n");
            pathPrompt.append("      \"children\": [\n");
            pathPrompt.append("        {\"name\": \"子知识点3\"}\n");
            pathPrompt.append("      ]\n");
            pathPrompt.append("    }\n");
            pathPrompt.append("  ]\n");
            pathPrompt.append("}\n");
            pathPrompt.append("3. 学习路径说明，包括推荐的学习顺序和方法\n");
            
            String aiResponse = aiService.chat(pathPrompt.toString());
            
            // 解析AI响应，提取思维导图数据和路径说明
            result.put("success", true);
            result.put("aiResponse", aiResponse);
            
        } catch (Exception e) {
            log.error("Generate learning path with mind map failed: {}", e.getMessage());
            result.put("success", false);
            result.put("message", "生成学习路径失败，请稍后重试。");
        }
        
        return result;
    }
}