package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseCategory;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseTag;
import com.example.onlinecoursesystem.repository.RoleRepository;
import com.example.onlinecoursesystem.repository.UserRepository;
import com.example.onlinecoursesystem.service.CourseCategoryService;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.service.CourseTagService;
import com.example.onlinecoursesystem.service.RedisService;
import com.example.onlinecoursesystem.service.UserActionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CourseMaterialService courseMaterialService;
    private final CourseCategoryService courseCategoryService;
    private final CourseTagService courseTagService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RedisService redisService;
    private final UserActionService userActionService;

    public AdminController(CourseMaterialService courseMaterialService, 
                           CourseCategoryService courseCategoryService,
                           CourseTagService courseTagService,
                           UserRepository userRepository,
                           RoleRepository roleRepository,
                           RedisService redisService,
                           UserActionService userActionService) {
        this.courseMaterialService = courseMaterialService;
        this.courseCategoryService = courseCategoryService;
        this.courseTagService = courseTagService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.redisService = redisService;
        this.userActionService = userActionService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("materialCount", courseMaterialService.getAllMaterials().size());
        model.addAttribute("categoryCount", courseCategoryService.getAllCategories().size());
        model.addAttribute("tagCount", courseTagService.getAllTags().size());
        model.addAttribute("userCount", userRepository.count());
        
        // 从 Redis ZSet 获取热门资料排行
        List<Object> topMaterialIds = userActionService.getTopPopularMaterials(5);
        List<Map.Entry<CourseMaterial, Long>> popularList = new java.util.ArrayList<>();
        for (Object id : topMaterialIds) {
            try {
                Long materialId = Long.parseLong(id.toString());
                CourseMaterial material = courseMaterialService.getMaterialById(materialId).orElse(null);
                if (material != null) {
                    Double score = redisService.zsetScore("material:popularity", id.toString());
                    popularList.add(Map.entry(material, score != null ? score.longValue() : 0L));
                }
            } catch (Exception e) {
                // ignore
            }
        }
        model.addAttribute("popularMaterials", popularList);
        
        // 为图表准备数据
        List<CourseCategory> categories = courseCategoryService.getAllCategories();
        model.addAttribute("categories", categories);
        List<String> categoryLabels = categories.stream().map(CourseCategory::getName).toList();
        List<Long> categoryCounts = categories.stream().map(c ->
                courseMaterialService.getAllMaterials().stream()
                        .filter(m -> m.getCategory() != null && m.getCategory().getId().equals(c.getId()))
                        .count()
        ).toList();
        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("categoryCounts", categoryCounts);
        return "admin-dashboard";
    }

    // 分类管理
    @GetMapping("/categories")
    public String listCategories(Model model) {
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        return "admin-categories";
    }

    // 添加分类
    @GetMapping("/categories/add")
    public String addCategoryPage(Model model) {
        model.addAttribute("categories", courseCategoryService.getAllCategories());
        return "admin-categories-add"; 
    }


    // 保存分类
    @PostMapping("/categories")
    public String addCategory(@RequestParam String name, @RequestParam String description) {
        CourseCategory category = new CourseCategory();
        category.setName(name);
        category.setDescription(description);
        courseCategoryService.createCategory(category);
        return "redirect:/admin/categories?saved";
    }

    @PostMapping("/categories/edit/{id}")
    public String updateCategory(@PathVariable Long id, @RequestParam String name, @RequestParam String description) {
        courseCategoryService.getAllCategories().stream()
                .filter(c -> c.getId().equals(id))
                .findFirst()
                .ifPresent(c -> {
                    c.setName(name);
                    c.setDescription(description);
                    courseCategoryService.createCategory(c);
                });
        return "redirect:/admin/categories?saved";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable Long id) {
        courseCategoryService.deleteCategory(id);
        return "redirect:/admin/categories?deleted";
    }

    // 资料管理 (列表)
    @GetMapping("/materials/list")
    public String listMaterials(Model model) {
        model.addAttribute("materials", courseMaterialService.getAllMaterials());
        return "admin-materials-list";
    }

    @PostMapping("/materials/delete/{id}")
    public String deleteMaterial(@PathVariable Long id) {
        courseMaterialService.deleteMaterial(id);
        return "redirect:/admin/materials/list?deleted";
    }

    @GetMapping("/materials/edit/{id}")
    public String editMaterialPage(@PathVariable Long id, Model model) {
        return courseMaterialService.getMaterialById(id)
                .map(material -> {
                    model.addAttribute("material", material);
                    model.addAttribute("categories", courseCategoryService.getAllCategories());
                    return "admin-materials-edit";
                })
                .orElse("redirect:/admin/materials/list?notfound");
    }

    @PostMapping("/materials/edit/{id}")
    public String updateMaterial(@PathVariable Long id,
                                 @RequestParam String title,
                                 @RequestParam(required = false) Long categoryId,
                                 @RequestParam String content,
                                 @RequestParam(required = false) String imageUrl,
                                 @RequestParam(required = false) List<Long> existingTags,
                                 @RequestParam(required = false) List<Long> deletedTags,
                                 @RequestParam(required = false) List<String> newTags) {
        courseMaterialService.getMaterialById(id).ifPresent(m -> {
            m.setTitle(title);
            m.setContent(content);
            m.setImageUrl(imageUrl);
            m.setSummary(courseMaterialService.generateAiSummary(content));
            
            if (categoryId != null && categoryId > 0) {
                courseCategoryService.getAllCategories().stream()
                        .filter(c -> c.getId().equals(categoryId))
                        .findFirst()
                        .ifPresent(m::setCategory);
            } else {
                m.setCategory(null);
            }
            
            // 处理标签
            Set<CourseTag> tags = new HashSet<>();
            
            // 保留现有的标签
            if (existingTags != null) {
                tags = existingTags.stream()
                        .map(tagId -> courseTagService.getAllTags().stream()
                                .filter(t -> t.getId().equals(tagId))
                                .findFirst()
                                .orElse(null))
                        .filter(t -> t != null)
                        .collect(Collectors.toSet());
            }
            
            // 添加新标签
            if (newTags != null) {
                for (String tagName : newTags) {
                    if (tagName != null && !tagName.trim().isEmpty()) {
                        // 检查标签是否已存在
                        CourseTag existingTag = courseTagService.getAllTags().stream()
                                .filter(t -> t.getName().equalsIgnoreCase(tagName.trim()))
                                .findFirst()
                                .orElse(null);
                        
                        if (existingTag == null) {
                            // 创建新标签
                            CourseTag newTag = new CourseTag();
                            newTag.setName(tagName.trim());
                            existingTag = courseTagService.createTag(newTag);
                        }
                        
                        tags.add(existingTag);
                    }
                }
            }
            
            m.setTags(tags);
            
            courseMaterialService.createMaterial(m);
        });
        return "redirect:/admin/materials/list?saved";
    }

    // 用户管理
    @GetMapping("/users")
    public String listUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("allRoles", roleRepository.findAll());
        return "admin-users";
    }

    @PostMapping("/users/assign-role")
    public String assignRole(@RequestParam Long userId, @RequestParam Long roleId) {
        userRepository.findById(userId).ifPresent(u -> {
            roleRepository.findById(roleId).ifPresent(r -> {
                u.getRoles().add(r);
                userRepository.save(u);
            });
        });
        return "redirect:/admin/users?roleAssigned";
    }

    @PostMapping("/users/remove-role")
    public String removeRole(@RequestParam Long userId, @RequestParam Long roleId) {
        userRepository.findById(userId).ifPresent(u -> {
            u.getRoles().removeIf(r -> r.getId().equals(roleId));
            userRepository.save(u);
        });
        return "redirect:/admin/users?roleRemoved";
    }

    @PostMapping("/sync-view-counts")
    public String syncViewCounts() {
        userActionService.syncViewCountsToRedis();
        return "redirect:/admin?synced";
    }

    // 标签管理
    @GetMapping("/tags")
    public String listTags(Model model) {
        List<CourseTag> tags = courseTagService.getAllTags();
        model.addAttribute("tags", tags);
        Map<Long, Long> tagCounts = tags.stream().collect(Collectors.toMap(
                CourseTag::getId,
                t -> courseMaterialService.getAllMaterials().stream()
                        .filter(m -> m.getTags() != null && m.getTags().stream().anyMatch(mt -> mt.getId().equals(t.getId())))
                        .count()
        ));
        model.addAttribute("tagCounts", tagCounts);
        return "admin-tags";
    }

    @PostMapping("/tags")
    public String addTag(@RequestParam String name) {
        CourseTag tag = new CourseTag();
        tag.setName(name);
        courseTagService.createTag(tag);
        return "redirect:/admin/tags?saved";
    }

    @PostMapping("/tags/edit/{id}")
    public String updateTag(@PathVariable Long id, @RequestParam String name) {
        courseTagService.getAllTags().stream()
                .filter(t -> t.getId().equals(id))
                .findFirst()
                .ifPresent(t -> {
                    t.setName(name);
                    courseTagService.createTag(t);
                });
        return "redirect:/admin/tags?saved";
    }

    @PostMapping("/tags/delete/{id}")
    public String deleteTag(@PathVariable Long id) {
        courseTagService.deleteTag(id);
        return "redirect:/admin/tags?deleted";
    }
}
