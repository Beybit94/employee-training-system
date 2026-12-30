package com.example.training.testing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    List<Attempt> findByAssignmentIdOrderByAttemptNumberDesc(Long assignmentId);

    int countByAssignmentId(Long assignmentId);
}
