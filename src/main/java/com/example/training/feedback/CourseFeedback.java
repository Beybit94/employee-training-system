package com.example.training.feedback;

import com.example.training.assignment.Assignment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Отзыв сотрудника о курсе: один на назначение. */
@Entity
@Table(name = "course_feedback")
public class CourseFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", unique = true)
    private Assignment assignment;

    @Column(nullable = false)
    private int rating;

    private String comment;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected CourseFeedback() {
    }

    public CourseFeedback(Assignment assignment, int rating, String comment) {
        this.assignment = assignment;
        this.createdAt = LocalDateTime.now();
        update(rating, comment);
    }

    public void update(int rating, String comment) {
        this.rating = rating;
        this.comment = comment == null || comment.isBlank() ? null : comment.trim();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Assignment getAssignment() { return assignment; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
