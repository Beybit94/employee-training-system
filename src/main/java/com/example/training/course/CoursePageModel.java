package com.example.training.course;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/**
 * Собирает модель страницы курса у менеджера. Отдельный компонент, чтобы следующие фичи
 * (тест, назначения, отзывы) добавляли свои блоки, не разрастая контроллер.
 */
@Component
public class CoursePageModel {

    public void fill(Course course, Model model) {
        model.addAttribute("course", course);
    }
}
