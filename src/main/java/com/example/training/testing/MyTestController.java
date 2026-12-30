package com.example.training.testing;

import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.user.AppUserPrincipal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/my/assignments/{id}")
public class MyTestController {

    private static final String PARAM_PREFIX = "q_";

    private final AssignmentService assignmentService;
    private final AttemptService attemptService;
    private final QuizService quizService;

    public MyTestController(AssignmentService assignmentService, AttemptService attemptService, QuizService quizService) {
        this.assignmentService = assignmentService;
        this.attemptService = attemptService;
        this.quizService = quizService;
    }

    @GetMapping("/test")
    public String test(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me, Model model,
                       RedirectAttributes redirect) {
        Assignment a = assignmentService.getOwn(id, me.getId());
        AttemptService.Availability availability = attemptService.availability(a);
        if (!availability.available()) {
            redirect.addFlashAttribute("error", "Тест недоступен: " + availability.reason());
            return "redirect:/my/assignments/" + id;
        }
        model.addAttribute("a", a);
        model.addAttribute("availability", availability);
        model.addAttribute("questions", attemptService.testView(a.getCourse().getId()));
        return "my/test/take";
    }

    @PostMapping("/test")
    public String submit(@PathVariable Long id, @RequestParam MultiValueMap<String, String> params,
                         @AuthenticationPrincipal AppUserPrincipal me) {
        Attempt attempt = attemptService.submit(id, me.getId(), parseAnswers(params));
        return "redirect:/my/assignments/" + id + "/attempts/" + attempt.getId();
    }

    @GetMapping("/attempts/{attemptId}")
    public String result(@PathVariable Long id, @PathVariable Long attemptId,
                         @AuthenticationPrincipal AppUserPrincipal me, Model model) {
        Assignment a = assignmentService.getOwn(id, me.getId());
        Attempt attempt = attemptService.get(id, attemptId);
        model.addAttribute("a", a);
        model.addAttribute("attempt", attempt);
        model.addAttribute("questions", quizService.questions(a.getCourse().getId()));
        model.addAttribute("review", attemptService.review(attempt));
        model.addAttribute("selected", attempt.selectedOptionIds());
        // Правильные ответы раскрываются только когда обучение по назначению завершено.
        model.addAttribute("reveal", a.getStatus().isFinished());
        model.addAttribute("availability", attemptService.availability(a));
        return "my/test/result";
    }

    /** Параметры вида q_{questionId}=optionId (несколько значений для вопросов с несколькими ответами). */
    static Map<Long, Set<Long>> parseAnswers(MultiValueMap<String, String> params) {
        Map<Long, Set<Long>> result = new HashMap<>();
        params.forEach((key, values) -> {
            if (!key.startsWith(PARAM_PREFIX)) {
                return;
            }
            try {
                Long questionId = Long.valueOf(key.substring(PARAM_PREFIX.length()));
                Set<Long> options = new HashSet<>();
                for (String v : values) {
                    options.add(Long.valueOf(v));
                }
                result.put(questionId, options);
            } catch (NumberFormatException ignored) {
                // посторонние параметры игнорируем
            }
        });
        return result;
    }
}
