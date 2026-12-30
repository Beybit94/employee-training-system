package com.example.training.user;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

    @NotBlank(message = "Укажите ФИО")
    @Size(max = 200, message = "Не более 200 символов")
    private String fullName;

    @NotBlank(message = "Укажите e-mail")
    @Email(message = "Некорректный e-mail")
    @Size(max = 254)
    private String email;

    @NotBlank(message = "Укажите подразделение")
    @Size(max = 100, message = "Не более 100 символов")
    private String department;

    @Size(max = 100, message = "Не более 100 символов")
    private String position;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 72, message = "Пароль должен быть от 8 до 72 символов")
    private String password;

    private String confirmPassword;

    @AssertTrue(message = "Пароли не совпадают")
    public boolean isPasswordConfirmed() {
        return password == null || password.equals(confirmPassword);
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
