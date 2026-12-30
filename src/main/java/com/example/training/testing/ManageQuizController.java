package com.example.training.testing;

import com.example.training.course.CourseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manage/courses/{courseId}/test")
public class ManageQuizController {

    private final QuizService quizService;
    private final CourseService courseService;

    public ManageQuizController(QuizService quizService, CourseService courseService) {
        this.quizService = quizService;
        this.courseService = courseService;
    }

    @PostMapping("/settings")
    public String settings(@PathVariable Long courseId, @RequestParam int passingScore, @RequestParam int maxAttempts,
                           RedirectAttributes redirect) {
        quizService.updateSettings(courseId, passingScore, maxAttempts);
        redirect.addFlashAttribute("success", "Настройки теста сохранены");
        return "redirect:/manage/courses/" + courseId;
    }

    @GetMapping("/questions/new")
    public String newQuestion(@PathVariable Long courseId, Model model) {
        model.addAttribute("course", courseService.editableDraft(courseId));
        model.addAttribute("form", QuestionForm.empty());
        model.addAttribute("types", QuestionType.values());
        return "manage/quiz/question-form";
    }

    @PostMapping("/questions/new")
    public String create(@PathVariable Long courseId, @ModelAttribute("form") QuestionForm form, Model model,
                         RedirectAttributes redirect) {
        if (!form.validate().isEmpty()) {
            return reRender(courseId, null, form, model);
        }
        quizService.add(courseId, form);
        redirect.addFlashAttribute("success", "Вопрос добавлен");
        return "redirect:/manage/courses/" + courseId;
    }

    @GetMapping("/questions/{questionId}/edit")
    public String edit(@PathVariable Long courseId, @PathVariable Long questionId, Model model) {
        model.addAttribute("course", courseService.editableDraft(courseId));
        model.addAttribute("question", quizService.get(courseId, questionId));
        model.addAttribute("form", QuestionForm.of(quizService.get(courseId, questionId)));
        model.addAttribute("types", QuestionType.values());
        return "manage/quiz/question-form";
    }

    @PostMapping("/questions/{questionId}/edit")
    public String update(@PathVariable Long courseId, @PathVariable Long questionId,
                         @ModelAttribute("form") QuestionForm form, Model model, RedirectAttributes redirect) {
        if (!form.validate().isEmpty()) {
            return reRender(courseId, questionId, form, model);
        }
        quizService.update(courseId, questionId, form);
        redirect.addFlashAttribute("success", "Вопрос сохранён");
        return "redirect:/manage/courses/" + courseId;
    }

    @PostMapping("/questions/{questionId}/delete")
    public String delete(@PathVariable Long courseId, @PathVariable Long questionId, RedirectAttributes redirect) {
        quizService.delete(courseId, questionId);
        redirect.addFlashAttribute("success", "Вопрос удалён");
        return "redirect:/manage/courses/" + courseId;
    }

    private String reRender(Long courseId, Long questionId, QuestionForm form, Model model) {
        model.addAttribute("course", courseService.get(courseId));
        if (questionId != null) {
            model.addAttribute("question", quizService.get(courseId, questionId));
        }
        model.addAttribute("errors", form.validate());
        model.addAttribute("types", QuestionType.values());
        form.padOptions();
        return "manage/quiz/question-form";
    }
}
