package com.example.training.testing;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Чистая функция оценки теста. Вопрос засчитывается, только если множество выбранных вариантов
 * (из вариантов этого вопроса) точно совпадает с множеством правильных.
 */
public final class Grader {

    private Grader() {
    }

    public record QuestionKey(Long id, Set<Long> optionIds, Set<Long> correctIds) {
    }

    public record Result(int correctCount, int totalCount, int score, Map<Long, Boolean> perQuestion) {
    }

    public static <Q> Result grade(Collection<Q> questions, Function<Q, QuestionKey> key, Map<Long, Set<Long>> selected) {
        Map<Long, Boolean> perQuestion = new LinkedHashMap<>();
        int correct = 0;
        for (Q q : questions) {
            QuestionKey k = key.apply(q);
            Set<Long> chosen = new HashSet<>(selected.getOrDefault(k.id(), Set.of()));
            chosen.retainAll(k.optionIds());
            boolean ok = !k.correctIds().isEmpty() && chosen.equals(k.correctIds());
            perQuestion.put(k.id(), ok);
            if (ok) {
                correct++;
            }
        }
        int total = questions.size();
        int score = total == 0 ? 0 : (int) Math.round(100.0 * correct / total);
        return new Result(correct, total, score, perQuestion);
    }
}
