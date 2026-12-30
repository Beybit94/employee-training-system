package com.example.training.assignment;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    boolean existsByCourseIdAndEmployeeIdAndStatusNot(Long courseId, Long employeeId, AssignmentStatus status);

    boolean existsByCourseId(Long courseId);

    @Query("""
            select a from Assignment a join fetch a.course join fetch a.employee
            where a.id = :id
            """)
    Optional<Assignment> findDetailed(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assignment a where a.id = :id")
    Optional<Assignment> findForUpdate(@Param("id") Long id);

    @Query("""
            select a from Assignment a join fetch a.course
            where a.employee.id = :employeeId and a.status <> com.example.training.assignment.AssignmentStatus.CANCELLED
            order by a.dueDate
            """)
    List<Assignment> findForEmployee(@Param("employeeId") Long employeeId);

    @Query("""
            select a from Assignment a join fetch a.course c join fetch a.employee e
            where (:courseId is null or c.id = :courseId)
              and (:status is null or a.status = :status)
              and (:department is null or e.department = :department)
              and (:overdueOnly = false or (a.dueDate < :today and a.status in
                   (com.example.training.assignment.AssignmentStatus.ASSIGNED,
                    com.example.training.assignment.AssignmentStatus.IN_PROGRESS)))
            order by a.assignedAt desc, e.fullName
            """)
    List<Assignment> search(@Param("courseId") Long courseId,
                            @Param("status") AssignmentStatus status,
                            @Param("department") String department,
                            @Param("overdueOnly") boolean overdueOnly,
                            @Param("today") LocalDate today);

    @Query("""
            select a from Assignment a join fetch a.course join fetch a.employee e
            where a.status <> com.example.training.assignment.AssignmentStatus.CANCELLED
              and (:department is null or e.department = :department)
            """)
    List<Assignment> findActiveForReport(@Param("department") String department);
}
