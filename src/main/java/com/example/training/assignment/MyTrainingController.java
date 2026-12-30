package com.example.training.assignment;

import com.example.training.common.NotFoundException;
import com.example.training.course.Lesson;
import com.example.training.user.AppUserPrincipal;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/my")
public class MyTrainingController {

    private final AssignmentService assignmentService;
    private final AssignmentPageModel pageModel;

    public MyTrainingController(AssignmentService assignmentService, AssignmentPageModel pageModel) {
        this.assignmentService = assignmentService;
        this.pageModel = pageModel;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserPrincipal me, Model model) {
        List<Assignment> list = assignmentService.forEmployee(me.getId());
        model.addAttribute("assignments", list);
        model.addAttribute("progress", assignmentService.progressOf(list));
        return "my/list";
    }

    @GetMapping("/assignments/{id}")
    public String show(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me, Model model) {
        Assignment a = assignmentService.open(id, me.getId());
        pageModel.fillEmployee(a, model);
        return "my/assignment";
    }

    @GetMapping("/assignments/{id}/lessons/{lessonId}")
    public String lesson(@PathVariable Long id, @PathVariable Long lessonId,
                         @AuthenticationPrincipal AppUserPrincipal me, Model model) {
        Assignment a = assignmentService.open(id, me.getId());
        List<Lesson> lessons = a.getCourse().getLessons();
        int index = -1;
        for (int i = 0; i < lessons.size(); i++) {
            if (lessons.get(i).getId().equals(lessonId)) {
                index = i;
            }
        }
        if (index < 0) {
            throw new NotFoundException("Урок не найден");
        }
        model.addAttribute("a", a);
        model.addAttribute("lesson", lessons.get(index));
        model.addAttribute("prev", index > 0 ? lessons.get(index - 1) : null);
        model.addAttribute("next", index < lessons.size() - 1 ? lessons.get(index + 1) : null);
        model.addAttribute("studied", assignmentService.studiedLessonIds(id).contains(lessonId));
        return "my/lesson";
    }

    @PostMapping("/assignments/{id}/lessons/{lessonId}/done")
    public String markStudied(@PathVariable Long id, @PathVariable Long lessonId,
                              @AuthenticationPrincipal AppUserPrincipal me) {
        assignmentService.markLessonStudied(id, lessonId, me.getId());
        Assignment a = assignmentService.getOwn(id, me.getId());
        List<Lesson> lessons = a.getCourse().getLessons();
        for (int i = 0; i < lessons.size() - 1; i++) {
            if (lessons.get(i).getId().equals(lessonId)) {
                return "redirect:/my/assignments/" + id + "/lessons/" + lessons.get(i + 1).getId();
            }
        }
        return "redirect:/my/assignments/" + id;
    }
}
