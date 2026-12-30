package com.example.training.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("users", userService.search(q));
        model.addAttribute("q", q);
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             @AuthenticationPrincipal AppUserPrincipal me, RedirectAttributes redirect) {
        userService.changeRole(me.getId(), id, role);
        redirect.addFlashAttribute("success", "Роль изменена. Изменение вступит в силу при следующем входе пользователя.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active,
                            @AuthenticationPrincipal AppUserPrincipal me, RedirectAttributes redirect) {
        userService.setActive(me.getId(), id, active);
        redirect.addFlashAttribute("success", active ? "Пользователь разблокирован" : "Пользователь заблокирован");
        return "redirect:/admin/users";
    }
}
