package com.example.training.course;

public enum CourseStatus {
    DRAFT("Черновик", "badge-gray"),
    PUBLISHED("Опубликован", "badge-green"),
    ARCHIVED("В архиве", "badge-amber");

    private final String title;
    private final String badge;

    CourseStatus(String title, String badge) {
        this.title = title;
        this.badge = badge;
    }

    public String getTitle() { return title; }
    public String getBadge() { return badge; }
}
