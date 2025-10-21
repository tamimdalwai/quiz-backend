// src/main/java/com/quizplatform/quiz/repository/QuizRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.Quiz;
import com.quizplatform.quiz.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByPublishedTrue();
    List<Quiz> findByCreatedBy(User createdBy);
    List<Quiz> findByCategoryId(Long categoryId);

    @Modifying
    @Transactional
    @Query("update Quiz q set q.createdBy.id = 1 where q.createdBy.id = :oldOwnerId")
    int reassignCreatorToAdmin(Long oldOwnerId);

    @Query("""
    SELECT q FROM Quiz q
    WHERE q.published = true
      AND q.createdBy.department = :department
""")
    List<Quiz> findPublishedForDepartment(String department);
}
