package com.example.training.assignment;

public enum AssignmentStatus {
    ASSIGNED("Назначено", "badge-blue"),
    IN_PROGRESS("В процессе", "badge-primary"),
    COMPLETED("Пройдено", "badge-green"),
    FAILED("Не пройдено", "badge-red"),
    CANCELLED("Отменено", "badge-gray");

    private final String title;
    private final String badge;

    AssignmentStatus(String title, String badge) {
        this.title = title;
        this.badge = badge;
    }

    public String getTitle() { return title; }
    public String getBadge() { return badge; }

    /** Назначение ещё проходится: можно изучать материалы и сдавать тест. */
    public boolean isActive() {
        return this == ASSIGNED || this == IN_PROGRESS;
    }

    public boolean isFinished() {
        return this == COMPLETED || this == FAILED;
    }
}
