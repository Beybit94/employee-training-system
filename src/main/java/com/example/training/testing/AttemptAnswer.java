package com.example.training.testing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Выбранный сотрудником вариант ответа в попытке. */
@Entity
@Table(name = "attempt_answers")
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id")
    private Attempt attempt;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "option_id", nullable = false)
    private Long optionId;

    protected AttemptAnswer() {
    }

    AttemptAnswer(Attempt attempt, Long questionId, Long optionId) {
        this.attempt = attempt;
        this.questionId = questionId;
        this.optionId = optionId;
    }

    public Long getQuestionId() { return questionId; }
    public Long getOptionId() { return optionId; }
}
