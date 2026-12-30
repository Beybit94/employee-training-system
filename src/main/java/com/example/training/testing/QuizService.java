package com.example.training.testing;

import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import com.example.training.course.Course;
import com.example.training.course.CourseService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Редактор итогового теста курса. */
@Service
@Transactional
public class QuizService {

    private final QuestionRepository questions;
    private final CourseService courseService;

    public QuizService(QuestionRepository questions, CourseService courseService) {
        this.questions = questions;
        this.courseService = courseService;
    }

    @Transactional(readOnly = true)
    public List<Question> questions(Long courseId) {
        return questions.findByCourseIdOrderByPosition(courseId);
    }

    @Transactional(readOnly = true)
    public Question get(Long courseId, Long questionId) {
        return questions.findById(questionId)
                .filter(q -> q.getCourse().getId().equals(courseId))
                .orElseThrow(() -> new NotFoundException("Вопрос не найден"));
    }

    public Question add(Long courseId, QuestionForm form) {
        Course course = courseService.editableDraft(courseId);
        check(form);
        int position = (int) questions.countByCourseId(courseId) + 1;
        Question q = new Question(course, position, form.getText(), form.getType());
        q.replaceOptions(form.filledOptions());
        course.touch();
        return questions.save(q);
    }

    public void update(Long courseId, Long questionId, QuestionForm form) {
        Course course = courseService.editableDraft(courseId);
        check(form);
        Question q = get(courseId, questionId);
        q.update(form.getText(), form.getType());
        q.replaceOptions(form.filledOptions());
        course.touch();
    }

    public void delete(Long courseId, Long questionId) {
        Course course = courseService.editableDraft(courseId);
        questions.delete(get(courseId, questionId));
        questions.flush();
        int pos = 1;
        for (Question q : questions.findByCourseIdOrderByPosition(courseId)) {
            q.setPosition(pos++);
        }
        course.touch();
    }

    public void updateSettings(Long courseId, int passingScore, int maxAttempts) {
        Course course = courseService.editableDraft(courseId);
        if (passingScore < 1 || passingScore > 100) {
            throw new BusinessException("Проходной балл должен быть от 1 до 100%");
        }
        if (maxAttempts < 1 || maxAttempts > 10) {
            throw new BusinessException("Количество попыток должно быть от 1 до 10");
        }
        course.updateTestSettings(passingScore, maxAttempts);
    }

    private static void check(QuestionForm form) {
        List<String> errors = form.validate();
        if (!errors.isEmpty()) {
            throw new BusinessException(String.join("; ", errors));
        }
    }
}
