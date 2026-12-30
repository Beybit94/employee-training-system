package com.example.training.course;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @EntityGraph(attributePaths = "author")
    @Query("select c from Course c where (:status is null or c.status = :status) order by c.updatedAt desc")
    List<Course> findAllByStatus(@Param("status") CourseStatus status);

    List<Course> findByStatusOrderByTitle(CourseStatus status);

    @Query("select l.course.id, count(l) from Lesson l group by l.course.id")
    List<Object[]> countLessonsByCourse();
}
