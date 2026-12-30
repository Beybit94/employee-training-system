package com.example.training;

import com.example.training.course.Course;
import com.example.training.course.CourseForm;
import com.example.training.course.CourseRepository;
import com.example.training.course.CourseService;
import com.example.training.course.LessonForm;
import com.example.training.user.User;
import org.springframework.stereotype.Component;

@Component
public class TestCourses {

    private final CourseService courseService;
    private final CourseRepository courseRepository;
    private final CourseFixtureHook hook;

    public TestCourses(CourseService courseService, CourseRepository courseRepository, CourseFixtureHook hook) {
        this.courseService = courseService;
        this.courseRepository = courseRepository;
        this.hook = hook;
    }

    public Course draft(User author, int lessons) {
        CourseForm form = new CourseForm();
        form.setTitle("Курс " + System.nanoTime());
        form.setDescription("Описание курса");
        Course course = courseService.create(form, author.getId());
        for (int i = 1; i <= lessons; i++) {
            LessonForm lesson = new LessonForm();
            lesson.setTitle("Урок " + i);
            lesson.setContent("Материал урока " + i);
            courseService.addLesson(course.getId(), lesson);
        }
        courseRepository.flush();
        return course;
    }

    /** Опубликованный курс с уроками (и тестом, когда он появится — через hook). */
    public Course published(User author, int lessons) {
        Course course = draft(author, lessons);
        hook.beforePublish(course);
        courseService.publish(course.getId());
        courseRepository.flush();
        return course;
    }
}
