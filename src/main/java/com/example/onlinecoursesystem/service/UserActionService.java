package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserAction;
import com.example.onlinecoursesystem.repository.UserActionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class UserActionService {

    private static final String USER_VIEW_COUNT_KEY = "user:view:count:";
    private static final String MATERIAL_POPULARITY_KEY = "material:popularity";

    private final UserActionRepository userActionRepository;
    private final RedisService redisService;

    public UserActionService(UserActionRepository userActionRepository, RedisService redisService) {
        this.userActionRepository = userActionRepository;
        this.redisService = redisService;
    }

    public void syncViewCountsToRedis() {
        List<UserAction> allActions = userActionRepository.findAll();
        System.out.println("========== 同步数据: 发现 " + allActions.size() + " 条UserAction记录 ==========");
        
        if (allActions.isEmpty()) {
            System.out.println("警告: UserAction 表为空，无法同步！");
            return;
        }
        
        java.util.Map<Long, Long> materialCounts = new java.util.HashMap<>();
        java.util.Map<Long, Long> userCounts = new java.util.HashMap<>();
        
        for (UserAction action : allActions) {
            if (action.getMaterial() != null) {
                Long materialId = action.getMaterial().getId();
                materialCounts.put(materialId, materialCounts.getOrDefault(materialId, 0L) + 1);
            }
            
            if (action.getUser() != null) {
                Long userId = action.getUser().getId();
                userCounts.put(userId, userCounts.getOrDefault(userId, 0L) + 1);
            }
        }
        
        System.out.println("资料点击统计: " + materialCounts);
        System.out.println("用户点击统计: " + userCounts);
        
        for (java.util.Map.Entry<Long, Long> entry : materialCounts.entrySet()) {
            redisService.zsetAdd(MATERIAL_POPULARITY_KEY, entry.getKey().toString(), entry.getValue());
        }
        
        for (java.util.Map.Entry<Long, Long> entry : userCounts.entrySet()) {
            redisService.set(USER_VIEW_COUNT_KEY + entry.getKey(), entry.getValue());
        }
        
        System.out.println("========== 同步完成 ==========");
    }

    public void logViewAction(User user, CourseMaterial material) {
        UserAction action = new UserAction();
        action.setUser(user);
        action.setMaterial(material);
        action.setActionType("VIEW");
        userActionRepository.save(action);

        if (user != null) {
            redisService.increment(USER_VIEW_COUNT_KEY + user.getId());
            redisService.expire(USER_VIEW_COUNT_KEY + user.getId(), 7, TimeUnit.DAYS);
        }
        
        if (material != null) {
            redisService.zsetIncrementScore(MATERIAL_POPULARITY_KEY, material.getId().toString(), 1);
        }
    }
    
    public List<Object> getTopPopularMaterials(int limit) {
        return new java.util.ArrayList<>(redisService.zsetReverseRange(MATERIAL_POPULARITY_KEY, 0, limit - 1));
    }

    public Long getUserViewCount(Long userId) {
        Object cached = redisService.get(USER_VIEW_COUNT_KEY + userId);
        if (cached != null) {
            return ((Number) cached).longValue();
        }
        return 0L;
    }

    public Long getMaterialViewCount(Long materialId) {
        Double score = redisService.zsetScore(MATERIAL_POPULARITY_KEY, materialId.toString());
        return score != null ? score.longValue() : 0L;
    }
}
