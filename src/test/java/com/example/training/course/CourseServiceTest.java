package com.example.training.course;

import static com.example.training.TestUsers.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.training.IntegrationTest;
import com.example.training.TestUsers;
import com.example.training.common.BusinessException;
import com.example.training.user.User;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class CourseServiceTest {

    @Autowired CourseService courseService;
    @Autowired CourseRepository courseRepository;
    @Autowired TestUsers testUsers;
    @Autowired MockMvc mvc;
    @Autowired com.example.training.CourseFixtureHook hook;

    private Course draft(User author) {
        CourseForm form = new CourseForm();
        form.setTitle("Информационная безопасность");
        form.setDescription("Базовые правила");
        return courseService.create(form, author.getId());
    }

    private static LessonForm lesson(String title) {
        LessonForm form = new LessonForm();
        form.setTitle(title);
        form.setContent("Текст урока " + title);
        return form;
    }

    @Test
    void newCourseIsDraftAndLessonsAreOrdered() {
        Course course = draft(testUsers.manager());
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);

        courseService.addLesson(course.getId(), lesson("A"));
        Lesson b = courseService.addLesson(course.getId(), lesson("B"));
        courseService.addLesson(course.getId(), lesson("C"));
        courseRepository.flush();

        courseService.moveLesson(course.getId(), b.getId(), -1);
        assertThat(titles(course)).containsExactly("B", "A", "C");

        courseService.deleteLesson(course.getId(), b.getId());
        assertThat(titles(course)).containsExactly("A", "C");
        assertThat(course.getLessons()).extracting(Lesson::getPosition).containsExactly(1, 2);
    }

    @Test
    void cannotPublishWithoutLessons() {
        Course course = draft(testUsers.manager());
        assertThatThrownBy(() -> courseService.publish(course.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("без уроков");
    }

    @Test
    void publishedCourseIsImmutableAndCanBeArchived() {
        Course course = draft(testUsers.manager());
        Lesson lesson = courseService.addLesson(course.getId(), lesson("A"));
        courseRepository.flush();
        assertThatThrownBy(() -> courseService.publish(course.getId())).hasMessageContaining("без теста");
        hook.beforePublish(course);
        courseService.publish(course.getId());
        assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);

        assertThatThrownBy(() -> courseService.updateLesson(course.getId(), lesson.getId(), lesson("X")))
                .hasMessageContaining("только черновик");
        assertThatThrownBy(() -> courseService.delete(course.getId()))
                .hasMessageContaining("только черновик");

        courseService.archive(course.getId());
        assertThat(course.getStatus()).isEqualTo(CourseStatus.ARCHIVED);
        assertThat(courseService.published()).doesNotContain(course);
    }

    @Test
    void draftCanBeDeleted() {
        Course course = draft(testUsers.manager());
        courseService.addLesson(course.getId(), lesson("A"));
        courseService.delete(course.getId());
        courseRepository.flush();
        assertThat(courseRepository.findById(course.getId())).isEmpty();
    }

    @Test
    void lessonLinkMustBeHttp() throws Exception {
        User manager = testUsers.manager();
        Course course = draft(manager);
        mvc.perform(post("/manage/courses/{id}/lessons/new", course.getId()).with(csrf()).with(as(manager))
                        .param("title", "Урок").param("content", "Текст").param("linkUrl", "ftp://files"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "linkUrl"));
    }

    @Test
    void managerCreatesCourseViaUiAndEmployeeIsForbidden() throws Exception {
        User manager = testUsers.manager();
        mvc.perform(post("/manage/courses/new").with(csrf()).with(as(manager))
                        .param("title", "Охрана труда").param("description", "Вводный инструктаж"))
                .andExpect(status().is3xxRedirection());
        assertThat(courseService.list(CourseStatus.DRAFT)).extracting(Course::getTitle).contains("Охрана труда");

        Course created = courseService.list(CourseStatus.DRAFT).get(0);
        courseService.addLesson(created.getId(), lesson("Первый"));
        courseRepository.flush();
        mvc.perform(get("/manage/courses").with(as(manager))).andExpect(status().isOk());
        for (String url : List.of("", "/preview", "/edit", "/lessons/new")) {
            mvc.perform(get("/manage/courses/" + created.getId() + url).with(as(manager))).andExpect(status().isOk());
        }
        mvc.perform(get("/manage/courses").with(as(testUsers.employee()))).andExpect(status().isForbidden());
    }

    private static List<String> titles(Course course) {
        return course.getLessons().stream().map(Lesson::getTitle).toList();
    }
}
