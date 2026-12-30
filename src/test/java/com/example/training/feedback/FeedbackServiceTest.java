package com.example.training.feedback;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.IntegrationTest;
import com.example.training.TestCourses;
import com.example.training.TestUsers;
import com.example.training.assignment.AssignForm;
import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.common.BusinessException;
import com.example.training.course.Course;
import com.example.training.user.User;
import java.time.LocalDate;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class FeedbackServiceTest {

    @Autowired FeedbackService feedbackService;
    @Autowired AssignmentService assignmentService;
    @Autowired TestUsers testUsers;
    @Autowired TestCourses testCourses;
    @Autowired MockMvc mvc;

    private Assignment assign(User manager, User employee, Course course) {
        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setEmployeeIds(List.of(employee.getId()));
        form.setDueDate(LocalDate.now().plusDays(5));
        assignmentService.assign(form, manager.getId());
        return assignmentService.forEmployee(employee.getId()).stream()
                .filter(a -> a.getCourse().getId().equals(course.getId())).findFirst().orElseThrow();
    }

    @Test
    void feedbackOnlyAfterCompletionAndIsUpdatedNotDuplicated() {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        Course course = testCourses.published(manager, 1);
        Assignment a = assign(manager, e, course);

        assertThatThrownBy(() -> feedbackService.leave(a.getId(), e.getId(), 4, "ok"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("после завершения");

        a.complete();
        feedbackService.leave(a.getId(), e.getId(), 4, "Полезно");
        feedbackService.leave(a.getId(), e.getId(), 5, "Очень полезно");
        assertThat(feedbackService.forCourse(course.getId())).hasSize(1)
                .first().extracting(CourseFeedback::getRating).isEqualTo(5);
        assertThatThrownBy(() -> feedbackService.leave(a.getId(), e.getId(), 6, null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void averageRatingPerCourse() {
        User manager = testUsers.manager();
        Course course = testCourses.published(manager, 1);
        User e1 = testUsers.employee();
        User e2 = testUsers.employee();
        Assignment a1 = assign(manager, e1, course);
        Assignment a2 = assign(manager, e2, course);
        a1.complete();
        a2.fail();
        feedbackService.leave(a1.getId(), e1.getId(), 4, null);
        feedbackService.leave(a2.getId(), e2.getId(), 5, null);

        FeedbackService.Summary summary = feedbackService.summary(feedbackService.forCourse(course.getId()));
        assertThat(summary.count()).isEqualTo(2);
        assertThat(summary.averageText()).isEqualTo("4.5");
    }

    @Test
    void managerCommentIsVisibleToEmployee() throws Exception {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        Course course = testCourses.published(manager, 1);
        Assignment a = assign(manager, e, course);

        mvc.perform(post("/manage/assignments/" + a.getId() + "/comment").with(csrf()).with(as(manager))
                        .param("comment", "Обратите внимание на раздел про пароли"))
                .andExpect(status().is3xxRedirection());
        assertThat(a.getManagerComment()).isEqualTo("Обратите внимание на раздел про пароли");

        mvc.perform(get("/my/assignments/" + a.getId()).with(as(e)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Обратите внимание на раздел про пароли")));

        a.complete();
        mvc.perform(post("/my/assignments/" + a.getId() + "/feedback").with(csrf()).with(as(e))
                        .param("rating", "5").param("comment", "Супер"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/manage/courses/" + course.getId()).with(as(manager)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Супер")));
        mvc.perform(get("/manage/assignments/" + a.getId()).with(as(manager))).andExpect(status().isOk());

        a.cancel();
        assertThatThrownBy(() -> feedbackService.managerComment(a.getId(), "x")).isInstanceOf(BusinessException.class);
    }
}
