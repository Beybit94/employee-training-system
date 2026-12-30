package com.example.training.course;

import com.example.training.feedback.CourseFeedback;
import com.example.training.feedback.FeedbackService;
import com.example.training.testing.QuizService;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/**
 * Собирает модель страницы курса у менеджера: курс, уроки, тест
 * (и далее — отзывы), чтобы контроллер не разрастался.
 */
@Component
public class CoursePageModel {

    private final QuizService quizService;
    private final FeedbackService feedbackService;

    public CoursePageModel(QuizService quizService, FeedbackService feedbackService) {
        this.quizService = quizService;
        this.feedbackService = feedbackService;
    }

    public void fill(Course course, Model model) {
        model.addAttribute("course", course);
        model.addAttribute("questions", quizService.questions(course.getId()));
        List<CourseFeedback> feedback = feedbackService.forCourse(course.getId());
        model.addAttribute("feedback", feedback);
        model.addAttribute("feedbackSummary", feedbackService.summary(feedback));
    }
}
