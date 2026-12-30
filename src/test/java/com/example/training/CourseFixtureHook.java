package com.example.training;

import com.example.training.course.Course;
import com.example.training.testing.QuestionForm;
import com.example.training.testing.QuestionType;
import com.example.training.testing.QuizService;
import java.util.List;
import org.springframework.stereotype.Component;

/** Подготовка курса к публикации в тестах: добавляет вопросы, если их нет. */
@Component
public class CourseFixtureHook {

    private final QuizService quizService;

    public CourseFixtureHook(QuizService quizService) {
        this.quizService = quizService;
    }

    public void beforePublish(Course course) {
        if (quizService.questions(course.getId()).isEmpty()) {
            quizService.add(course.getId(), question("Вопрос 1", QuestionType.SINGLE, "Верно", true, "Неверно", false));
            quizService.add(course.getId(), question("Вопрос 2", QuestionType.MULTIPLE, "Да-1", true, "Да-2", true, "Нет", false));
        }
    }

    /** question("текст", тип, "вариант", правильный?, ...) */
    public static QuestionForm question(String text, QuestionType type, Object... options) {
        QuestionForm form = new QuestionForm();
        form.setText(text);
        form.setType(type);
        List<QuestionForm.OptionForm> list = new java.util.ArrayList<>();
        for (int i = 0; i < options.length; i += 2) {
            list.add(QuestionForm.OptionForm.of((String) options[i], (Boolean) options[i + 1]));
        }
        form.setOptions(list);
        return form;
    }
}
