// src/main/java/com/quizplatform/quiz/repository/QuestionOptionRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.QuestionOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionOptionRepository extends JpaRepository<QuestionOption, Long> {
    List<QuestionOption> findByQuestionIdOrderByPositionAsc(Long questionId);
}
