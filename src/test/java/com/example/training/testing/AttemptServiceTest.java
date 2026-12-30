package com.example.training.testing;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.CourseFixtureHook;
import com.example.training.IntegrationTest;
import com.example.training.TestCourses;
import com.example.training.TestUsers;
import com.example.training.assignment.AssignForm;
import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.assignment.AssignmentStatus;
import com.example.training.common.BusinessException;
import com.example.training.course.Course;
import com.example.training.course.CourseService;
import com.example.training.course.Lesson;
import com.example.training.user.User;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AttemptServiceTest {

    @Autowired AttemptService attemptService;
    @Autowired QuizService quizService;
    @Autowired AssignmentService assignmentService;
    @Autowired TestUsers testUsers;
    @Autowired TestCourses testCourses;
    @Autowired MockMvc mvc;
    @Autowired CourseService courseService;

    User manager;
    User employee;
    Course course;
    Assignment assignment;

    @BeforeEach
    void setUp() {
        manager = testUsers.manager();
        employee = testUsers.employee();
        Course draft = testCourses.draft(manager, 2);
        quizService.updateSettings(draft.getId(), 70, 2);
        // 4 вопроса с одним ответом и 1 с несколькими: 4 верных из 5 = 80%
        for (int i = 1; i <= 4; i++) {
            quizService.add(draft.getId(), CourseFixtureHook.question("В" + i, QuestionType.SINGLE, "да", true, "нет", false));
        }
        quizService.add(draft.getId(), CourseFixtureHook.question("В5", QuestionType.MULTIPLE, "a", true, "b", true, "c", false));
        courseService.publish(draft.getId());
        course = draft;

        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setEmployeeIds(List.of(employee.getId()));
        form.setDueDate(LocalDate.now().plusDays(7));
        assignmentService.assign(form, manager.getId());
        assignment = assignmentService.forEmployee(employee.getId()).get(0);
    }

    private void studyAll() {
        for (Lesson l : course.getLessons()) {
            assignmentService.markLessonStudied(assignment.getId(), l.getId(), employee.getId());
        }
    }

    /** Ответы: первые `correctSingles` одиночных вопросов верно, остальные неверно; множественный — по флагу. */
    private Map<Long, Set<Long>> answers(int correctSingles, boolean multipleCorrect) {
        Map<Long, Set<Long>> map = new HashMap<>();
        int n = 0;
        for (Question q : quizService.questions(course.getId())) {
            if (q.getType() == QuestionType.SINGLE) {
                AnswerOption pick = n++ < correctSingles ? q.getOptions().get(0) : q.getOptions().get(1);
                map.put(q.getId(), Set.of(pick.getId()));
            } else {
                map.put(q.getId(), multipleCorrect ? q.correctOptionIds() : Set.of(q.getOptions().get(0).getId()));
            }
        }
        return map;
    }

    @Test
    void testIsLockedUntilAllLessonsStudied() {
        assertThat(attemptService.availability(assignment).available()).isFalse();
        assertThatThrownBy(() -> attemptService.submit(assignment.getId(), employee.getId(), Map.of()))
                .isInstanceOf(BusinessException.class);
        studyAll();
        assertThat(attemptService.availability(assignment).available()).isTrue();
    }

    @Test
    void passingAttemptCompletesAssignment() {
        studyAll();
        Attempt attempt = attemptService.submit(assignment.getId(), employee.getId(), answers(4, false));
        assertThat(attempt.getScore()).isEqualTo(80);
        assertThat(attempt.isPassed()).isTrue();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
        assertThat(assignment.getBestScore()).isEqualTo(80);
        assertThat(assignment.getCompletedAt()).isNotNull();
        assertThat(attemptService.review(attempt).values()).containsExactly(true, true, true, true, false);
    }

    @Test
    void exhaustingAttemptsFailsAndExtraAttemptReopens() {
        studyAll();
        Attempt first = attemptService.submit(assignment.getId(), employee.getId(), answers(2, false));
        assertThat(first.isPassed()).isFalse();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.IN_PROGRESS);

        attemptService.submit(assignment.getId(), employee.getId(), answers(3, false));
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.FAILED);
        assertThat(assignment.getBestScore()).isEqualTo(60);
        assertThatThrownBy(() -> attemptService.submit(assignment.getId(), employee.getId(), answers(4, true)))
                .isInstanceOf(BusinessException.class);

        attemptService.grantExtraAttempt(assignment.getId());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.IN_PROGRESS);
        Attempt third = attemptService.submit(assignment.getId(), employee.getId(), answers(4, true));
        assertThat(third.getAttemptNumber()).isEqualTo(3);
        assertThat(third.getScore()).isEqualTo(100);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @Test
    void questionValidationAndSettings() {
        Course draft = testCourses.draft(manager, 1);
        assertThatThrownBy(() -> quizService.add(draft.getId(),
                CourseFixtureHook.question("Два верных", QuestionType.SINGLE, "a", true, "b", true)))
                .hasMessageContaining("ровно один");
        assertThatThrownBy(() -> quizService.add(draft.getId(),
                CourseFixtureHook.question("Один вариант", QuestionType.MULTIPLE, "a", true)))
                .hasMessageContaining("от 2 до");
        assertThatThrownBy(() -> quizService.updateSettings(draft.getId(), 0, 3)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> quizService.updateSettings(draft.getId(), 150, 3)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> quizService.updateSettings(course.getId(), 50, 3)).hasMessageContaining("только черновик");
    }

    @Test
    void testPageDoesNotLeakCorrectAnswersAndFlowWorksViaUi() throws Exception {
        studyAll();
        String html = mvc.perform(get("/my/assignments/" + assignment.getId() + "/test").with(as(employee)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContain("correct").contains("q_");

        var req = post("/my/assignments/" + assignment.getId() + "/test").with(csrf()).with(as(employee));
        answers(4, true).forEach((q, opts) -> opts.forEach(o -> req.param("q_" + q, o.toString())));
        String location = mvc.perform(req).andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(location).with(as(employee))).andExpect(status().isOk());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);

        mvc.perform(get("/manage/assignments/" + assignment.getId()).with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/manage/courses/" + course.getId()).with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/my/assignments/" + assignment.getId()).with(as(employee))).andExpect(status().isOk());
        Course draft = testCourses.draft(manager, 1);
        mvc.perform(get("/manage/courses/" + draft.getId() + "/test/questions/new").with(as(manager))).andExpect(status().isOk());
        mvc.perform(post("/manage/courses/" + draft.getId() + "/test/questions/new").with(csrf()).with(as(manager))
                        .param("text", "Вопрос").param("type", "SINGLE")
                        .param("options[0].text", "a").param("options[0].correct", "true")
                        .param("options[1].text", "b"))
                .andExpect(status().is3xxRedirection());
        assertThat(quizService.questions(draft.getId())).hasSize(1);
    }
}
