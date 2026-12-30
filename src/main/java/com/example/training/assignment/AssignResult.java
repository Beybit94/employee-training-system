package com.example.training.assignment;

import java.util.List;

/** Итог массового назначения: сколько создано и кто пропущен как уже проходящий курс. */
public record AssignResult(int created, List<String> skipped) {

    public String message() {
        StringBuilder sb = new StringBuilder("Создано назначений: ").append(created);
        if (!skipped.isEmpty()) {
            sb.append(". Пропущены (курс уже назначен): ").append(String.join(", ", skipped));
        }
        return sb.toString();
    }
}
