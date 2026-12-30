package com.example.training.assignment;

import com.example.training.feedback.FeedbackService;
import com.example.training.testing.Attempt;
import com.example.training.testing.AttemptService;
import com.example.training.testing.QuizService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/** Модель страницы назначения (у менеджера и у сотрудника). */
@Component
public class AssignmentPageModel {

    private final AssignmentService assignmentService;
    private final AttemptService attemptService;
    private final QuizService quizService;
    private final FeedbackService feedbackService;

    public AssignmentPageModel(AssignmentService assignmentService, AttemptService attemptService,
                               QuizService quizService, FeedbackService feedbackService) {
        this.assignmentService = assignmentService;
        this.attemptService = attemptService;
        this.quizService = quizService;
        this.feedbackService = feedbackService;
    }

    public void fillManager(Assignment assignment, Model model) {
        fillCommon(assignment, model);
        List<Attempt> attempts = attemptService.attempts(assignment.getId());
        Map<Long, Map<Long, Boolean>> reviews = new LinkedHashMap<>();
        attempts.forEach(at -> reviews.put(at.getId(), attemptService.review(at)));
        model.addAttribute("questions", quizService.questions(assignment.getCourse().getId()));
        model.addAttribute("reviews", reviews);
    }

    public void fillEmployee(Assignment assignment, Model model) {
        fillCommon(assignment, model);
        model.addAttribute("questionCount", quizService.questions(assignment.getCourse().getId()).size());
    }

    private void fillCommon(Assignment assignment, Model model) {
        model.addAttribute("a", assignment);
        model.addAttribute("progress", assignmentService.progressOf(assignment));
        model.addAttribute("studied", assignmentService.studiedLessonIds(assignment.getId()));
        model.addAttribute("attempts", attemptService.attempts(assignment.getId()));
        model.addAttribute("availability", attemptService.availability(assignment));
        model.addAttribute("feedback", feedbackService.forAssignment(assignment.getId()).orElse(null));
    }
}
