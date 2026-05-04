package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.Favorite;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.FavoriteRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class FavoriteService {

    private static final String FAVORITE_KEY_PREFIX = "user:favorite:";
    private static final String USER_FAVORITES_KEY_PREFIX = "user:favorite s:";

    private final FavoriteRepository favoriteRepository;
    private final RedisService redisService;

    public FavoriteService(FavoriteRepository favoriteRepository, RedisService redisService) {
        this.favoriteRepository = favoriteRepository;
        this.redisService = redisService;  
    }

    public void toggleFavorite(User user, CourseMaterial material) {
        String favoriteKey = FAVORITE_KEY_PREFIX + user.getId() + ":" + material.getId();
        String userFavoritesKey = USER_FAVORITES_KEY_PREFIX + user.getId();
        
        if (redisService.hasKey(favoriteKey)) {
            redisService.delete(favoriteKey);
            favoriteRepository.findByUserAndMaterial(user, material)
                .ifPresent(f -> {
                    favoriteRepository.delete(f);
                    redisService.setRemove(userFavoritesKey, material.getId());
                });
        } else {
            Favorite favorite = new Favorite();
            favorite.setUser(user);
            favorite.setMaterial(material);
            favoriteRepository.save(favorite);
            
            redisService.set(favoriteKey, true, 30, TimeUnit.DAYS);
            redisService.setAdd(userFavoritesKey, material.getId());
            redisService.expire(userFavoritesKey, 30, TimeUnit.DAYS);
        }
    }

    public boolean isFavorited(User user, CourseMaterial material) {
        if (user == null) return false;
        String favoriteKey = FAVORITE_KEY_PREFIX + user.getId() + ":" + material.getId();
        if (redisService.hasKey(favoriteKey)) {
            return true;
        }
        boolean exists = favoriteRepository.existsByUserAndMaterial(user, material);
        if (exists) {
            redisService.set(favoriteKey, true, 30, TimeUnit.DAYS);
        }
        return exists;
    }

    public List<Favorite> getUserFavorites(User user) {
        return favoriteRepository.findByUserOrderByCreatedAtDesc(user);
    }
}
