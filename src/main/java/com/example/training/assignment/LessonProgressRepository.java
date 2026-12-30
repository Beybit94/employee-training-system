package com.example.training.assignment;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    boolean existsByAssignmentIdAndLessonId(Long assignmentId, Long lessonId);

    @Query("select p.lessonId from LessonProgress p where p.assignmentId = :assignmentId")
    List<Long> findLessonIds(@Param("assignmentId") Long assignmentId);

    @Query("select p.assignmentId, count(p) from LessonProgress p where p.assignmentId in :ids group by p.assignmentId")
    List<Object[]> countByAssignmentIds(@Param("ids") Collection<Long> ids);
}
