package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseQuizAttempt;
import com.example.onlinecoursesystem.domain.CourseQuizQuestion;
import com.example.onlinecoursesystem.domain.User;
import com.example.onlinecoursesystem.repository.UserRepository;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import com.example.onlinecoursesystem.service.QuizService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class QuizController {

    private final CourseMaterialService courseMaterialService;
    private final QuizService quizService;
    private final UserRepository userRepository;

    public QuizController(CourseMaterialService courseMaterialService,
                          QuizService quizService,
                          UserRepository userRepository) {
        this.courseMaterialService = courseMaterialService;
        this.quizService = quizService;
        this.userRepository = userRepository;
    }

    @GetMapping("/materials/{id}/quiz")
    public String startQuiz(@PathVariable Long id,
                            Model model,
                            Authentication authentication) {
        if (authentication == null) {
            return "redirect:/login";
        }

        Optional<CourseMaterial> materialOpt = courseMaterialService.getMaterialById(id);
        if (materialOpt.isEmpty()) {
            return "redirect:/materials?notfound";
        }

        CourseMaterial material = materialOpt.get();
        List<CourseQuizQuestion> questions = quizService.getRandomQuestionsForMaterial(id, 10);

        model.addAttribute("material", material);
        model.addAttribute("questions", questions);

        return "material-quiz";
    }

    @PostMapping("/materials/{id}/quiz/submit")
    public String submitQuiz(@PathVariable Long id,
                             @RequestParam Map<String, String> params,
                             Model model,
                             Authentication authentication) {
        if (authentication == null) {
            return "redirect:/login";
        }

        Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
        Optional<CourseMaterial> materialOpt = courseMaterialService.getMaterialById(id);
        if (userOpt.isEmpty() || materialOpt.isEmpty()) {
            return "redirect:/materials?notfound";
        }

        User user = userOpt.get();
        CourseMaterial material = materialOpt.get();

        // 解析答案，表单中使用 answers_{questionId} 的命名
        Map<Long, String> answers = new HashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("answer_")) {
                try {
                    Long qid = Long.parseLong(key.substring("answer_".length()));
                    answers.put(qid, value);
                } catch (NumberFormatException ignored) {
                }
            }
        });

        if (answers.isEmpty()) {
            return "redirect:/materials/" + id + "/quiz?empty";
        }

        CourseQuizAttempt attempt = quizService.submitAttempt(user, material, answers);
        boolean gotBadge = quizService.awardBadgeIfEligible(user, material, attempt);

        model.addAttribute("material", material);
        model.addAttribute("attempt", attempt);
        model.addAttribute("gotBadge", gotBadge);

        return "material-quiz-result";
    }
}

