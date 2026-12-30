package com.example.training.user;

public enum Role {
    EMPLOYEE("Сотрудник"),
    MANAGER("Менеджер обучения"),
    ADMIN("Администратор");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
