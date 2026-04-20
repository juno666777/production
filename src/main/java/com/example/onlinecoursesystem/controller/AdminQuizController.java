package com.example.onlinecoursesystem.controller;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import com.example.onlinecoursesystem.domain.CourseQuizQuestion;
import com.example.onlinecoursesystem.repository.CourseQuizQuestionRepository;
import com.example.onlinecoursesystem.service.AiService;
import com.example.onlinecoursesystem.service.CourseMaterialService;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/materials")
public class AdminQuizController {

    private final CourseMaterialService courseMaterialService;
    private final CourseQuizQuestionRepository questionRepository;
    private final AiService aiService;

    public AdminQuizController(CourseMaterialService courseMaterialService,
                               CourseQuizQuestionRepository questionRepository,
                               AiService aiService) {
        this.courseMaterialService = courseMaterialService;
        this.questionRepository = questionRepository;
        this.aiService = aiService;
    }

    @GetMapping("/{id}/quiz")
    public String quizEditor(@PathVariable Long id, Model model) {
        Optional<CourseMaterial> materialOpt = courseMaterialService.getMaterialById(id);
        if (materialOpt.isEmpty()) {
            return "redirect:/admin/materials/list?notfound";
        }
        CourseMaterial material = materialOpt.get();
        List<CourseQuizQuestion> questions = questionRepository.findByMaterial_Id(id);
        model.addAttribute("material", material);
        model.addAttribute("questions", questions);
        model.addAttribute("questionCount", questions.size());
        return "admin-materials-quiz";
    }

    @PostMapping("/{id}/quiz/add")
    public String addQuestion(@PathVariable Long id,
                              @RequestParam String questionText,
                              @RequestParam String optionA,
                              @RequestParam String optionB,
                              @RequestParam String optionC,
                              @RequestParam String optionD,
                              @RequestParam String correctOption) {
        Optional<CourseMaterial> materialOpt = courseMaterialService.getMaterialById(id);
        if (materialOpt.isEmpty()) {
            return "redirect:/admin/materials/list?notfound";
        }
        CourseMaterial material = materialOpt.get();

        CourseQuizQuestion question = new CourseQuizQuestion();
        question.setMaterial(material);
        question.setQuestionText(questionText);
        question.setOptionA(optionA);
        question.setOptionB(optionB);
        question.setOptionC(optionC);
        question.setOptionD(optionD);
        question.setCorrectOption(correctOption);

        questionRepository.save(question);
        return "redirect:/admin/materials/" + id + "/quiz?saved";
    }

    @PostMapping("/{materialId}/quiz/{questionId}/edit")
    public String editQuestion(@PathVariable Long materialId,
                               @PathVariable Long questionId,
                               @RequestParam String questionText,
                               @RequestParam String optionA,
                               @RequestParam String optionB,
                               @RequestParam String optionC,
                               @RequestParam String optionD,
                               @RequestParam String correctOption) {
        Optional<CourseQuizQuestion> questionOpt = questionRepository.findById(questionId);
        if (questionOpt.isPresent()) {
            CourseQuizQuestion question = questionOpt.get();
            question.setQuestionText(questionText);
            question.setOptionA(optionA);
            question.setOptionB(optionB);
            question.setOptionC(optionC);
            question.setOptionD(optionD);
            question.setCorrectOption(correctOption);
            questionRepository.save(question);
        }
        return "redirect:/admin/materials/" + materialId + "/quiz?saved";
    }

    @PostMapping("/{materialId}/quiz/{questionId}/delete")
    public String deleteQuestion(@PathVariable Long materialId,
                                 @PathVariable Long questionId) {
        questionRepository.deleteById(questionId);
        return "redirect:/admin/materials/" + materialId + "/quiz?deleted";
    }

    @PostMapping("/{id}/quiz/generate")
    public String generateQuestions(@PathVariable Long id,
                                    RedirectAttributes redirectAttributes) {
        Optional<CourseMaterial> materialOpt = courseMaterialService.getMaterialById(id);
        if (materialOpt.isEmpty()) {
            return "redirect:/admin/materials/list?notfound";
        }
        CourseMaterial material = materialOpt.get();

        String content = material.getTitle() + "\n\n" + (material.getContent() != null ? material.getContent() : "");
        List<AiService.QuizQuestion> generatedQuestions = aiService.generateQuizQuestions(content, 10);

        if (generatedQuestions.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "AI生成题目失败，请稍后重试或检查AI服务是否正常运行。");
        } else {
            for (AiService.QuizQuestion q : generatedQuestions) {
                CourseQuizQuestion question = new CourseQuizQuestion();
                question.setMaterial(material);
                question.setQuestionText(q.getQuestionText());
                question.setOptionA(q.getOptionA());
                question.setOptionB(q.getOptionB());
                question.setOptionC(q.getOptionC());
                question.setOptionD(q.getOptionD());
                question.setCorrectOption(q.getCorrectOption());
                questionRepository.save(question);
            }
            redirectAttributes.addFlashAttribute("success", "成功生成 " + generatedQuestions.size() + " 道题目！");
        }

        return "redirect:/admin/materials/" + id + "/quiz";
    }
}

