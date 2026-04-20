package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.UserRepository;
import com.example.onlinecoursesystem.service.QuizService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Optional;

@Controller
public class ShopController {

    private final QuizService quizService;
    private final UserRepository userRepository;

    public ShopController(QuizService quizService,
                          UserRepository userRepository) {
        this.quizService = quizService;
        this.userRepository = userRepository;
    }



    // 兑换奖品
    @PostMapping("/shop/rewards/{rewardId}/redeem")
    public String redeemReward(@PathVariable Long rewardId,
                               Authentication  authentication) {
        if (authentication == null) {
            return "redirect:/login";
        }

        Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }

        User user = userOpt.get();
        boolean success = quizService.redeemReward(user, rewardId);
        if (success) {
            return "redirect:/profile?redeemSuccess";
        } else {
            return "redirect:/profile?redeemFailed";
        }
    }
}

