package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.*;
import com.example.onlinecoursesystem.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);

    private final CourseQuizQuestionRepository questionRepository;
    private final CourseQuizAttemptRepository attemptRepository;
    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final RewardRepository rewardRepository;
    private final UserRewardRepository userRewardRepository;
    private final UserWrongQuestionService wrongQuestionService;

    public QuizService(CourseQuizQuestionRepository questionRepository,
                       CourseQuizAttemptRepository attemptRepository,
                       BadgeRepository badgeRepository,
                       UserBadgeRepository userBadgeRepository,
                       RewardRepository rewardRepository,
                       UserRewardRepository userRewardRepository,
                       UserWrongQuestionService wrongQuestionService) {
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.badgeRepository = badgeRepository;
        this.userBadgeRepository = userBadgeRepository;
        this.rewardRepository = rewardRepository;
        this.userRewardRepository = userRewardRepository;
        this.wrongQuestionService = wrongQuestionService;
    }

    /**
     * 获取某课程的随机题目列表，最多 limit 道
     */
    public List<CourseQuizQuestion> getRandomQuestionsForMaterial(Long materialId, int limit) {
        List<CourseQuizQuestion> all = questionRepository.findByMaterial_Id(materialId);
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        Collections.shuffle(all);
        if (all.size() <= limit) {
            return all;
        }
        return all.subList(0, limit);
    }

    /**
     * 提交一次答题记录并返回结果
     *
     * @param answers key 为题目 ID，value 为选择的选项（A/B/C/D）
     */
    @Transactional
    public CourseQuizAttempt submitAttempt(User user,
                                           CourseMaterial material,
                                           Map<Long, String> answers) {
        if (user == null || material == null || answers == null || answers.isEmpty()) {
            throw new IllegalArgumentException("答题数据不完整");
        }

        Set<Long> questionIds = answers.keySet();
        List<CourseQuizQuestion> questions = questionRepository.findAllById(questionIds);
        Map<Long, CourseQuizQuestion> questionMap = questions.stream()
                .collect(Collectors.toMap(CourseQuizQuestion::getId, q -> q));

        int totalQuestions = answers.size();
        int correctCount = 0;

        for (Map.Entry<Long, String> entry : answers.entrySet()) {
            Long qId = entry.getKey();
            String userAnswer = normalizeOption(entry.getValue());
            CourseQuizQuestion question = questionMap.get(qId);
            if (question == null) {
                continue;
            }
            String correct = normalizeOption(question.getCorrectOption());
            if (correct.equals(userAnswer)) {
                correctCount++;
            } else {
                // 记录错题
                wrongQuestionService.recordWrongQuestion(
                        user,
                        material,
                        question.getQuestionText(),
                        question.getOptionA(),
                        question.getOptionB(),
                        question.getOptionC(),
                        question.getOptionD(),
                        correct,
                        userAnswer,
                        "该题目您回答错误，请查看课程内容后重试"
                );
            }
        }

        CourseQuizAttempt attempt = new CourseQuizAttempt();
        attempt.setUser(user);
        attempt.setMaterial(material);
        attempt.setTotalQuestions(totalQuestions);
        attempt.setCorrectCount(correctCount);
        attempt.setAllCorrect(correctCount == totalQuestions);
        attempt.setCreatedAt(Timestamp.from(Instant.now()));

        return attemptRepository.save(attempt);
    }

    private String normalizeOption(String option) {
        if (option == null) {
            return "";
        }
        return option.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 确保某课程有对应的勋章，没有则创建一个默认配置
     */
    @Transactional
    public Badge ensureCourseBadgeExists(CourseMaterial material) {
        return badgeRepository.findByMaterial(material)
                .orElseGet(() -> {
                    Badge badge = new Badge();
                    String title = material.getTitle() != null ? material.getTitle() : "课程";
                    badge.setName(title + " 完成勋章");
                    badge.setDescription("在课程「" + title + "」的考核中一次性全部答对获得。");
                    badge.setMaterial(material);
                    badge.setValue(10);
                    badge.setIconClass("bi-award");
                    badge.setCreatedAt(Timestamp.from(Instant.now()));
                    log.info("Created badge for material {} ({})", material.getId(), title);
                    return badgeRepository.save(badge);
                });
    }

    /**
     * 如果本次答题全部正确且尚未获得该课程勋章，则授予勋章
     *
     * @return 是否本次新获得勋章
     */
    @Transactional
    public boolean awardBadgeIfEligible(User user,
                                        CourseMaterial material,
                                        CourseQuizAttempt attempt) {
        if (!attempt.isAllCorrect()) {
            return false;
        }
        Badge badge = ensureCourseBadgeExists(material);
        Optional<UserBadge> existing = userBadgeRepository.findByUserAndBadge(user, badge);
        if (existing.isPresent()) {
            return false;
        }
        UserBadge userBadge = new UserBadge();
        userBadge.setUser(user);
        userBadge.setBadge(badge);
        userBadge.setCreatedAt(Timestamp.from(Instant.now()));
        userBadgeRepository.save(userBadge);
        log.info("User {} got badge {} for material {}", user.getId(), badge.getId(), material.getId());
        return true;
    }

    /**
     * 计算用户当前拥有的勋章总值
     */
    public int calculateUserBadgeValue(User user) {
        List<UserBadge> badges = userBadgeRepository.findByUser(user);
        int total = badges.stream()
                .map(UserBadge::getBadge)
                .filter(Objects::nonNull)
                .mapToInt(Badge::getValue)
                .sum();

        // 减去已消耗的勋章值
        List<UserReward> userRewards = userRewardRepository.findByUser(user);
        int spent = userRewards.stream()
                .filter(ur -> !"CANCELLED".equalsIgnoreCase(ur.getStatus()))
                .map(UserReward::getReward)
                .filter(Objects::nonNull)
                .mapToInt(Reward::getCostValue)
                .sum();

        return Math.max(0, total - spent);
    }

    /**
     * 兑换奖品，如果勋章值足够且库存允许则创建兑换记录
     */
    @Transactional
    public boolean redeemReward(User user, Long rewardId) {
        Reward reward = rewardRepository.findById(rewardId)
                .orElseThrow(() -> new IllegalArgumentException("奖品不存在: " + rewardId));

        int available = calculateUserBadgeValue(user);
        if (available < reward.getCostValue()) {
            return false;
        }

        if (reward.getStock() != null && reward.getStock() <= 0) {
            return false;
        }

        // 创建兑换记录
        UserReward userReward = new UserReward();
        userReward.setUser(user);
        userReward.setReward(reward);
        userReward.setStatus("PENDING");
        userReward.setCreatedAt(Timestamp.from(Instant.now()));
        userRewardRepository.save(userReward);

        // 扣减库存（如适用）
        if (reward.getStock() != null) {
            reward.setStock(reward.getStock() - 1);
            rewardRepository.save(reward);
        }

        log.info("User {} redeemed reward {} (cost {})", user.getId(), reward.getId(), reward.getCostValue());
        return true;
    }
}

