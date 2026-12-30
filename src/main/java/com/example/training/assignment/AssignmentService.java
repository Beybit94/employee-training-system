package com.example.training.assignment;

import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import com.example.training.course.Course;
import com.example.training.course.CourseService;
import com.example.training.course.CourseStatus;
import com.example.training.course.Lesson;
import com.example.training.user.Role;
import com.example.training.user.User;
import com.example.training.user.UserRepository;
import com.example.training.user.UserService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AssignmentService {

    private final AssignmentRepository assignments;
    private final LessonProgressRepository progress;
    private final CourseService courseService;
    private final UserService userService;
    private final UserRepository users;

    public AssignmentService(AssignmentRepository assignments, LessonProgressRepository progress,
                             CourseService courseService, UserService userService, UserRepository users) {
        this.assignments = assignments;
        this.progress = progress;
        this.courseService = courseService;
        this.userService = userService;
        this.users = users;
    }

    public AssignResult assign(AssignForm form, Long managerId) {
        Course course = courseService.get(form.getCourseId());
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BusinessException("Назначить можно только опубликованный курс");
        }
        if (form.getDueDate() == null || form.getDueDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Срок не может быть раньше сегодняшнего дня");
        }
        if (!form.hasTargets()) {
            throw new BusinessException("Выберите сотрудников или подразделение");
        }
        User manager = userService.get(managerId);

        Map<Long, User> targets = new LinkedHashMap<>();
        if (form.getEmployeeIds() != null) {
            users.findAllById(form.getEmployeeIds()).stream()
                    .filter(u -> u.isActive() && u.getRole() == Role.EMPLOYEE)
                    .forEach(u -> targets.put(u.getId(), u));
        }
        if (form.getDepartment() != null && !form.getDepartment().isBlank()) {
            users.findByRoleAndActiveTrueAndDepartmentOrderByFullName(Role.EMPLOYEE, form.getDepartment())
                    .forEach(u -> targets.put(u.getId(), u));
        }
        if (targets.isEmpty()) {
            throw new BusinessException("Не найдено активных сотрудников для назначения");
        }

        int created = 0;
        List<String> skipped = new ArrayList<>();
        for (User employee : targets.values()) {
            if (assignments.existsByCourseIdAndEmployeeIdAndStatusNot(course.getId(), employee.getId(), AssignmentStatus.CANCELLED)) {
                skipped.add(employee.getFullName());
                continue;
            }
            assignments.save(new Assignment(course, employee, manager, form.getDueDate()));
            created++;
        }
        return new AssignResult(created, skipped);
    }

    @Transactional(readOnly = true)
    public Assignment get(Long id) {
        return assignments.findDetailed(id).orElseThrow(() -> new NotFoundException("Назначение не найдено"));
    }

    /** Назначение текущего сотрудника; чужое или отменённое — как будто не существует. */
    @Transactional(readOnly = true)
    public Assignment getOwn(Long id, Long employeeId) {
        Assignment a = get(id);
        if (!a.getEmployee().getId().equals(employeeId) || a.getStatus() == AssignmentStatus.CANCELLED) {
            throw new NotFoundException("Назначение не найдено");
        }
        return a;
    }

    /** Сотрудник открыл курс: переводим назначение в «В процессе». */
    public Assignment open(Long id, Long employeeId) {
        Assignment a = getOwn(id, employeeId);
        a.start();
        return a;
    }

    @Transactional(readOnly = true)
    public List<Assignment> forEmployee(Long employeeId) {
        List<Assignment> list = new ArrayList<>(assignments.findForEmployee(employeeId));
        // Сначала активные (просроченные вверху), затем завершённые.
        list.sort((x, y) -> {
            int ax = rank(x), ay = rank(y);
            return ax != ay ? Integer.compare(ax, ay) : x.getDueDate().compareTo(y.getDueDate());
        });
        return list;
    }

    private static int rank(Assignment a) {
        if (a.isOverdue()) return 0;
        if (a.getStatus().isActive()) return 1;
        return 2;
    }

    @Transactional(readOnly = true)
    public List<Assignment> search(Long courseId, AssignmentStatus status, String department, boolean overdueOnly) {
        String dep = department == null || department.isBlank() ? null : department;
        return assignments.search(courseId, status, dep, overdueOnly, LocalDate.now());
    }

    public void markLessonStudied(Long assignmentId, Long lessonId, Long employeeId) {
        Assignment a = getOwn(assignmentId, employeeId);
        if (!a.getStatus().isActive()) {
            throw new BusinessException("Обучение по этому назначению уже завершено");
        }
        boolean belongs = a.getCourse().getLessons().stream().anyMatch(l -> l.getId().equals(lessonId));
        if (!belongs) {
            throw new NotFoundException("Урок не найден");
        }
        a.start();
        if (!progress.existsByAssignmentIdAndLessonId(assignmentId, lessonId)) {
            progress.save(new LessonProgress(assignmentId, lessonId));
        }
    }

    @Transactional(readOnly = true)
    public Set<Long> studiedLessonIds(Long assignmentId) {
        return new HashSet<>(progress.findLessonIds(assignmentId));
    }

    @Transactional(readOnly = true)
    public Progress progressOf(Assignment a) {
        return new Progress(progress.findLessonIds(a.getId()).size(), a.getCourse().getLessons().size());
    }

    /** Прогресс по урокам для списка назначений одним запросом. */
    @Transactional(readOnly = true)
    public Map<Long, Progress> progressOf(List<Assignment> list) {
        Map<Long, Long> studied = new HashMap<>();
        if (!list.isEmpty()) {
            for (Object[] row : progress.countByAssignmentIds(list.stream().map(Assignment::getId).toList())) {
                studied.put((Long) row[0], (Long) row[1]);
            }
        }
        Map<Long, Integer> lessonCounts = new HashMap<>();
        courseService.lessonCounts().forEach((courseId, count) -> lessonCounts.put(courseId, count.intValue()));
        Map<Long, Progress> result = new HashMap<>();
        for (Assignment a : list) {
            result.put(a.getId(), new Progress(studied.getOrDefault(a.getId(), 0L).intValue(),
                    lessonCounts.getOrDefault(a.getCourse().getId(), 0)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public boolean allLessonsStudied(Assignment a) {
        Set<Long> studied = studiedLessonIds(a.getId());
        return a.getCourse().getLessons().stream().map(Lesson::getId).allMatch(studied::contains);
    }

    public void cancel(Long id) {
        Assignment a = get(id);
        if (!a.getStatus().isActive()) {
            throw new BusinessException("Отменить можно только назначение, которое ещё не завершено");
        }
        a.cancel();
    }

    public void changeDueDate(Long id, LocalDate dueDate) {
        Assignment a = get(id);
        if (!a.getStatus().isActive()) {
            throw new BusinessException("Срок можно изменить только у незавершённого назначения");
        }
        if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
            throw new BusinessException("Срок не может быть раньше сегодняшнего дня");
        }
        a.changeDueDate(dueDate);
    }

    public record Progress(int studied, int total) {
        public int percent() {
            return total == 0 ? 0 : Math.round(100f * studied / total);
        }

        public boolean isComplete() {
            return total > 0 && studied >= total;
        }
    }
}
