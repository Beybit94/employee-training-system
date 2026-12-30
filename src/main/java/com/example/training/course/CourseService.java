package com.example.training.course;

import com.example.training.assignment.AssignmentRepository;
import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import com.example.training.testing.QuestionRepository;
import com.example.training.user.UserService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courses;
    private final UserService userService;
    private final AssignmentRepository assignments;
    private final QuestionRepository questions;

    public CourseService(CourseRepository courses, UserService userService, AssignmentRepository assignments,
                         QuestionRepository questions) {
        this.courses = courses;
        this.userService = userService;
        this.assignments = assignments;
        this.questions = questions;
    }

    @Transactional(readOnly = true)
    public List<Course> list(CourseStatus status) {
        return courses.findAllByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Course> published() {
        return courses.findByStatusOrderByTitle(CourseStatus.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> lessonCounts() {
        Map<Long, Long> result = new HashMap<>();
        for (Object[] row : courses.countLessonsByCourse()) {
            result.put((Long) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Course get(Long id) {
        return courses.findById(id).orElseThrow(() -> new NotFoundException("Курс не найден"));
    }

    public Course create(CourseForm form, Long authorId) {
        return courses.save(new Course(form.getTitle(), form.getDescription(), userService.get(authorId)));
    }

    public void update(Long id, CourseForm form) {
        editableDraft(id).update(form.getTitle(), form.getDescription());
    }

    public void delete(Long id) {
        courses.delete(editableDraft(id));
    }

    public Lesson addLesson(Long courseId, LessonForm form) {
        return editableDraft(courseId).addLesson(form.getTitle(), form.getContent(), form.getLinkUrl());
    }

    @Transactional(readOnly = true)
    public Lesson getLesson(Long courseId, Long lessonId) {
        return findLesson(get(courseId), lessonId);
    }

    public void updateLesson(Long courseId, Long lessonId, LessonForm form) {
        Course course = editableDraft(courseId);
        findLesson(course, lessonId).update(form.getTitle(), form.getContent(), form.getLinkUrl());
        course.touch();
    }

    public void deleteLesson(Long courseId, Long lessonId) {
        Course course = editableDraft(courseId);
        course.removeLesson(findLesson(course, lessonId));
    }

    public void moveLesson(Long courseId, Long lessonId, int delta) {
        Course course = editableDraft(courseId);
        course.moveLesson(findLesson(course, lessonId), Integer.signum(delta));
    }

    public void publish(Long id) {
        Course course = get(id);
        if (!course.isDraft()) {
            throw new BusinessException("Опубликовать можно только черновик");
        }
        if (course.getLessons().isEmpty()) {
            throw new BusinessException("Нельзя опубликовать курс без уроков: добавьте хотя бы один урок");
        }
        if (questions.countByCourseId(id) == 0) {
            throw new BusinessException("Нельзя опубликовать курс без теста: добавьте хотя бы один вопрос в тест");
        }
        course.setStatus(CourseStatus.PUBLISHED);
    }

    public void archive(Long id) {
        Course course = get(id);
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BusinessException("В архив можно перевести только опубликованный курс");
        }
        course.setStatus(CourseStatus.ARCHIVED);
    }

    public void returnToDraft(Long id) {
        Course course = get(id);
        if (course.isDraft()) {
            return;
        }
        if (assignments.existsByCourseId(id)) {
            throw new BusinessException("Курс уже назначался сотрудникам — вернуть его в черновик нельзя. "
                    + "Создайте новую версию курса.");
        }
        course.setStatus(CourseStatus.DRAFT);
    }

    /** Курс, который можно редактировать: только черновик. */
    public Course editableDraft(Long id) {
        Course course = get(id);
        if (!course.isDraft()) {
            throw new BusinessException("Редактировать можно только черновик курса");
        }
        return course;
    }

    private static Lesson findLesson(Course course, Long lessonId) {
        return course.getLessons().stream()
                .filter(l -> l.getId().equals(lessonId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Урок не найден"));
    }
}
