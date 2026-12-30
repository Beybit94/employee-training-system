package com.example.training.web;

import com.example.training.report.ReportService;
import com.example.training.user.AppUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ReportService reportService;

    public HomeController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal AppUserPrincipal me, Model model) {
        model.addAttribute("me", me);
        model.addAttribute("mySummary", reportService.employeeSummary(me.getId()));
        if (me.isManager()) {
            model.addAttribute("summary", reportService.summary(null));
        }
        return "home";
    }
}
