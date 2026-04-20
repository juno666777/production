package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseTag;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.service.CourseTagService;
import com.example.onlinecoursesystem.service.KeywordExtractionService;
import com.example.onlinecoursesystem.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Controller
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final CourseMaterialService courseMaterialService;
    private final CourseTagService courseTagService;
    private final KeywordExtractionService keywordExtractionService;
    private final AiService aiService;

    public ChatController(CourseMaterialService courseMaterialService, 
                         CourseTagService courseTagService,
                         KeywordExtractionService keywordExtractionService, 
                         AiService aiService) {
        this.courseMaterialService = courseMaterialService;
        this.courseTagService = courseTagService;
        this.keywordExtractionService = keywordExtractionService;
        this.aiService = aiService;
    }

    @GetMapping("/chat")
    public String chatPage(Model model) {
        return "chat";
    }

    @PostMapping(value = "/api/chat", produces = "application/json; charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> chat(@RequestParam String question, 
                                  @RequestParam(required = false, defaultValue = "false") boolean continuous) {
        try {
            // 1. 调用AI服务获取回答
            String aiInput = continuous ? 
                "以下是我们的对话历史：\n" + question + "\n\n请根据以上上下文回答我的最后一个问题。" : 
                question;
            String answer = aiService.chat(aiInput);
            
            if (answer == null || answer.isBlank()) {
                String err = aiService.getLastError();
                answer = (err != null && !err.isBlank()) ? "【AI 服务返回错误】" + err : "AI助手暂时无法回答，请稍后再试。";
            }

            // 2. 基于AI的回答和用户问题，提取更高质量的搜索关键词
            // 结合用户问题和AI回答，能更精准地锁定知识点
            String contextForKeywords = question + "\n" + answer;
            List<String> keywords = aiService.extractKeywords(contextForKeywords, 5);
            
            // 如果AI提取失败，降级使用传统提取
            if (keywords.isEmpty()) {
                String lastUserQuestion = question;
                if (continuous && question.contains("\n")) {
                    String[] lines = question.split("\n");
                    for (int i = lines.length - 1; i >= 0; i--) {
                        if (lines[i].startsWith("user: ")) {
                            lastUserQuestion = lines[i].substring(6).trim();
                            break;
                        }
                    }
                }
                keywords = keywordExtractionService.extractTopKeywords(lastUserQuestion, 5);
            }
            log.info("Refined keywords for search: {}", keywords);
            
            // 3. 查找匹配的标签
            final List<String> finalKeywords = keywords;
            List<CourseTag> matchingTags = new ArrayList<>();
            if (!finalKeywords.isEmpty()) {
                matchingTags = courseTagService.getAllTags().stream()
                        .filter(tag -> finalKeywords.stream().anyMatch(keyword -> 
                            tag.getName().toLowerCase().contains(keyword.toLowerCase()) ||
                            keyword.toLowerCase().contains(tag.getName().toLowerCase())
                        ))
                        .collect(Collectors.toList());
                log.info("Found matching tags: {}", matchingTags.stream().map(CourseTag::getName).collect(Collectors.toList()));
            }
            
            // 4. 搜索课程资料
            PageRequest pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
            Page<CourseMaterial> page;
            
            if (!matchingTags.isEmpty()) {
                // 优先通过标签搜索
                Set<Long> tagIds = matchingTags.stream().map(CourseTag::getId).collect(Collectors.toSet());
                page = courseMaterialService.searchMaterialsByTags(tagIds, pageable);
            } else if (!finalKeywords.isEmpty()) {
                // 然后通过关键词搜索
                String keywordStr = String.join(" ", finalKeywords);
                page = courseMaterialService.searchMaterials(keywordStr, pageable);
            } else {
                // 最后获取最新资料
                page = courseMaterialService.getMaterialsPage(pageable);
            }
            
            // 5. 构建返回结果
            List<Map<String, Object>> items = page.getContent().stream().map(m -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", m.getId());
                item.put("title", m.getTitle());
                item.put("category", m.getCategory() != null ? m.getCategory().getName() : "");
                item.put("summary", m.getSummary() != null ? m.getSummary() : m.getContent());
                item.put("imageUrl", m.getImageUrl());
                if (m.getTags() != null && !m.getTags().isEmpty()) {
                    List<String> tags = m.getTags().stream()
                            .map(CourseTag::getName)
                            .collect(Collectors.toList());
                    item.put("tags", tags);
                }
                return item;
            }).collect(Collectors.toList());
            
            Map<String, Object> result = new HashMap<>();
            result.put("answer", answer);
            result.put("materials", items);
            result.put("matchedTags", matchingTags.stream().map(CourseTag::getName).collect(Collectors.toList()));
            result.put("keywords", keywords);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Chat API failed: {}", e.getMessage(), e);
            // ... 错误处理逻辑保持不变或简化
            Map<String, Object> result = new HashMap<>();
            result.put("answer", "服务暂不可用，请稍后再试。");
            result.put("materials", Collections.emptyList());
            return ResponseEntity.ok(result);
        }
    }
}
