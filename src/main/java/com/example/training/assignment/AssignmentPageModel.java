package com.example.training.assignment;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/** Модель страницы назначения (у менеджера и у сотрудника); расширяется тестами и обратной связью. */
@Component
public class AssignmentPageModel {

    private final AssignmentService assignmentService;

    public AssignmentPageModel(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    public void fillManager(Assignment assignment, Model model) {
        fillCommon(assignment, model);
    }

    public void fillEmployee(Assignment assignment, Model model) {
        fillCommon(assignment, model);
    }

    private void fillCommon(Assignment assignment, Model model) {
        model.addAttribute("a", assignment);
        model.addAttribute("progress", assignmentService.progressOf(assignment));
        model.addAttribute("studied", assignmentService.studiedLessonIds(assignment.getId()));
    }
}
