// src/main/java/com/quizplatform/quiz/repository/QuestionRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizIdOrderByPositionAsc(Long quizId);
}
