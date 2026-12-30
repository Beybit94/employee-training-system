package com.example.training.assignment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "lesson_progress")
public class LessonProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "lesson_id", nullable = false)
    private Long lessonId;

    @Column(name = "completed_at", nullable = false)
    private LocalDateTime completedAt;

    protected LessonProgress() {
    }

    public LessonProgress(Long assignmentId, Long lessonId) {
        this.assignmentId = assignmentId;
        this.lessonId = lessonId;
        this.completedAt = LocalDateTime.now();
    }

    public Long getAssignmentId() { return assignmentId; }
    public Long getLessonId() { return lessonId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
