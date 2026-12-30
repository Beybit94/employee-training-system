package com.example.training.report;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.IntegrationTest;
import com.example.training.TestCourses;
import com.example.training.TestUsers;
import com.example.training.assignment.AssignForm;
import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.course.Course;
import com.example.training.feedback.FeedbackService;
import com.example.training.user.User;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class ReportServiceTest {

    @Autowired ReportService reportService;
    @Autowired AssignmentService assignmentService;
    @Autowired FeedbackService feedbackService;
    @Autowired TestUsers testUsers;
    @Autowired TestCourses testCourses;
    @Autowired MockMvc mvc;

    String dep;
    User manager;
    Course course;
    List<User> employees;

    @BeforeEach
    void setUp() {
        dep = "Отчёты-" + System.nanoTime();
        manager = testUsers.manager();
        employees = List.of(testUsers.employee(dep), testUsers.employee(dep), testUsers.employee(dep), testUsers.employee(dep));
        course = testCourses.published(manager, 1);
        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setDepartment(dep);
        form.setDueDate(LocalDate.now().plusDays(3));
        assignmentService.assign(form, manager.getId());

        // 3 из 4 пройдены (баллы 80, 90, 100), один просрочен
        int[] scores = {80, 90, 100};
        for (int i = 0; i < 3; i++) {
            Assignment a = assignmentService.forEmployee(employees.get(i).getId()).get(0);
            a.recordScore(scores[i]);
            a.complete();
        }
        Assignment late = assignmentService.forEmployee(employees.get(3).getId()).get(0);
        late.changeDueDate(LocalDate.now().minusDays(1));
        Assignment first = assignmentService.forEmployee(employees.get(0).getId()).get(0);
        feedbackService.leave(first.getId(), employees.get(0).getId(), 4, null);
    }

    @Test
    void courseReportAndSummary() {
        ReportService.CourseRow row = reportService.byCourse(dep).stream()
                .filter(r -> r.courseId().equals(course.getId())).findFirst().orElseThrow();
        assertThat(row.assigned()).isEqualTo(4);
        assertThat(row.completed()).isEqualTo(3);
        assertThat(row.completionPercent()).isEqualTo(75);
        assertThat(row.overdue()).isEqualTo(1);
        assertThat(row.avgScore()).isEqualTo(90);
        assertThat(row.avgRating()).isEqualTo("4.0");

        ReportService.Summary summary = reportService.summary(dep);
        assertThat(summary.total()).isEqualTo(4);
        assertThat(summary.completed()).isEqualTo(3);
        assertThat(summary.overdue()).isEqualTo(1);
        assertThat(summary.inProgress()).isEqualTo(1);

        assertThat(reportService.employeeSummary(employees.get(3).getId()).overdue()).isEqualTo(1);
    }

    @Test
    void employeeReportFiltersByDepartment() {
        User outsider = testUsers.employee("Другое-" + System.nanoTime());
        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setEmployeeIds(List.of(outsider.getId()));
        form.setDueDate(LocalDate.now().plusDays(3));
        assignmentService.assign(form, manager.getId());

        List<ReportService.EmployeeRow> rows = reportService.byEmployee(dep);
        assertThat(rows).hasSize(4).allMatch(r -> r.department().equals(dep));
        assertThat(reportService.byEmployee(null)).extracting(ReportService.EmployeeRow::employeeId).contains(outsider.getId());
    }

    @Test
    void csvExportAndAccess() throws Exception {
        byte[] body = mvc.perform(get("/manage/reports/employees.csv").param("department", dep).with(as(manager)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", Matchers.containsString("report-employees.csv")))
                .andReturn().getResponse().getContentAsByteArray();
        String csv = new String(body, StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿Сотрудник;Подразделение;");
        assertThat(csv.split("\r\n")).hasSize(5);

        mvc.perform(get("/manage/reports/courses.csv").with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/manage/reports").with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/manage/reports").param("tab", "employees").with(as(manager))).andExpect(status().isOk());
        mvc.perform(get("/manage/reports").with(as(employees.get(0)))).andExpect(status().isForbidden());
        mvc.perform(get("/").with(as(employees.get(3))))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(Matchers.containsString("Есть просроченное обучение")));
        mvc.perform(get("/").with(as(manager))).andExpect(status().isOk());
    }

    @Test
    void csvEscaping() {
        assertThat(CsvWriter.escape("a;b")).isEqualTo("\"a;b\"");
        assertThat(CsvWriter.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(CsvWriter.escape("=SUM(A1)")).isEqualTo("'=SUM(A1)");
        assertThat(CsvWriter.escape(null)).isEmpty();
    }
}
