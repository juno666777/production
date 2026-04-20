package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.UserAction;
import com.example.onlinecoursesystem.repository.UserActionRepository;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class UserActionService {

    private static final String USER_VIEW_COUNT_KEY = "user:view:count:";
    private static final String MATERIAL_VIEW_COUNT_KEY = "material:view:count:";

    private final UserActionRepository userActionRepository;
    private final RedisService redisService;

    public UserActionService(UserActionRepository userActionRepository, RedisService redisService) {
        this.userActionRepository = userActionRepository;
        this.redisService = redisService;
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
            redisService.increment(MATERIAL_VIEW_COUNT_KEY + material.getId());
            redisService.expire(MATERIAL_VIEW_COUNT_KEY + material.getId(), 7, TimeUnit.DAYS);
        }
    }

    public Long getUserViewCount(Long userId) {
        Object cached = redisService.get(USER_VIEW_COUNT_KEY + userId);
        if (cached != null) {
            return ((Number) cached).longValue();
        }
        return 0L;
    }

    public Long getMaterialViewCount(Long materialId) {
        Object cached = redisService.get(MATERIAL_VIEW_COUNT_KEY + materialId);
        if (cached != null) {
            return ((Number) cached).longValue();
        }
        return 0L;
    }
}
