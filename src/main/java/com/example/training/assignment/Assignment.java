package com.example.training.assignment;

import com.example.training.course.Course;
import com.example.training.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "assignments")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private User employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id")
    private User assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentStatus status = AssignmentStatus.ASSIGNED;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "extra_attempts", nullable = false)
    private int extraAttempts;

    @Column(name = "best_score")
    private Integer bestScore;

    @Column(name = "manager_comment")
    private String managerComment;

    @Column(name = "manager_comment_at")
    private LocalDateTime managerCommentAt;

    protected Assignment() {
    }

    public Assignment(Course course, User employee, User assignedBy, LocalDate dueDate) {
        this.course = course;
        this.employee = employee;
        this.assignedBy = assignedBy;
        this.dueDate = dueDate;
        this.assignedAt = LocalDateTime.now();
    }

    /** Просрочено: срок прошёл, а обучение не завершено. */
    public boolean isOverdue() {
        return status.isActive() && dueDate.isBefore(LocalDate.now());
    }

    public void start() {
        if (status == AssignmentStatus.ASSIGNED) {
            status = AssignmentStatus.IN_PROGRESS;
            startedAt = LocalDateTime.now();
        }
    }

    public void complete() {
        status = AssignmentStatus.COMPLETED;
        completedAt = LocalDateTime.now();
    }

    public void fail() {
        status = AssignmentStatus.FAILED;
        completedAt = LocalDateTime.now();
    }

    /** Возврат в работу (например, после выдачи дополнительной попытки). */
    public void reopen() {
        status = AssignmentStatus.IN_PROGRESS;
        completedAt = null;
    }

    /** Учитывает результат попытки в лучшем балле. */
    public void recordScore(int score) {
        if (bestScore == null || score > bestScore) {
            bestScore = score;
        }
    }

    public void grantExtraAttempt() {
        extraAttempts++;
        reopen();
    }

    public int getAttemptsAllowed() {
        return course.getMaxAttempts() + extraAttempts;
    }

    public void setManagerComment(String comment) {
        this.managerComment = comment == null || comment.isBlank() ? null : comment.trim();
        this.managerCommentAt = this.managerComment == null ? null : LocalDateTime.now();
    }

    public void cancel() {
        status = AssignmentStatus.CANCELLED;
        cancelledAt = LocalDateTime.now();
    }

    public void changeDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Long getId() { return id; }
    public Course getCourse() { return course; }
    public User getEmployee() { return employee; }
    public User getAssignedBy() { return assignedBy; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDate getDueDate() { return dueDate; }
    public AssignmentStatus getStatus() { return status; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public int getExtraAttempts() { return extraAttempts; }
    public Integer getBestScore() { return bestScore; }
    public String getManagerComment() { return managerComment; }
    public LocalDateTime getManagerCommentAt() { return managerCommentAt; }
}
