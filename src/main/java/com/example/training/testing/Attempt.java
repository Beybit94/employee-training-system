package com.example.training.testing;

import com.example.training.assignment.Assignment;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "attempts")
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id")
    private Assignment assignment;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "total_count", nullable = false)
    private int totalCount;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false)
    private boolean passed;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AttemptAnswer> answers = new ArrayList<>();

    protected Attempt() {
    }

    public Attempt(Assignment assignment, int attemptNumber, Grader.Result result, boolean passed) {
        this.assignment = assignment;
        this.attemptNumber = attemptNumber;
        this.submittedAt = LocalDateTime.now();
        this.correctCount = result.correctCount();
        this.totalCount = result.totalCount();
        this.score = result.score();
        this.passed = passed;
    }

    public void addAnswer(Long questionId, Long optionId) {
        answers.add(new AttemptAnswer(this, questionId, optionId));
    }

    public Set<Long> selectedOptionIds() {
        Set<Long> ids = new HashSet<>();
        answers.forEach(a -> ids.add(a.getOptionId()));
        return ids;
    }

    public Long getId() { return id; }
    public Assignment getAssignment() { return assignment; }
    public int getAttemptNumber() { return attemptNumber; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public int getCorrectCount() { return correctCount; }
    public int getTotalCount() { return totalCount; }
    public int getScore() { return score; }
    public boolean isPassed() { return passed; }
    public List<AttemptAnswer> getAnswers() { return answers; }
}
