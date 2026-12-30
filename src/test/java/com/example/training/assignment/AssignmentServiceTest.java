package com.example.training.assignment;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.IntegrationTest;
import com.example.training.TestCourses;
import com.example.training.TestUsers;
import com.example.training.common.BusinessException;
import com.example.training.common.NotFoundException;
import com.example.training.course.Course;
import com.example.training.course.CourseService;
import com.example.training.user.User;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AssignmentServiceTest {

    @Autowired AssignmentService assignmentService;
    @Autowired AssignmentRepository assignmentRepository;
    @Autowired CourseService courseService;
    @Autowired TestUsers testUsers;
    @Autowired TestCourses testCourses;
    @Autowired MockMvc mvc;

    private static AssignForm form(Course course, List<Long> employees, String department, LocalDate due) {
        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setEmployeeIds(employees);
        form.setDepartment(department);
        form.setDueDate(due);
        return form;
    }

    @Test
    void assignsSelectedEmployeesAndDepartmentWithoutDuplicates() {
        User manager = testUsers.manager();
        String dep = "Отдел-" + System.nanoTime();
        User e1 = testUsers.employee(dep);
        User e2 = testUsers.employee(dep);
        User other = testUsers.employee("Другой");
        Course course = testCourses.published(manager, 2);

        AssignResult first = assignmentService.assign(form(course, List.of(other.getId()), dep, LocalDate.now().plusDays(14)), manager.getId());
        assertThat(first.created()).isEqualTo(3);

        AssignResult second = assignmentService.assign(form(course, List.of(e1.getId()), null, LocalDate.now().plusDays(7)), manager.getId());
        assertThat(second.created()).isZero();
        assertThat(second.skipped()).containsExactly(e1.getFullName());
        assertThat(assignmentService.forEmployee(e2.getId())).hasSize(1)
                .first().extracting(Assignment::getStatus).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void rejectsPastDueDateAndUnpublishedCourse() {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        Course published = testCourses.published(manager, 1);
        Course draft = testCourses.draft(manager, 1);

        assertThatThrownBy(() -> assignmentService.assign(form(published, List.of(e.getId()), null, LocalDate.now().minusDays(1)), manager.getId()))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> assignmentService.assign(form(draft, List.of(e.getId()), null, LocalDate.now().plusDays(1)), manager.getId()))
                .hasMessageContaining("опубликованный");
    }

    @Test
    void employeeProgressStatusAndOwnership() {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        User stranger = testUsers.employee();
        Course course = testCourses.published(manager, 2);
        assignmentService.assign(form(course, List.of(e.getId()), null, LocalDate.now().plusDays(3)), manager.getId());
        Assignment a = assignmentService.forEmployee(e.getId()).get(0);

        assertThatThrownBy(() -> assignmentService.getOwn(a.getId(), stranger.getId())).isInstanceOf(NotFoundException.class);

        assignmentService.open(a.getId(), e.getId());
        assertThat(a.getStatus()).isEqualTo(AssignmentStatus.IN_PROGRESS);
        assertThat(a.getStartedAt()).isNotNull();

        Long lesson1 = course.getLessons().get(0).getId();
        assignmentService.markLessonStudied(a.getId(), lesson1, e.getId());
        assignmentService.markLessonStudied(a.getId(), lesson1, e.getId());
        assertThat(assignmentService.progressOf(a)).isEqualTo(new AssignmentService.Progress(1, 2));
        assertThat(assignmentService.allLessonsStudied(a)).isFalse();
    }

    @Test
    void overdueCancelAndDueDateChange() {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        Course course = testCourses.published(manager, 1);
        assignmentService.assign(form(course, List.of(e.getId()), null, LocalDate.now()), manager.getId());
        Assignment a = assignmentService.forEmployee(e.getId()).get(0);

        a.changeDueDate(LocalDate.now().minusDays(2));
        assertThat(a.isOverdue()).isTrue();
        assertThat(assignmentService.search(null, null, null, true)).contains(a);

        assignmentService.changeDueDate(a.getId(), LocalDate.now().plusDays(5));
        assertThat(a.isOverdue()).isFalse();

        assignmentService.cancel(a.getId());
        assertThat(a.getStatus()).isEqualTo(AssignmentStatus.CANCELLED);
        assertThat(assignmentService.forEmployee(e.getId())).isEmpty();

        a.complete();
        assertThatThrownBy(() -> assignmentService.cancel(a.getId())).isInstanceOf(BusinessException.class);
    }

    @Test
    void courseWithAssignmentsCannotReturnToDraft() {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        Course course = testCourses.published(manager, 1);
        assignmentService.assign(form(course, List.of(e.getId()), null, LocalDate.now().plusDays(1)), manager.getId());
        assignmentRepository.flush();
        assertThatThrownBy(() -> courseService.returnToDraft(course.getId())).isInstanceOf(BusinessException.class);
    }

    @Test
    void pagesRenderAndForeignAssignmentIs404() throws Exception {
        User manager = testUsers.manager();
        User e = testUsers.employee();
        User stranger = testUsers.employee();
        Course course = testCourses.published(manager, 2);

        mvc.perform(get("/manage/assignments/new").with(as(manager))).andExpect(status().isOk());
        mvc.perform(post("/manage/assignments/new").with(csrf()).with(as(manager))
                        .param("courseId", course.getId().toString())
                        .param("employeeIds", e.getId().toString())
                        .param("dueDate", LocalDate.now().plusDays(10).toString()))
                .andExpect(status().is3xxRedirection());
        Assignment a = assignmentService.forEmployee(e.getId()).get(0);

        mvc.perform(get("/manage/assignments").with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/manage/assignments/" + a.getId()).with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/my").with(as(e))).andExpect(status().isOk());
        mvc.perform(get("/my/assignments/" + a.getId()).with(as(e))).andExpect(status().isOk());
        mvc.perform(get("/my/assignments/" + a.getId() + "/lessons/" + course.getLessons().get(0).getId()).with(as(e)))
                .andExpect(status().isOk());
        mvc.perform(post("/my/assignments/" + a.getId() + "/lessons/" + course.getLessons().get(0).getId() + "/done")
                        .with(csrf()).with(as(e)))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/my/assignments/" + a.getId()).with(as(stranger))).andExpect(status().isNotFound());
    }
}
