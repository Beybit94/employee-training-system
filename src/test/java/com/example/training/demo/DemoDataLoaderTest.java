package com.example.training.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentRepository;
import com.example.training.assignment.AssignmentStatus;
import com.example.training.course.CourseRepository;
import com.example.training.user.UserRepository;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Отдельный контекст с включёнными демо-данными на своей in-memory базе. */
@SpringBootTest(properties = {
        "app.demo-data.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:demo-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@DirtiesContext
class DemoDataLoaderTest {

    @Autowired AssignmentRepository assignments;
    @Autowired CourseRepository courses;
    @Autowired UserRepository users;
    @Autowired DemoDataLoader loader;

    @Test
    @Transactional
    void demoDataCoversAllStatusesAndIsIdempotent() throws Exception {
        List<Assignment> all = assignments.findAll();
        assertThat(all.stream().map(Assignment::getStatus).collect(Collectors.toSet()))
                .contains(AssignmentStatus.ASSIGNED, AssignmentStatus.IN_PROGRESS, AssignmentStatus.COMPLETED, AssignmentStatus.FAILED);
        assertThat(all).anyMatch(Assignment::isOverdue);
        assertThat(users.findByEmail("manager@company.local")).isPresent();
        assertThat(users.findByEmail("ivanov@company.local")).isPresent();

        long coursesBefore = courses.count();
        long assignmentsBefore = assignments.count();
        loader.run(null);
        assertThat(courses.count()).isEqualTo(coursesBefore);
        assertThat(assignments.count()).isEqualTo(assignmentsBefore);
    }
}
