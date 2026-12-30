package com.example.training;

import com.example.training.course.Course;
import org.springframework.stereotype.Component;

/** Подготовка курса к публикации в тестах (дополняется по мере появления условий публикации). */
@Component
public class CourseFixtureHook {

    public void beforePublish(Course course) {
    }
}
