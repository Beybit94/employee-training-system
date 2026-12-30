package com.example.training.course;

import com.example.training.user.User;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CourseStatus status = CourseStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "passing_score", nullable = false)
    private int passingScore = 70;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 3;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<Lesson> lessons = new ArrayList<>();

    protected Course() {
    }

    public Course(String title, String description, User author) {
        this.title = title.trim();
        this.description = description.trim();
        this.author = author;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public boolean isDraft() {
        return status == CourseStatus.DRAFT;
    }

    public void update(String title, String description) {
        this.title = title.trim();
        this.description = description.trim();
        touch();
    }

    public void updateTestSettings(int passingScore, int maxAttempts) {
        this.passingScore = passingScore;
        this.maxAttempts = maxAttempts;
        touch();
    }

    public Lesson addLesson(String title, String content, String linkUrl) {
        Lesson lesson = new Lesson(this, lessons.size() + 1, title, content, linkUrl);
        lessons.add(lesson);
        touch();
        return lesson;
    }

    public void removeLesson(Lesson lesson) {
        lessons.remove(lesson);
        renumberLessons();
        touch();
    }

    /** Меняет урок местами с соседом; delta = -1 (вверх) или +1 (вниз). */
    public void moveLesson(Lesson lesson, int delta) {
        int index = lessons.indexOf(lesson);
        int target = index + delta;
        if (index < 0 || target < 0 || target >= lessons.size()) {
            return;
        }
        lessons.remove(index);
        lessons.add(target, lesson);
        renumberLessons();
        touch();
    }

    private void renumberLessons() {
        for (int i = 0; i < lessons.size(); i++) {
            lessons.get(i).setPosition(i + 1);
        }
    }

    void setStatus(CourseStatus status) {
        this.status = status;
        touch();
    }

    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public CourseStatus getStatus() { return status; }
    public User getAuthor() { return author; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<Lesson> getLessons() { return lessons; }
    public int getPassingScore() { return passingScore; }
    public int getMaxAttempts() { return maxAttempts; }
}
