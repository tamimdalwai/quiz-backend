// src/main/java/com/quizplatform/quiz/repository/QuizRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.Quiz;
import com.quizplatform.quiz.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByPublishedTrue();
    List<Quiz> findByCreatedBy(User createdBy);
    List<Quiz> findByCategoryId(Long categoryId);
}
