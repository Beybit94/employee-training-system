package com.example.training.course;

import com.example.training.testing.QuizService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/**
 * Собирает модель страницы курса у менеджера: курс, уроки, тест
 * (и далее — отзывы), чтобы контроллер не разрастался.
 */
@Component
public class CoursePageModel {

    private final QuizService quizService;

    public CoursePageModel(QuizService quizService) {
        this.quizService = quizService;
    }

    public void fill(Course course, Model model) {
        model.addAttribute("course", course);
        model.addAttribute("questions", quizService.questions(course.getId()));
    }
}
