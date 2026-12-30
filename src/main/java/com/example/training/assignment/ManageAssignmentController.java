package com.example.training.assignment;

import com.example.training.course.CourseService;
import com.example.training.testing.AttemptService;
import com.example.training.user.AppUserPrincipal;
import com.example.training.user.UserService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/manage/assignments")
public class ManageAssignmentController {

    private final AssignmentService assignmentService;
    private final CourseService courseService;
    private final UserService userService;
    private final AssignmentPageModel pageModel;
    private final AttemptService attemptService;

    public ManageAssignmentController(AssignmentService assignmentService, CourseService courseService,
                                      UserService userService, AssignmentPageModel pageModel,
                                      AttemptService attemptService) {
        this.assignmentService = assignmentService;
        this.courseService = courseService;
        this.userService = userService;
        this.pageModel = pageModel;
        this.attemptService = attemptService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long courseId,
                       @RequestParam(required = false) AssignmentStatus status,
                       @RequestParam(required = false) String department,
                       @RequestParam(defaultValue = "false") boolean overdue,
                       Model model) {
        List<Assignment> list = assignmentService.search(courseId, status, department, overdue);
        model.addAttribute("assignments", list);
        model.addAttribute("progress", assignmentService.progressOf(list));
        model.addAttribute("courses", courseService.list(null));
        model.addAttribute("departments", userService.departments());
        model.addAttribute("statuses", AssignmentStatus.values());
        model.addAttribute("courseId", courseId);
        model.addAttribute("status", status);
        model.addAttribute("department", department);
        model.addAttribute("overdue", overdue);
        return "manage/assignments/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long courseId, Model model) {
        AssignForm form = new AssignForm();
        form.setCourseId(courseId);
        model.addAttribute("form", form);
        fillFormModel(model);
        return "manage/assignments/form";
    }

    @PostMapping("/new")
    public String assign(@Valid @ModelAttribute("form") AssignForm form, BindingResult binding,
                         @AuthenticationPrincipal AppUserPrincipal me, Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors() && !form.hasTargets()) {
            binding.reject("targets", "Выберите сотрудников или подразделение");
        }
        if (!binding.hasFieldErrors("dueDate") && form.getDueDate() != null && form.getDueDate().isBefore(LocalDate.now())) {
            binding.rejectValue("dueDate", "past", "Срок не может быть раньше сегодняшнего дня");
        }
        if (binding.hasErrors()) {
            fillFormModel(model);
            return "manage/assignments/form";
        }
        AssignResult result = assignmentService.assign(form, me.getId());
        redirect.addFlashAttribute("success", result.message());
        return "redirect:/manage/assignments?courseId=" + form.getCourseId();
    }

    @GetMapping("/{id}")
    public String show(@PathVariable Long id, Model model) {
        pageModel.fillManager(assignmentService.get(id), model);
        return "manage/assignments/show";
    }

    @PostMapping("/{id}/due")
    public String changeDue(@PathVariable Long id,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                            RedirectAttributes redirect) {
        assignmentService.changeDueDate(id, dueDate);
        redirect.addFlashAttribute("success", "Срок изменён");
        return "redirect:/manage/assignments/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        assignmentService.cancel(id);
        redirect.addFlashAttribute("success", "Назначение отменено");
        return "redirect:/manage/assignments/" + id;
    }

    @PostMapping("/{id}/extra-attempt")
    public String extraAttempt(@PathVariable Long id, RedirectAttributes redirect) {
        attemptService.grantExtraAttempt(id);
        redirect.addFlashAttribute("success", "Выдана дополнительная попытка, назначение возвращено в работу");
        return "redirect:/manage/assignments/" + id;
    }

    private void fillFormModel(Model model) {
        model.addAttribute("courses", courseService.published());
        model.addAttribute("employees", userService.activeEmployees());
        model.addAttribute("departments", userService.departments());
        model.addAttribute("today", LocalDate.now());
    }
}
