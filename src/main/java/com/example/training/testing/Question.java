package com.example.training.testing;

import com.example.training.course.Course;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionType type;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<AnswerOption> options = new ArrayList<>();

    protected Question() {
    }

    public Question(Course course, int position, String text, QuestionType type) {
        this.course = course;
        this.position = position;
        this.text = text.trim();
        this.type = type;
    }

    public void update(String text, QuestionType type) {
        this.text = text.trim();
        this.type = type;
    }

    public void replaceOptions(List<QuestionForm.OptionForm> forms) {
        options.clear();
        int pos = 1;
        for (QuestionForm.OptionForm o : forms) {
            options.add(new AnswerOption(this, pos++, o.getText().trim(), o.isCorrect()));
        }
    }

    public Set<Long> correctOptionIds() {
        return options.stream().filter(AnswerOption::isCorrect).map(AnswerOption::getId).collect(Collectors.toSet());
    }

    void setPosition(int position) { this.position = position; }

    public Long getId() { return id; }
    public Course getCourse() { return course; }
    public int getPosition() { return position; }
    public String getText() { return text; }
    public QuestionType getType() { return type; }
    public List<AnswerOption> getOptions() { return options; }
}
