// src/main/java/com/quizplatform/quiz/repository/AttemptAnswerRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    List<AttemptAnswer> findByAttemptId(Long attemptId);
}
