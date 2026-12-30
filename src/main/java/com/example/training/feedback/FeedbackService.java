package com.example.training.feedback;

import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.assignment.AssignmentStatus;
import com.example.training.common.BusinessException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FeedbackService {

    public static final int MAX_COMMENT = 2000;

    private final CourseFeedbackRepository feedback;
    private final AssignmentService assignmentService;

    public FeedbackService(CourseFeedbackRepository feedback, AssignmentService assignmentService) {
        this.feedback = feedback;
        this.assignmentService = assignmentService;
    }

    /** Отзыв сотрудника; повторная отправка обновляет существующий отзыв. */
    public CourseFeedback leave(Long assignmentId, Long employeeId, int rating, String comment) {
        Assignment a = assignmentService.getOwn(assignmentId, employeeId);
        if (!a.getStatus().isFinished()) {
            throw new BusinessException("Отзыв можно оставить после завершения обучения по курсу");
        }
        if (rating < 1 || rating > 5) {
            throw new BusinessException("Оценка должна быть от 1 до 5");
        }
        if (comment != null && comment.length() > MAX_COMMENT) {
            throw new BusinessException("Комментарий — не более " + MAX_COMMENT + " символов");
        }
        Optional<CourseFeedback> existing = feedback.findByAssignmentId(assignmentId);
        if (existing.isPresent()) {
            existing.get().update(rating, comment);
            return existing.get();
        }
        return feedback.save(new CourseFeedback(a, rating, comment));
    }

    public void managerComment(Long assignmentId, String comment) {
        Assignment a = assignmentService.get(assignmentId);
        if (a.getStatus() == AssignmentStatus.CANCELLED) {
            throw new BusinessException("Нельзя комментировать отменённое назначение");
        }
        if (comment != null && comment.length() > MAX_COMMENT) {
            throw new BusinessException("Комментарий — не более " + MAX_COMMENT + " символов");
        }
        a.setManagerComment(comment);
    }

    @Transactional(readOnly = true)
    public Optional<CourseFeedback> forAssignment(Long assignmentId) {
        return feedback.findByAssignmentId(assignmentId);
    }

    @Transactional(readOnly = true)
    public List<CourseFeedback> forCourse(Long courseId) {
        return feedback.findByCourse(courseId);
    }

    public record Summary(int count, Double average) {
        public String averageText() {
            return average == null ? "—" : String.format(java.util.Locale.US, "%.1f", average);
        }

        public int rounded() {
            return average == null ? 0 : (int) Math.round(average);
        }
    }

    @Transactional(readOnly = true)
    public Summary summary(List<CourseFeedback> list) {
        return new Summary(list.size(),
                list.isEmpty() ? null : list.stream().mapToInt(CourseFeedback::getRating).average().orElse(0));
    }
}
