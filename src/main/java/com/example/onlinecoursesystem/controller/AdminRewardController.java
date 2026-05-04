package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.Reward;
import com.example.onlinecoursesystem.repository.RewardRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/rewards")
public class AdminRewardController { 

    private final RewardRepository rewardRepository;

    public AdminRewardController(RewardRepository rewardRepository) {
        this.rewardRepository = rewardRepository;
    }


    // 显示奖励列表
    @GetMapping
    public String listRewards(Model model) {
        List<Reward> rewards = rewardRepository.findAll();
        model.addAttribute("rewards", rewards);
        return "admin-rewards";
    }

    // 创建奖励
    @PostMapping
    public String createReward(@RequestParam String name,
                               @RequestParam(required = false) String description,
                               @RequestParam int costValue,
                               @RequestParam(required = false) Integer stock) {
        if (name == null || name.isBlank() || costValue <= 0) {
            return "redirect:/admin/rewards?error";
        }
        Reward reward = new Reward();
        reward.setName(name);
        reward.setDescription(description);
        reward.setCostValue(costValue);
        reward.setStock(stock);
        rewardRepository.save(reward);
        return "redirect:/admin/rewards?saved";
    }

    // 编辑奖励
    @PostMapping("/{id}/edit")
    public String editReward(@PathVariable Long id,
                             @RequestParam String name,
                             @RequestParam(required = false) String description,
                             @RequestParam int costValue,
                             @RequestParam(required = false) Integer stock) {
        Optional<Reward> rewardOpt = rewardRepository.findById(id);
        if (rewardOpt.isPresent() && name != null && !name.isBlank() && costValue > 0) {
            Reward reward = rewardOpt.get();
            reward.setName(name);
            reward.setDescription(description);
            reward.setCostValue(costValue);
            reward.setStock(stock);
            rewardRepository.save(reward);
        }
        return "redirect:/admin/rewards?saved";
    }

    // 删除奖励
    @PostMapping("/{id}/delete")
    public String deleteReward(@PathVariable Long id) {
        rewardRepository.deleteById(id);
        return "redirect:/admin/rewards?deleted";
    }
}

