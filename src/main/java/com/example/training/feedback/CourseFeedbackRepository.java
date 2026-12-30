package com.example.training.feedback;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseFeedbackRepository extends JpaRepository<CourseFeedback, Long> {

    Optional<CourseFeedback> findByAssignmentId(Long assignmentId);

    @Query("""
            select f from CourseFeedback f join fetch f.assignment a join fetch a.employee
            where a.course.id = :courseId order by f.updatedAt desc
            """)
    List<CourseFeedback> findByCourse(@Param("courseId") Long courseId);

    /** [courseId, count, avg(rating)] по всем курсам. */
    @Query("select f.assignment.course.id, count(f), avg(f.rating) from CourseFeedback f group by f.assignment.course.id")
    List<Object[]> ratingByCourse();
}
