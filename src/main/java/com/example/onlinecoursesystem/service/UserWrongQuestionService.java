package com.example.onlinecoursesystem.service;

import com.example.onlinecoursesystem.domain.UserWrongQuestion;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.repository.UserWrongQuestionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserWrongQuestionService {

    private final UserWrongQuestionRepository wrongQuestionRepository;

    @Autowired
    public UserWrongQuestionService(UserWrongQuestionRepository wrongQuestionRepository) {
        this.wrongQuestionRepository = wrongQuestionRepository;
    }

    /**
     * 记录用户的错题
     */
    public void recordWrongQuestion(User user, CourseMaterial material, String question, String optionA, String optionB, String optionC, String optionD, String correctAnswer, String userAnswer, String explanation) {
        // 检查是否已经记录过这道错题
        if (!wrongQuestionRepository.existsByUserAndQuestion(user, question)) {
            UserWrongQuestion wrongQuestion = new UserWrongQuestion();
            wrongQuestion.setUser(user);
            wrongQuestion.setMaterial(material);
            wrongQuestion.setQuestion(question);
            wrongQuestion.setOptionA(optionA);
            wrongQuestion.setOptionB(optionB);
            wrongQuestion.setOptionC(optionC);
            wrongQuestion.setOptionD(optionD);
            wrongQuestion.setCorrectAnswer(correctAnswer);
            wrongQuestion.setUserAnswer(userAnswer);
            wrongQuestion.setExplanation(explanation);
            wrongQuestionRepository.save(wrongQuestion);
        }
    }

    /**
     * 获取用户的错题列表
     */
    public List<UserWrongQuestion> getUserWrongQuestions(User user) {
        return wrongQuestionRepository.findByUser(user);
    }

    /**
     * 获取用户在指定课程中的错题列表
     */
    public List<UserWrongQuestion> getUserWrongQuestionsByMaterial(User user, Long materialId) {
        return wrongQuestionRepository.findByUserAndMaterialId(user, materialId);
    }

    /**
     * 删除错题
     */
    public void deleteWrongQuestion(Long id) {
        wrongQuestionRepository.deleteById(id);
    }

    /**
     * 根据ID获取错题详情
     */
    public Optional<UserWrongQuestion> getWrongQuestionById(Long id) {
        return wrongQuestionRepository.findById(id);
    }
}
