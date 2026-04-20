package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseCategory;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseTag;
import com.example.onlinecoursesystem.service.AiService;
import com.example.onlinecoursesystem.service.CourseCategoryService;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.service.CourseTagService;
import com.example.onlinecoursesystem.service.FavoriteService;
import com.example.onlinecoursesystem.service.MarkdownService;
import com.example.onlinecoursesystem.service.KeywordExtractionService;
import com.example.onlinecoursesystem.service.UserActionService;
import com.example.onlinecoursesystem.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.example.onlinecoursesystem.util.WordExportUtil;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

@Controller
@RequestMapping
public class CourseMaterialController {
    
    private static final Logger log = LoggerFactory.getLogger(CourseMaterialController.class);

    private final CourseMaterialService courseMaterialService;
    private final CourseCategoryService courseCategoryService;
    private final CourseTagService courseTagService;
    private final UserRepository userRepository;
    private final UserActionService userActionService;
    private final FavoriteService favoriteService;
    private final MarkdownService markdownService;
    private final KeywordExtractionService keywordExtractionService;
    private final AiService aiService;

    public CourseMaterialController(CourseMaterialService courseMaterialService, 
                                    CourseCategoryService courseCategoryService,
                                    CourseTagService courseTagService,
                                    UserRepository userRepository,
                                    UserActionService userActionService,
                                    FavoriteService favoriteService,
                                    MarkdownService markdownService,
                                    KeywordExtractionService keywordExtractionService,
                                    AiService aiService) {
        this.courseMaterialService = courseMaterialService;
        this.courseCategoryService = courseCategoryService;
        this.courseTagService = courseTagService;
        this.userRepository = userRepository;
        this.userActionService = userActionService;
        this.favoriteService = favoriteService;
        this.markdownService = markdownService;
        this.keywordExtractionService = keywordExtractionService;
        this.aiService = aiService;
    }

    @GetMapping("/materials")
    public String getAllMaterials(@RequestParam(required = false) String keyword, 
                                  @RequestParam(defaultValue = "0") int page,
                                  Model model,
                                  Authentication authentication) {
        PageRequest pageable = PageRequest.of(page, 6, Sort.by("createdAt").descending());
        Page<CourseMaterial> materialPage;
        
        if (keyword != null && !keyword.isEmpty()) {
            materialPage = courseMaterialService.searchMaterials(keyword, pageable);
            model.addAttribute("keyword", keyword);
        } else {
            materialPage = courseMaterialService.getMaterialsPage(pageable);
        }
        
        model.addAttribute("materialPage", materialPage);
        model.addAttribute("materials", materialPage.getContent());
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        model.addAttribute("tags", courseTagService.getAllTags());
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("favoritedIds", favoriteService.getUserFavorites(user).stream()
                        .map(f -> f.getMaterial().getId())
                        .collect(Collectors.toSet()));
            });
        }
        return "materials";
    }

    @GetMapping("/categories/{categoryId}")
    public String getMaterialsByCategory(@PathVariable Long categoryId,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "0") int page,
                                         Model model,
                                         Authentication authentication) {
        PageRequest pageable = PageRequest.of(page, 6, Sort.by("createdAt").descending());
        Page<CourseMaterial> materialPage;
        if (keyword != null && !keyword.isEmpty()) {
            materialPage = courseMaterialService.searchMaterials(keyword, pageable);
            model.addAttribute("keyword", keyword);
        } else {
            materialPage = courseMaterialService.getMaterialsByCategory(categoryId, pageable);
        }
        model.addAttribute("materialPage", materialPage);
        model.addAttribute("materials", materialPage.getContent());
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        model.addAttribute("tags", courseTagService.getAllTags());
        model.addAttribute("activeCategoryId", categoryId);
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("favoritedIds", favoriteService.getUserFavorites(user).stream()
                        .map(f -> f.getMaterial().getId())
                        .collect(Collectors.toSet()));
            });
        }
        return "materials";
    }

    @GetMapping("/tags/{tagId}")
    public String getMaterialsByTag(@PathVariable Long tagId,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(defaultValue = "0") int page,
                                    Model model,
                                    Authentication authentication) {
        PageRequest pageable = PageRequest.of(page, 6, Sort.by("createdAt").descending());
        Page<CourseMaterial> materialPage;
        if (keyword != null && !keyword.isEmpty()) {
            materialPage = courseMaterialService.searchMaterials(keyword, pageable);
            model.addAttribute("keyword", keyword);
        } else {
            materialPage = courseMaterialService.getMaterialsByTag(tagId, pageable);
        }
        model.addAttribute("materialPage", materialPage);
        model.addAttribute("materials", materialPage.getContent());
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        model.addAttribute("tags", courseTagService.getAllTags());
        model.addAttribute("activeTagId", tagId);
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                model.addAttribute("favoritedIds", favoriteService.getUserFavorites(user).stream()
                        .map(f -> f.getMaterial().getId())
                        .collect(Collectors.toSet()));
            });
        }
        return "materials";
    }

    @GetMapping("/materials/{id}")
    public String getMaterialDetail(@PathVariable Long id, Model model, Authentication authentication) {
        courseMaterialService.getMaterialById(id).ifPresent(m -> {
            model.addAttribute("material", m);
            // 渲染 Markdown 内容
            model.addAttribute("renderedContent", markdownService.renderHtml(m.getContent()));
            // 相关推荐
            model.addAttribute("relatedMaterials", courseMaterialService.getRelatedMaterials(m));
            // 记录用户查看行为
            if (authentication != null) {
                userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                    userActionService.logViewAction(user, m);
                    model.addAttribute("isFavorited", favoriteService.isFavorited(user, m));
                });
            }
        });
        return "material-detail";
    }

    @GetMapping("/materials/{id}/download-docx")
    public ResponseEntity<byte[]> downloadMaterialDocx(@PathVariable Long id) {
        return courseMaterialService.getMaterialById(id)
                .map(material -> {
                    byte[] bytes = WordExportUtil.generateCourseMaterialDocx(material);

                    String baseFileName = WordExportUtil.sanitizeFileName(material.getTitle());
                    String fileName = baseFileName + ".docx";

                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.parseMediaType(
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
                    ContentDisposition disposition = ContentDisposition.attachment()
                            .filename(fileName)
                            .build();
                    headers.setContentDisposition(disposition);

                    return ResponseEntity
                            .ok()
                            .headers(headers)
                            .body(bytes);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/materials/{id}/favorite")
    public String toggleFavorite(@PathVariable Long id,
                                 @RequestParam(required = false, defaultValue = "false") boolean fromProfile,
                                 Authentication authentication) {
        if (authentication != null) {
            courseMaterialService.getMaterialById(id).ifPresent(m -> {
                userRepository.findByUsername(authentication.getName()).ifPresent(user -> {
                    favoriteService.toggleFavorite(user, m);
                });
            });
        }
        if (fromProfile) {
            return "redirect:/profile?favorited";
        }
        return "redirect:/materials/" + id + "?favorited";
    }

    @GetMapping("/admin/materials")
    public String adminMaterials(Model model) {
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        return "admin-materials";
    }

    @PostMapping("/admin/materials")
    public String createMaterial(@RequestParam String title, 
                                 @RequestParam(required = false) Long categoryId, 
                                 @RequestParam String content,
                                 @RequestParam(required = false) String imageUrl,
                                 Authentication authentication) {
        CourseMaterial material = new CourseMaterial();
        material.setTitle(title);
        material.setContent(content);
        material.setImageUrl(imageUrl);
        
        // 设置分类：如果没有选择分类，用AI自动分析
        if (categoryId != null && categoryId > 0) {
            courseCategoryService.getAllCategories().stream()
                    .filter(c -> c.getId().equals(categoryId))
                    .findFirst()
                    .ifPresent(material::setCategory);
        } else {
            log.info("No category selected, trying AI auto-analysis");
            String aiCategory = null;
            
            try {
                aiCategory = aiService.analyzeContentCategory(content);
                log.info("AI analyzed category: {}", aiCategory);
            } catch (Exception e) {
                log.error("AI category analysis failed: {}", e.getMessage());
            }
            
            if (aiCategory != null && !aiCategory.isBlank()) {
                final String finalCategory = aiCategory;
                CourseCategory matchedCategory = courseCategoryService.getAllCategories().stream()
                        .filter(c -> c.getName().equalsIgnoreCase(finalCategory))
                        .findFirst()
                        .orElse(null);
                if (matchedCategory == null) {
                    CourseCategory newCategory = new CourseCategory();
                    newCategory.setName(aiCategory);
                    matchedCategory = courseCategoryService.createCategory(newCategory);
                    log.info("Created new category: {}", aiCategory);
                }
                material.setCategory(matchedCategory);
            } else {
                log.warn("AI category analysis returned null, trying keyword matching");
                String keywords = keywordExtractionService.extractTopKeywords(content, 3).stream()
                        .collect(Collectors.joining(", "));
                log.info("Extracted keywords: {}", keywords);
                
                final String kwFinal = keywords.toLowerCase();
                CourseCategory fallback = courseCategoryService.getAllCategories().stream()
                        .filter(c -> kwFinal.contains(c.getName().toLowerCase()))
                        .findFirst()
                        .orElse(null);
                
                if (fallback != null) {
                    log.info("Matched category by keyword: {}", fallback.getName());
                    material.setCategory(fallback);
                } else if (!courseCategoryService.getAllCategories().isEmpty()) {
                    CourseCategory defaultCat = courseCategoryService.getAllCategories().get(0);
                    log.info("Using default category: {}", defaultCat.getName());
                    material.setCategory(defaultCat);
                }
            }
        }
        
        // 设置当前用户
        if (authentication != null) {
            userRepository.findByUsername(authentication.getName()).ifPresent(material::setUser);
        }
        
        Set<CourseTag> tags = extractTags(content);
        material.setTags(tags);
        
        // AI 摘要生成逻辑
        material.setSummary(courseMaterialService.generateAiSummary(content));
        
        courseMaterialService.createMaterial(material);
        return "redirect:/materials?saved";
    }

    private Set<CourseTag> extractTags(String content) {
        Set<CourseTag> extractedTags = new HashSet<>();
        Set<String> existingTagNames = courseTagService.getAllTags().stream()
                .map(t -> t.getName().toLowerCase())
                .collect(Collectors.toSet());
        
        log.info("Starting tag extraction for content length: {}", content.length());
        
        // 完全使用AI提取标签
        List<String> keywords = aiService.extractKeywords(content, 8);
        
        log.info("AI extracted tags: {}", keywords);
        log.info("Number of tags extracted: {}", keywords.size());
        
        for (String keyword : keywords) {
            // 清理标签，移除数字前缀、后缀和其他格式问题
            String cleanedTag = keyword.trim()
                    .replaceAll("^\\d+\\.\\s*", "") // 移除数字前缀，如 "1. "
                    .replaceAll("\\s+\\d+\\.?$", "") // 移除末尾的数字和点号，如 " 7."
                    .replaceAll("\\s+", " ") // 规范化空格
                    .trim();
            
            log.info("Processing tag: '{}' -> '{}'", keyword, cleanedTag);
            
            if (!cleanedTag.isEmpty()) {
                String lowerTag = cleanedTag.toLowerCase();
                if (existingTagNames.contains(lowerTag)) {
                    courseTagService.getAllTags().stream()
                            .filter(t -> t.getName().equalsIgnoreCase(lowerTag))
                            .findFirst()
                            .ifPresent(tag -> {
                                extractedTags.add(tag);
                                log.info("Added existing tag: {}", tag.getName());
                            });
                } else {
                    CourseTag newTag = new CourseTag();
                    newTag.setName(cleanedTag);
                    CourseTag createdTag = courseTagService.createTag(newTag);
                    extractedTags.add(createdTag);
                    log.info("Created new tag: {}", createdTag.getName());
                }
            } else {
                log.info("Skipping empty tag");
            }
        }
        
        log.info("Final tags extracted: {}", extractedTags.stream().map(t -> t.getName()).collect(Collectors.toList()));
        log.info("Number of tags after processing: {}", extractedTags.size());
        
        return extractedTags;
    }
    
    @PostMapping("/materials/related")
    @ResponseBody
    public Map<String, Object> getRelatedMaterials(@RequestBody Map<String, List<String>> request) {
        Map<String, Object> result = new HashMap<>();
        List<String> categories = request.get("categories");
        List<String> tags = request.get("tags");
        
        try {
            List<CourseMaterial> allMaterials = courseMaterialService.getAllMaterials();
            List<CourseMaterial> relatedMaterials = allMaterials.stream()
                .filter(material -> {
                    // 检查是否匹配分类
                    boolean matchCategory = false;
                    if (categories != null && !categories.isEmpty()) {
                        if (material.getCategory() != null) {
                            matchCategory = categories.contains(material.getCategory().getName());
                        }
                    }
                    
                    // 检查是否匹配标签
                    boolean matchTag = false;
                    if (tags != null && !tags.isEmpty()) {
                        if (material.getTags() != null) {
                            matchTag = material.getTags().stream()
                                .anyMatch(tag -> tags.contains(tag.getName()));
                        }
                    }
                    
                    return matchCategory || matchTag;
                })
                .limit(3)
                .collect(Collectors.toList());
            
            // 转换为前端需要的格式
            List<Map<String, Object>> courses = relatedMaterials.stream()
                .map(material -> {
                    Map<String, Object> course = new HashMap<>();
                    course.put("id", material.getId());
                    course.put("title", material.getTitle());
                    course.put("summary", material.getSummary());
                    course.put("content", material.getContent());
                    course.put("imageUrl", material.getImageUrl());
                    course.put("category", material.getCategory() != null ? material.getCategory().getName() : null);
                    course.put("tags", material.getTags() != null ? material.getTags().stream().map(tag -> tag.getName()).collect(Collectors.toList()) : null);
                    return course;
                })
                .collect(Collectors.toList());
            
            result.put("success", true);
            result.put("courses", courses);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取相关课程失败");
        }
        
        return result;
    }
}
