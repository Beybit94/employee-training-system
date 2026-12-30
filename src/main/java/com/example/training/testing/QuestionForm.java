package com.example.training.testing;

import java.util.ArrayList;
import java.util.List;

public class QuestionForm {

    public static final int MAX_OPTIONS = 10;
    private static final int FORM_ROWS = 6;

    private String text;
    private QuestionType type = QuestionType.SINGLE;
    private List<OptionForm> options = new ArrayList<>();

    public static QuestionForm empty() {
        QuestionForm form = new QuestionForm();
        form.padOptions();
        return form;
    }

    public static QuestionForm of(Question q) {
        QuestionForm form = new QuestionForm();
        form.text = q.getText();
        form.type = q.getType();
        for (AnswerOption o : q.getOptions()) {
            OptionForm of = new OptionForm();
            of.setText(o.getText());
            of.setCorrect(o.isCorrect());
            form.options.add(of);
        }
        form.padOptions();
        return form;
    }

    /** Дополняет форму пустыми строками для ввода вариантов. */
    public void padOptions() {
        while (options.size() < FORM_ROWS) {
            options.add(new OptionForm());
        }
    }

    /** Заполненные варианты (пустые строки формы игнорируются). */
    public List<OptionForm> filledOptions() {
        return options.stream().filter(o -> o.getText() != null && !o.getText().isBlank()).toList();
    }

    /** Проверка правил вопроса; пустой список — вопрос корректен. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (text == null || text.isBlank()) {
            errors.add("Введите текст вопроса");
        } else if (text.length() > 1000) {
            errors.add("Текст вопроса — не более 1000 символов");
        }
        if (type == null) {
            errors.add("Выберите тип вопроса");
        }
        List<OptionForm> filled = filledOptions();
        if (filled.size() < 2 || filled.size() > MAX_OPTIONS) {
            errors.add("Нужно от 2 до " + MAX_OPTIONS + " вариантов ответа");
        }
        if (filled.stream().anyMatch(o -> o.getText().length() > 500)) {
            errors.add("Вариант ответа — не более 500 символов");
        }
        long correct = filled.stream().filter(OptionForm::isCorrect).count();
        if (type == QuestionType.SINGLE && correct != 1) {
            errors.add("В вопросе с одним ответом должен быть ровно один правильный вариант");
        }
        if (type == QuestionType.MULTIPLE && correct < 1) {
            errors.add("Отметьте хотя бы один правильный вариант");
        }
        return errors;
    }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public QuestionType getType() { return type; }
    public void setType(QuestionType type) { this.type = type; }
    public List<OptionForm> getOptions() { return options; }
    public void setOptions(List<OptionForm> options) { this.options = options; }

    public static class OptionForm {
        private String text;
        private boolean correct;

        public static OptionForm of(String text, boolean correct) {
            OptionForm o = new OptionForm();
            o.text = text;
            o.correct = correct;
            return o;
        }

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public boolean isCorrect() { return correct; }
        public void setCorrect(boolean correct) { this.correct = correct; }
    }
}
