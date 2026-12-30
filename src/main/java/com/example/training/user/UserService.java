package com.example.training.user;

import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isEmailTaken(String email) {
        return users.existsByEmail(User.normalizeEmail(email));
    }

    /** Самостоятельная регистрация: всегда роль EMPLOYEE. */
    public User register(RegistrationForm form) {
        return create(form.getEmail(), form.getPassword(), form.getFullName(),
                form.getDepartment(), form.getPosition(), Role.EMPLOYEE);
    }

    public User create(String email, String rawPassword, String fullName, String department, String position, Role role) {
        if (isEmailTaken(email)) {
            throw new BusinessException("Пользователь с таким e-mail уже зарегистрирован");
        }
        return users.save(new User(email, passwordEncoder.encode(rawPassword), fullName, department, position, role));
    }

    @Transactional(readOnly = true)
    public User get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    @Transactional(readOnly = true)
    public List<User> search(String query) {
        return users.search(query == null || query.isBlank() ? null : query.trim());
    }

    @Transactional(readOnly = true)
    public List<String> departments() {
        return users.findDepartments();
    }

    @Transactional(readOnly = true)
    public List<User> activeEmployees() {
        return users.findByRoleAndActiveTrueOrderByFullName(Role.EMPLOYEE);
    }

    public void changeRole(Long actorId, Long userId, Role role) {
        User user = get(userId);
        if (user.getId().equals(actorId) && role != Role.ADMIN) {
            throw new BusinessException("Нельзя понизить собственную роль");
        }
        user.setRole(role);
    }

    public void setActive(Long actorId, Long userId, boolean active) {
        User user = get(userId);
        if (user.getId().equals(actorId) && !active) {
            throw new BusinessException("Нельзя заблокировать собственную учётную запись");
        }
        user.setActive(active);
    }
}
