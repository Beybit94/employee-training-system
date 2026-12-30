package com.example.training.testing;

public enum QuestionType {
    SINGLE("Один правильный ответ"),
    MULTIPLE("Несколько правильных ответов");

    private final String title;

    QuestionType(String title) {
        this.title = title;
    }

    public String getTitle() { return title; }
}
