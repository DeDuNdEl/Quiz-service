package com.example.quiz.repository;

import com.example.quiz.entity.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    boolean existsByTestIdAndStudentId(Long testId, Long studentId);
    List<Attempt> findAllByTestIdOrderBySubmittedAtAsc(Long testId);
}
