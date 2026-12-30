package com.example.training.user;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.IntegrationTest;
import com.example.training.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AuthAndAccessTest {

    @Autowired MockMvc mvc;
    @Autowired TestUsers testUsers;
    @Autowired UserRepository users;
    @Autowired UserService userService;

    @Test
    void registrationCreatesActiveEmployee() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Пётр Петров")
                        .param("email", "Petr@Company.local")
                        .param("department", "Продажи")
                        .param("position", "Менеджер")
                        .param("password", "Secret123")
                        .param("confirmPassword", "Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        User user = users.findByEmail("petr@company.local").orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.EMPLOYEE);
        assertThat(user.isActive()).isTrue();
        assertThat(user.getPasswordHash()).doesNotContain("Secret123");
    }

    @Test
    void registrationRejectsDuplicateEmailAndInvalidFields() throws Exception {
        testUsers.employee();
        userService.create("taken@company.local", "Password1", "Занят", "ИТ", null, Role.EMPLOYEE);

        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Кто-то")
                        .param("email", "TAKEN@company.local")
                        .param("department", "ИТ")
                        .param("password", "Secret123")
                        .param("confirmPassword", "Secret123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "email"));

        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "")
                        .param("email", "bad")
                        .param("department", "ИТ")
                        .param("password", "short")
                        .param("confirmPassword", "other"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "fullName", "email", "password", "passwordConfirmed"));
    }

    @Test
    void loginWorksAndBlockedUserCannotLogin() throws Exception {
        userService.create("ok@company.local", "Password1", "Активный", "ИТ", null, Role.EMPLOYEE);
        User blocked = userService.create("blocked@company.local", "Password1", "Заблокированный", "ИТ", null, Role.EMPLOYEE);
        blocked.setActive(false);

        mvc.perform(formLogin("/login").userParameter("email").user("OK@company.local").password("Password1"))
                .andExpect(authenticated());
        mvc.perform(formLogin("/login").userParameter("email").user("ok@company.local").password("wrong"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/login").userParameter("email").user("blocked@company.local").password("Password1"))
                .andExpect(unauthenticated());
    }

    @Test
    void accessIsRestrictedByRole() throws Exception {
        User employee = testUsers.employee();
        User manager = testUsers.manager();
        User admin = testUsers.admin();

        mvc.perform(get("/")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/").with(as(employee))).andExpect(status().isOk());
        mvc.perform(get("/admin/users").with(as(employee))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").with(as(manager))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").with(as(admin))).andExpect(status().isOk());
    }

    @Test
    void adminCanChangeRoleAndBlockButNotHimself() {
        User admin = testUsers.admin();
        User employee = testUsers.employee();

        userService.changeRole(admin.getId(), employee.getId(), Role.MANAGER);
        userService.setActive(admin.getId(), employee.getId(), false);
        assertThat(employee.getRole()).isEqualTo(Role.MANAGER);
        assertThat(employee.isActive()).isFalse();

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> userService.setActive(admin.getId(), admin.getId(), false))
                .hasMessageContaining("Нельзя");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> userService.changeRole(admin.getId(), admin.getId(), Role.EMPLOYEE))
                .hasMessageContaining("Нельзя");
    }

    @Test
    void bootstrapAdminExists() {
        assertThat(users.findByEmail("admin@company.local")).isPresent()
                .get().extracting(User::getRole).isEqualTo(Role.ADMIN);
    }
}
