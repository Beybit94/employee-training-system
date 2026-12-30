package com.example.training.course;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "lessons")
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String content;

    @Column(name = "link_url")
    private String linkUrl;

    protected Lesson() {
    }

    Lesson(Course course, int position, String title, String content, String linkUrl) {
        this.course = course;
        this.position = position;
        update(title, content, linkUrl);
    }

    void update(String title, String content, String linkUrl) {
        this.title = title.trim();
        this.content = content.trim();
        this.linkUrl = linkUrl == null || linkUrl.isBlank() ? null : linkUrl.trim();
    }

    void setPosition(int position) { this.position = position; }

    public Long getId() { return id; }
    public Course getCourse() { return course; }
    public int getPosition() { return position; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getLinkUrl() { return linkUrl; }
}
