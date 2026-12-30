package com.example.training.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CourseForm {

    @NotBlank(message = "Укажите название")
    @Size(max = 200, message = "Не более 200 символов")
    private String title;

    @NotBlank(message = "Добавьте описание")
    @Size(max = 4000, message = "Не более 4000 символов")
    private String description;

    public static CourseForm of(Course course) {
        CourseForm form = new CourseForm();
        form.title = course.getTitle();
        form.description = course.getDescription();
        return form;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
