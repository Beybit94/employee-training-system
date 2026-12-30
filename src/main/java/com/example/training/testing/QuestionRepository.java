package com.example.training.testing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByCourseIdOrderByPosition(Long courseId);

    long countByCourseId(Long courseId);
}
