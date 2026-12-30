package com.example.training.testing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GraderTest {

    private static final List<Grader.QuestionKey> QUESTIONS = List.of(
            new Grader.QuestionKey(1L, Set.of(11L, 12L, 13L), Set.of(11L)),
            new Grader.QuestionKey(2L, Set.of(21L, 22L, 23L), Set.of(21L, 22L)),
            new Grader.QuestionKey(3L, Set.of(31L, 32L), Set.of(32L)));

    private static Grader.Result grade(Map<Long, Set<Long>> selected) {
        return Grader.grade(QUESTIONS, q -> q, selected);
    }

    @Test
    void exactMatchIsRequired() {
        Grader.Result r = grade(Map.of(1L, Set.of(11L), 2L, Set.of(21L), 3L, Set.of(31L, 32L)));
        assertThat(r.perQuestion()).containsEntry(1L, true).containsEntry(2L, false).containsEntry(3L, false);
        assertThat(r.correctCount()).isEqualTo(1);
    }

    @Test
    void scoreIsRoundedPercentage() {
        Grader.Result r = grade(Map.of(1L, Set.of(11L), 2L, Set.of(21L, 22L)));
        assertThat(r.correctCount()).isEqualTo(2);
        assertThat(r.score()).isEqualTo(67);
        assertThat(grade(Map.of()).score()).isZero();
        assertThat(grade(Map.of(1L, Set.of(11L), 2L, Set.of(22L, 21L), 3L, Set.of(32L))).score()).isEqualTo(100);
    }

    @Test
    void foreignOptionIdsAreIgnored() {
        Grader.Result r = grade(Map.of(1L, Set.of(11L, 999L)));
        assertThat(r.perQuestion().get(1L)).isTrue();
    }
}
