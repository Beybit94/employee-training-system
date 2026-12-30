package com.example.training;

import com.example.training.user.AppUserPrincipal;
import com.example.training.user.Role;
import com.example.training.user.User;
import com.example.training.user.UserService;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@Component
public class TestUsers {

    private final UserService userService;
    private int seq;

    public TestUsers(UserService userService) {
        this.userService = userService;
    }

    public User create(Role role, String department) {
        seq++;
        return userService.create("user" + seq + "-" + System.nanoTime() + "@test.local", "Password1",
                role.name() + " " + seq, department, "Специалист", role);
    }

    public User employee(String department) {
        return create(Role.EMPLOYEE, department);
    }

    public User employee() {
        return employee("Продажи");
    }

    public User manager() {
        return create(Role.MANAGER, "HR");
    }

    public User admin() {
        return create(Role.ADMIN, "ИТ");
    }

    public static RequestPostProcessor as(User user) {
        return SecurityMockMvcRequestPostProcessors.user(new AppUserPrincipal(user));
    }
}
