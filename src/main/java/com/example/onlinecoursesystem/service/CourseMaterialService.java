package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.Favorite;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserAction;
import com.example.onlinecoursesystem.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class CourseMaterialService {
    private static final Logger log = LoggerFactory.getLogger(CourseMaterialService.class);

    // 缓存名称
    private static final String CACHE_NAME = "courseMaterials_v2";
    private static final String HOT_MATERIALS_KEY = "hot:materials";
    private static final String MATERIAL_COUNT_KEY = "material:count";

    private final CourseMaterialRepository courseMaterialRepository;
    private final UserActionRepository userActionRepository;
    private final FavoriteRepository favoriteRepository;
    private final CourseQuizQuestionRepository courseQuizQuestionRepository;
    private final CourseQuizAttemptRepository courseQuizAttemptRepository;
    private final UserWrongQuestionRepository userWrongQuestionRepository;
    private final BadgeRepository badgeRepository;
    private final AiService aiService;
    private final RedisService redisService;
    
    @PersistenceContext
    private EntityManager entityManager;

    public CourseMaterialService(CourseMaterialRepository courseMaterialRepository, 
                               UserActionRepository userActionRepository,
                               FavoriteRepository favoriteRepository,
                               CourseQuizQuestionRepository courseQuizQuestionRepository,
                               CourseQuizAttemptRepository courseQuizAttemptRepository,
                               UserWrongQuestionRepository userWrongQuestionRepository,
                               BadgeRepository badgeRepository,
                               AiService aiService,
                               RedisService redisService) {
        this.courseMaterialRepository = courseMaterialRepository;
        this.userActionRepository = userActionRepository;
        this.favoriteRepository = favoriteRepository;
        this.courseQuizQuestionRepository = courseQuizQuestionRepository;
        this.courseQuizAttemptRepository = courseQuizAttemptRepository;
        this.userWrongQuestionRepository = userWrongQuestionRepository;
        this.badgeRepository = badgeRepository;
        this.aiService = aiService;
        this.redisService = redisService;
    }

    @Cacheable(value = CACHE_NAME, key = "'all'")
    @Transactional(readOnly = true)
    public List<CourseMaterial> getAllMaterials() {
        List<CourseMaterial> materials = courseMaterialRepository.findAll();
        materials.forEach(m -> m.getTags().size());
        return materials;
    }

    @Cacheable(value = CACHE_NAME, key = "'page:' + #pageable.pageNumber")
    @Transactional(readOnly = true)
    public Page<CourseMaterial> getMaterialsPage(Pageable pageable) {
        Page<CourseMaterial> page = courseMaterialRepository.findAllWithTags(pageable);
        page.getContent().forEach(m -> m.getTags().size()); // 强制初始化延迟加载的标签
        return page;
    }

    @Cacheable(value = CACHE_NAME, key = "'category:' + #categoryId + ':page:' + #pageable.pageNumber")
    @Transactional(readOnly = true)
    public Page<CourseMaterial> getMaterialsByCategory(Long categoryId, Pageable pageable) {
        Page<CourseMaterial> page = courseMaterialRepository.findByCategory_IdWithTags(categoryId, pageable);
        page.getContent().forEach(m -> m.getTags().size()); // 强制初始化延迟加载的标签
        return page;
    }

    @Cacheable(value = CACHE_NAME, key = "'tag:' + #tagId + ':page:' + #pageable.pageNumber")
    @Transactional(readOnly = true)
    public Page<CourseMaterial> getMaterialsByTag(Long tagId, Pageable pageable) {
        Page<CourseMaterial> page = courseMaterialRepository.findByTags_IdWithTags(tagId, pageable);
        page.getContent().forEach(m -> m.getTags().size()); // 强制初始化延迟加载的标签
        return page;
    }

    @Cacheable(value = CACHE_NAME, key = "'search:' + #keyword + ':page:' + #pageable.pageNumber")
    @Transactional(readOnly = true)
    public Page<CourseMaterial> searchMaterials(String keyword, Pageable pageable) {
        Page<CourseMaterial> page = courseMaterialRepository.searchMaterials(keyword, pageable);
        page.getContent().forEach(m -> m.getTags().size()); // 强制初始化延迟加载的标签
        return page;
    }

    public Page<CourseMaterial> searchMaterialsByTags(Set<Long> tagIds, Pageable pageable) {
        if (tagIds.isEmpty()) {
            return getMaterialsPage(pageable);
        }
        return courseMaterialRepository.findByTagsIdInWithTags(new ArrayList<>(tagIds), pageable);
    }

    public List<CourseMaterial> getRecommendedMaterials(User user) {
        List<CourseMaterial> all = courseMaterialRepository.findAll();
        if (user == null) {
            Collections.shuffle(all);
            return all.stream().limit(3).collect(Collectors.toList());
        }
        List<UserAction> actions = userActionRepository.findByUserOrderByCreatedAtDesc(user);
        if (actions.isEmpty()) {
            Collections.shuffle(all);
            return all.stream().limit(3).collect(Collectors.toList());
        }
        
        // 1. 获取用户已看过的课程ID
        Set<Long> viewedIds = actions.stream()
                .filter(a -> a.getMaterial() != null)
                .map(a -> a.getMaterial().getId())
                .collect(Collectors.toSet());
        
        // 2. 计算用户对各个分类的偏好权重 (频次)
        java.util.Map<Long, Long> categoryWeights = actions.stream()
                .filter(a -> a.getMaterial() != null && a.getMaterial().getCategory() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getMaterial().getCategory().getId(),
                        Collectors.counting()
                ));
        
        // 3. 计算用户对各个标签的偏好权重 (频次)
        java.util.Map<Long, Long> tagWeights = actions.stream()
                .filter(a -> a.getMaterial() != null && a.getMaterial().getTags() != null)
                .flatMap(a -> a.getMaterial().getTags().stream())
                .collect(Collectors.groupingBy(
                        t -> t.getId(),
                        Collectors.counting()
                ));

        // 4. 对未看过的课程进行打分：基于用户的分类偏好和标签偏好
        List<CourseMaterial> recommended = all.stream()
                .filter(m -> !viewedIds.contains(m.getId()))
                .map(m -> {
                    long score = 0;
                    // 分类得分权重：每次浏览得2分
                    if (m.getCategory() != null && categoryWeights.containsKey(m.getCategory().getId())) {
                        score += categoryWeights.get(m.getCategory().getId()) * 2;
                    }
                    // 标签得分权重：每个匹配的标签浏览得1分
                    if (m.getTags() != null) {
                        for (com.example.onlinecoursesystem.domain.CourseTag tag : m.getTags()) {
                            if (tagWeights.containsKey(tag.getId())) {
                                score += tagWeights.get(tag.getId());
                            }
                        }
                    }
                    return new java.util.AbstractMap.SimpleEntry<>(m, score);
                })
                .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue())) // 降序排列
                .map(java.util.Map.Entry::getKey)
                .limit(3)
                .collect(Collectors.toList());
        
        // 如果推荐不足3个，随机补充
        if (recommended.size() < 3) {
            List<CourseMaterial> remaining = all.stream()
                    .filter(m -> !viewedIds.contains(m.getId()))
                    .filter(m -> !recommended.contains(m))
                    .collect(Collectors.toList());
            Collections.shuffle(remaining);
            recommended.addAll(remaining.stream().limit(3 - recommended.size()).collect(Collectors.toList()));
        }
        
        return recommended;
    }

    public List<CourseMaterial> getRelatedMaterials(CourseMaterial currentMaterial) {
        List<CourseMaterial> all = courseMaterialRepository.findAll();
        Set<Long> currentTagIds = currentMaterial.getTags().stream()
                .map(t -> t.getId())
                .collect(Collectors.toSet());
        Long currentCategoryId = currentMaterial.getCategory() != null ? currentMaterial.getCategory().getId() : null;
        
        return all.stream()
                .filter(m -> !m.getId().equals(currentMaterial.getId()))
                .map(m -> {
                    long score = 0;
                    // 相同分类得2分
                    if (currentCategoryId != null && m.getCategory() != null && m.getCategory().getId().equals(currentCategoryId)) {
                        score += 2;
                    }
                    // 相同标签每个得1分
                    if (m.getTags() != null) {
                        long commonTagsCount = m.getTags().stream()
                                .filter(t -> currentTagIds.contains(t.getId()))
                                .count();
                        score += commonTagsCount;
                    }
                    return new java.util.AbstractMap.SimpleEntry<>(m, score);
                })
                .filter(e -> e.getValue() > 0) // 必须有相关性
                .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue())) // 降序排列
                .map(java.util.Map.Entry::getKey)
                .limit(3)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<CourseMaterial> getMaterialById(Long id) {
        String cacheKey = "material:" + id;
        try {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof CourseMaterial) {
                return Optional.of((CourseMaterial) cached);
            }
        } catch (Exception e) {
            log.warn("Redis get failed, fallback to DB: {}", e.getMessage());
        }
        
        Optional<CourseMaterial> material = courseMaterialRepository.findById(id);
        material.ifPresent(m -> {
            m.getTags().size(); // 强制初始化
            try {
                redisService.set(cacheKey, m, 30, TimeUnit.MINUTES);
            } catch (Exception e) {
                log.warn("Redis set failed: {}", e.getMessage());
            }
        });
        return material;
    }

    @CacheEvict(value = CACHE_NAME, allEntries = true)
    public CourseMaterial saveMaterial(CourseMaterial material) {
        CourseMaterial saved = courseMaterialRepository.save(material);
        redisService.delete("material:" + saved.getId());
        incrementMaterialCount();
        return saved;
    }

    @CacheEvict(value = CACHE_NAME, allEntries = true)
    public CourseMaterial createMaterial(CourseMaterial material) {
        CourseMaterial created = courseMaterialRepository.save(material);
        incrementMaterialCount();
        return created;
    }

    @Transactional
    @CacheEvict(value = CACHE_NAME, allEntries = true)
    public void deleteMaterial(Long id) {
        CourseMaterial material = courseMaterialRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("课程资料不存在: " + id));
        
        // 1. 删除收藏记录
        favoriteRepository.deleteByMaterial(material);
        log.info("Deleted favorites for material {}", id);
        
        // 2. 删除用户行为记录
        userActionRepository.deleteByMaterial(material);
        log.info("Deleted user actions for material {}", id);

        // 3. 删除测验题目
        courseQuizQuestionRepository.deleteByMaterial(material);
        log.info("Deleted quiz questions for material {}", id);

        // 4. 删除测验尝试记录
        courseQuizAttemptRepository.deleteByMaterial(material);
        log.info("Deleted quiz attempts for material {}", id);

        // 5. 删除用户错题记录
        userWrongQuestionRepository.deleteByMaterial(material);
        log.info("Deleted user wrong questions for material {}", id);

        // 6. 处理相关的勋章（将勋章的 material_id 置为空，或者删除勋章）
        // 这里选择将 material_id 置为空，因为勋章可能是通用的
        badgeRepository.findByMaterial(material).ifPresent(badge -> {
            badge.setMaterial(null);
            badgeRepository.save(badge);
        });
        log.info("Handled badges for material {}", id);
        
        // 7. 最后删除课程资料本身
        courseMaterialRepository.delete(material);
        log.info("Deleted material {}", id);
        
        redisService.delete("material:" + id);
        decrementMaterialCount();
    }

    private void incrementMaterialCount() {
        redisService.increment(MATERIAL_COUNT_KEY);
    }

    private void decrementMaterialCount() {
        redisService.decrement(MATERIAL_COUNT_KEY);
    }

    public Long getMaterialCount() {
        Object cached = redisService.get(MATERIAL_COUNT_KEY);
        if (cached != null) {
            return (Long) cached;
        }
        Long count = courseMaterialRepository.count();
        redisService.set(MATERIAL_COUNT_KEY, count, 1, TimeUnit.HOURS);
        return count;
    }

    public void recordMaterialView(Long materialId) {
        String viewKey = "material:views:" + materialId;
        redisService.increment(viewKey);
        redisService.expire(viewKey, 7, TimeUnit.DAYS);

        redisService.zsetAdd(HOT_MATERIALS_KEY, materialId.toString(), 
            redisService.get(viewKey) != null ? ((Number)redisService.get(viewKey)).doubleValue() : 1);
    }

    public List<CourseMaterial> getHotMaterials(int limit) {
        Set<Object> hotIds = redisService.zsetReverseRange(HOT_MATERIALS_KEY, 0, limit - 1);
        if (hotIds == null || hotIds.isEmpty()) {
            return getAllMaterials().stream().limit(limit).collect(Collectors.toList());
        }
        return hotIds.stream()
            .map(id -> courseMaterialRepository.findById(Long.parseLong(id.toString())))
            .filter(Optional::isPresent)
            .map(Optional::get)
            .collect(Collectors.toList());
    }

    public String generateAiSummary(String content) {
        try {
            String prompt = "请为以下课程内容生成一个简短的摘要（不超过200字）：\n" + content;
            String summary = aiService.chat(prompt);
            if (summary != null && !summary.isEmpty()) {
                return summary;
            }
        } catch (Exception e) {
            log.error("Failed to generate AI summary: {}", e.getMessage());
        }
        // 降级方案：使用内容的前200个字符作为摘要
        return content.length() > 200 ? content.substring(0, 200) + "..." : content;
    }
}
