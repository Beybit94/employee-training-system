package com.example.training.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class LessonForm {

    @NotBlank(message = "Укажите заголовок")
    @Size(max = 200, message = "Не более 200 символов")
    private String title;

    @NotBlank(message = "Добавьте текст материала")
    @Size(max = 50000, message = "Слишком длинный текст")
    private String content;

    @Size(max = 1000, message = "Слишком длинная ссылка")
    @Pattern(regexp = "^$|^https?://\\S+$", message = "Ссылка должна начинаться с http:// или https://")
    private String linkUrl;

    public static LessonForm of(Lesson lesson) {
        LessonForm form = new LessonForm();
        form.title = lesson.getTitle();
        form.content = lesson.getContent();
        form.linkUrl = lesson.getLinkUrl();
        return form;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
}
