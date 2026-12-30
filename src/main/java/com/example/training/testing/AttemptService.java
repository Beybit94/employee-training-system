package com.example.training.testing;

import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentRepository;
import com.example.training.assignment.AssignmentService;
import com.example.training.assignment.AssignmentStatus;
import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Прохождение теста сотрудником, оценка и попытки. */
@Service
@Transactional
public class AttemptService {

    private final AttemptRepository attempts;
    private final QuestionRepository questions;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentService assignmentService;

    public AttemptService(AttemptRepository attempts, QuestionRepository questions,
                          AssignmentRepository assignmentRepository, AssignmentService assignmentService) {
        this.attempts = attempts;
        this.questions = questions;
        this.assignmentRepository = assignmentRepository;
        this.assignmentService = assignmentService;
    }

    /** Доступность теста для назначения: причина недоступности показывается сотруднику. */
    public record Availability(boolean available, String reason, int used, int allowed) {
        public int remaining() {
            return Math.max(0, allowed - used);
        }
    }

    @Transactional(readOnly = true)
    public Availability availability(Assignment a) {
        int used = attempts.countByAssignmentId(a.getId());
        int allowed = a.getAttemptsAllowed();
        if (!a.getStatus().isActive()) {
            return new Availability(false, a.getStatus() == AssignmentStatus.COMPLETED
                    ? "Тест пройден" : "Обучение завершено", used, allowed);
        }
        if (used >= allowed) {
            return new Availability(false, "Попытки исчерпаны", used, allowed);
        }
        if (!assignmentService.allLessonsStudied(a)) {
            return new Availability(false, "Сначала изучите все уроки курса", used, allowed);
        }
        return new Availability(true, null, used, allowed);
    }

    /** Вопросы для прохождения: без признака правильности вариантов. */
    public record QuestionView(Long id, int position, String text, QuestionType type, List<OptionView> options) {
    }

    public record OptionView(Long id, String text) {
    }

    @Transactional(readOnly = true)
    public List<QuestionView> testView(Long courseId) {
        return questions.findByCourseIdOrderByPosition(courseId).stream()
                .map(q -> new QuestionView(q.getId(), q.getPosition(), q.getText(), q.getType(),
                        q.getOptions().stream().map(o -> new OptionView(o.getId(), o.getText())).toList()))
                .toList();
    }

    public Attempt submit(Long assignmentId, Long employeeId, Map<Long, Set<Long>> selected) {
        // Блокируем назначение, чтобы двойная отправка не превысила лимит попыток.
        assignmentRepository.findForUpdate(assignmentId).orElseThrow(() -> new NotFoundException("Назначение не найдено"));
        Assignment a = assignmentService.getOwn(assignmentId, employeeId);
        Availability availability = availability(a);
        if (!availability.available()) {
            throw new BusinessException("Тест недоступен: " + availability.reason());
        }

        List<Question> qs = questions.findByCourseIdOrderByPosition(a.getCourse().getId());
        Grader.Result result = Grader.grade(qs, gradingKey(), selected);
        boolean passed = result.score() >= a.getCourse().getPassingScore();

        Attempt attempt = new Attempt(a, availability.used() + 1, result, passed);
        for (Question q : qs) {
            Set<Long> valid = q.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
            for (Long optionId : selected.getOrDefault(q.getId(), Set.of())) {
                if (valid.contains(optionId)) {
                    attempt.addAnswer(q.getId(), optionId);
                }
            }
        }
        attempts.save(attempt);

        a.recordScore(result.score());
        if (passed) {
            a.complete();
        } else if (attempt.getAttemptNumber() >= a.getAttemptsAllowed()) {
            a.fail();
        }
        return attempt;
    }

    private static Function<Question, Grader.QuestionKey> gradingKey() {
        return q -> new Grader.QuestionKey(q.getId(),
                q.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet()),
                q.correctOptionIds());
    }

    @Transactional(readOnly = true)
    public List<Attempt> attempts(Long assignmentId) {
        return attempts.findByAssignmentIdOrderByAttemptNumberDesc(assignmentId);
    }

    @Transactional(readOnly = true)
    public Attempt get(Long assignmentId, Long attemptId) {
        return attempts.findById(attemptId)
                .filter(at -> at.getAssignment().getId().equals(assignmentId))
                .orElseThrow(() -> new NotFoundException("Попытка не найдена"));
    }

    /** Разбор попытки: какие вопросы засчитаны (пересчитывается по сохранённым ответам). */
    @Transactional(readOnly = true)
    public Map<Long, Boolean> review(Attempt attempt) {
        List<Question> qs = questions.findByCourseIdOrderByPosition(attempt.getAssignment().getCourse().getId());
        Map<Long, Set<Long>> selected = new HashMap<>();
        attempt.getAnswers().forEach(ans ->
                selected.computeIfAbsent(ans.getQuestionId(), k -> new HashSet<>()).add(ans.getOptionId()));
        return Grader.grade(qs, gradingKey(), selected).perQuestion();
    }

    public void grantExtraAttempt(Long assignmentId) {
        Assignment a = assignmentService.get(assignmentId);
        if (a.getStatus() != AssignmentStatus.FAILED) {
            throw new BusinessException("Дополнительную попытку можно выдать только при статусе «Не пройдено»");
        }
        a.grantExtraAttempt();
    }
}
