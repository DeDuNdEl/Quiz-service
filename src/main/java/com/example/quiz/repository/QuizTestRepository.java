package com.example.quiz.repository;

import com.example.quiz.entity.QuizTest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QuizTestRepository extends JpaRepository<QuizTest, Long> {
    Optional<QuizTest> findByShareCode(String shareCode);
    List<QuizTest> findAllByAuthorIdOrderByCreatedAtDesc(Long authorId);
    boolean existsByShareCode(String shareCode);
}
