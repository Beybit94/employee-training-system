package com.example.training.user;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult binding,
                           RedirectAttributes redirect) {
        if (!binding.hasFieldErrors("email") && userService.isEmailTaken(form.getEmail())) {
            binding.rejectValue("email", "taken", "Пользователь с таким e-mail уже зарегистрирован");
        }
        if (binding.hasErrors()) {
            return "register";
        }
        userService.register(form);
        redirect.addFlashAttribute("success", "Регистрация прошла успешно. Войдите, используя e-mail и пароль.");
        return "redirect:/login";
    }
}
