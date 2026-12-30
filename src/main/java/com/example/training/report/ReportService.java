package com.example.training.report;

import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentRepository;
import com.example.training.assignment.AssignmentStatus;
import com.example.training.feedback.CourseFeedbackRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Отчёты по обучению. Считаются по неотменённым назначениям. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final AssignmentRepository assignments;
    private final CourseFeedbackRepository feedback;

    public ReportService(AssignmentRepository assignments, CourseFeedbackRepository feedback) {
        this.assignments = assignments;
        this.feedback = feedback;
    }

    public record Summary(int total, int completed, int inProgress, int overdue, int failed, Integer avgScore) {
        public int completionPercent() {
            return total == 0 ? 0 : Math.round(100f * completed / total);
        }
    }

    public record CourseRow(Long courseId, String title, int assigned, int completed, int failed, int overdue,
                            Integer avgScore, String avgRating, int ratingCount) {
        public int completionPercent() {
            return assigned == 0 ? 0 : Math.round(100f * completed / assigned);
        }
    }

    public record EmployeeRow(Long employeeId, String fullName, String department, int assigned, int completed,
                              int overdue, Integer avgScore) {
    }

    public Summary summary(String department) {
        return summarize(load(department));
    }

    public Summary employeeSummary(Long employeeId) {
        return summarize(load(null).stream().filter(a -> a.getEmployee().getId().equals(employeeId)).toList());
    }

    public List<CourseRow> byCourse(String department) {
        Map<Long, List<Assignment>> grouped = new LinkedHashMap<>();
        for (Assignment a : load(department)) {
            grouped.computeIfAbsent(a.getCourse().getId(), k -> new ArrayList<>()).add(a);
        }
        Map<Long, Object[]> ratings = new HashMap<>();
        for (Object[] row : feedback.ratingByCourse()) {
            ratings.put((Long) row[0], row);
        }
        List<CourseRow> rows = new ArrayList<>();
        grouped.forEach((courseId, list) -> {
            Object[] r = ratings.get(courseId);
            String avgRating = r == null ? "—" : String.format(java.util.Locale.US, "%.1f", ((Number) r[2]).doubleValue());
            int ratingCount = r == null ? 0 : ((Number) r[1]).intValue();
            rows.add(new CourseRow(courseId, list.get(0).getCourse().getTitle(), list.size(),
                    count(list, AssignmentStatus.COMPLETED), count(list, AssignmentStatus.FAILED),
                    (int) list.stream().filter(Assignment::isOverdue).count(), avgScore(list), avgRating, ratingCount));
        });
        rows.sort(Comparator.comparing(CourseRow::title));
        return rows;
    }

    public List<EmployeeRow> byEmployee(String department) {
        Map<Long, List<Assignment>> grouped = new LinkedHashMap<>();
        for (Assignment a : load(department)) {
            grouped.computeIfAbsent(a.getEmployee().getId(), k -> new ArrayList<>()).add(a);
        }
        List<EmployeeRow> rows = new ArrayList<>();
        grouped.forEach((employeeId, list) -> {
            var e = list.get(0).getEmployee();
            rows.add(new EmployeeRow(employeeId, e.getFullName(), e.getDepartment(), list.size(),
                    count(list, AssignmentStatus.COMPLETED),
                    (int) list.stream().filter(Assignment::isOverdue).count(), avgScore(list)));
        });
        rows.sort(Comparator.comparing(EmployeeRow::fullName));
        return rows;
    }

    private List<Assignment> load(String department) {
        return assignments.findActiveForReport(department == null || department.isBlank() ? null : department);
    }

    private static Summary summarize(List<Assignment> list) {
        int inProgress = (int) list.stream().filter(a -> a.getStatus().isActive()).count();
        return new Summary(list.size(), count(list, AssignmentStatus.COMPLETED), inProgress,
                (int) list.stream().filter(Assignment::isOverdue).count(),
                count(list, AssignmentStatus.FAILED), avgScore(list));
    }

    private static int count(List<Assignment> list, AssignmentStatus status) {
        return (int) list.stream().filter(a -> a.getStatus() == status).count();
    }

    /** Средний лучший балл по завершённым назначениям (пройдено / не пройдено). */
    private static Integer avgScore(List<Assignment> list) {
        OptionalDouble avg = list.stream()
                .filter(a -> a.getStatus().isFinished() && a.getBestScore() != null)
                .mapToInt(Assignment::getBestScore)
                .average();
        return avg.isPresent() ? (int) Math.round(avg.getAsDouble()) : null;
    }
}
