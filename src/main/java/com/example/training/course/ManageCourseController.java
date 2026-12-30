package com.example.training.course;

import com.example.training.user.AppUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manage/courses")
public class ManageCourseController {

    private final CourseService courseService;
    private final CoursePageModel coursePageModel;

    public ManageCourseController(CourseService courseService, CoursePageModel coursePageModel) {
        this.courseService = courseService;
        this.coursePageModel = coursePageModel;
    }

    @GetMapping
    public String list(@RequestParam(required = false) CourseStatus status, Model model) {
        model.addAttribute("courses", courseService.list(status));
        model.addAttribute("lessonCounts", courseService.lessonCounts());
        model.addAttribute("status", status);
        model.addAttribute("statuses", CourseStatus.values());
        return "manage/courses/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CourseForm());
        return "manage/courses/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") CourseForm form, BindingResult binding,
                         @AuthenticationPrincipal AppUserPrincipal me, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "manage/courses/form";
        }
        Course course = courseService.create(form, me.getId());
        redirect.addFlashAttribute("success", "Курс создан. Добавьте уроки и тест, затем опубликуйте его.");
        return "redirect:/manage/courses/" + course.getId();
    }

    @GetMapping("/{id}")
    public String show(@PathVariable Long id, Model model) {
        coursePageModel.fill(courseService.get(id), model);
        return "manage/courses/show";
    }

    @GetMapping("/{id}/preview")
    public String preview(@PathVariable Long id, Model model) {
        model.addAttribute("course", courseService.get(id));
        return "manage/courses/preview";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Course course = courseService.editableDraft(id);
        model.addAttribute("course", course);
        model.addAttribute("form", CourseForm.of(course));
        return "manage/courses/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CourseForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("course", courseService.get(id));
            return "manage/courses/form";
        }
        courseService.update(id, form);
        redirect.addFlashAttribute("success", "Изменения сохранены");
        return "redirect:/manage/courses/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        courseService.delete(id);
        redirect.addFlashAttribute("success", "Черновик курса удалён");
        return "redirect:/manage/courses";
    }

    @PostMapping("/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirect) {
        courseService.publish(id);
        redirect.addFlashAttribute("success", "Курс опубликован и доступен для назначения");
        return "redirect:/manage/courses/" + id;
    }

    @PostMapping("/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes redirect) {
        courseService.archive(id);
        redirect.addFlashAttribute("success", "Курс перенесён в архив");
        return "redirect:/manage/courses/" + id;
    }

    @PostMapping("/{id}/draft")
    public String toDraft(@PathVariable Long id, RedirectAttributes redirect) {
        courseService.returnToDraft(id);
        redirect.addFlashAttribute("success", "Курс возвращён в черновики");
        return "redirect:/manage/courses/" + id;
    }

    // ---- Уроки ----

    @GetMapping("/{id}/lessons/new")
    public String newLesson(@PathVariable Long id, Model model) {
        model.addAttribute("course", courseService.editableDraft(id));
        model.addAttribute("form", new LessonForm());
        return "manage/courses/lesson-form";
    }

    @PostMapping("/{id}/lessons/new")
    public String createLesson(@PathVariable Long id, @Valid @ModelAttribute("form") LessonForm form,
                               BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("course", courseService.get(id));
            return "manage/courses/lesson-form";
        }
        courseService.addLesson(id, form);
        redirect.addFlashAttribute("success", "Урок добавлен");
        return "redirect:/manage/courses/" + id;
    }

    @GetMapping("/{id}/lessons/{lessonId}/edit")
    public String editLesson(@PathVariable Long id, @PathVariable Long lessonId, Model model) {
        model.addAttribute("course", courseService.editableDraft(id));
        model.addAttribute("lesson", courseService.getLesson(id, lessonId));
        model.addAttribute("form", LessonForm.of(courseService.getLesson(id, lessonId)));
        return "manage/courses/lesson-form";
    }

    @PostMapping("/{id}/lessons/{lessonId}/edit")
    public String updateLesson(@PathVariable Long id, @PathVariable Long lessonId,
                               @Valid @ModelAttribute("form") LessonForm form, BindingResult binding,
                               Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("course", courseService.get(id));
            model.addAttribute("lesson", courseService.getLesson(id, lessonId));
            return "manage/courses/lesson-form";
        }
        courseService.updateLesson(id, lessonId, form);
        redirect.addFlashAttribute("success", "Урок сохранён");
        return "redirect:/manage/courses/" + id;
    }

    @PostMapping("/{id}/lessons/{lessonId}/delete")
    public String deleteLesson(@PathVariable Long id, @PathVariable Long lessonId, RedirectAttributes redirect) {
        courseService.deleteLesson(id, lessonId);
        redirect.addFlashAttribute("success", "Урок удалён");
        return "redirect:/manage/courses/" + id;
    }

    @PostMapping("/{id}/lessons/{lessonId}/move")
    public String moveLesson(@PathVariable Long id, @PathVariable Long lessonId, @RequestParam int delta) {
        courseService.moveLesson(id, lessonId, delta);
        return "redirect:/manage/courses/" + id;
    }
}
