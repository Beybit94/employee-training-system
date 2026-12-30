package com.example.training.feedback;

import com.example.training.user.AppUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/my/assignments/{id}/feedback")
    public String leave(@PathVariable Long id, @RequestParam(defaultValue = "0") int rating,
                        @RequestParam(required = false) String comment,
                        @AuthenticationPrincipal AppUserPrincipal me, RedirectAttributes redirect) {
        feedbackService.leave(id, me.getId(), rating, comment);
        redirect.addFlashAttribute("success", "Спасибо за отзыв!");
        return "redirect:/my/assignments/" + id;
    }

    @PostMapping("/manage/assignments/{id}/comment")
    public String comment(@PathVariable Long id, @RequestParam(required = false) String comment,
                          RedirectAttributes redirect) {
        feedbackService.managerComment(id, comment);
        redirect.addFlashAttribute("success", "Комментарий сохранён — сотрудник увидит его на странице курса");
        return "redirect:/manage/assignments/" + id;
    }
}
