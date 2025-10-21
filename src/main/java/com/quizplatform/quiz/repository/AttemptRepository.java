// src/main/java/com/quizplatform/quiz/repository/AttemptRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.Attempt;
import com.quizplatform.quiz.entity.Quiz;
import com.quizplatform.quiz.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    List<Attempt> findByUser(User user);
    List<Attempt> findByQuiz(Quiz quiz);
    List<Attempt> findByQuizIdAndUserId(Long quizId, Long userId);

    @Modifying
    @Transactional
    @Query("delete from Attempt a where a.user.id = :userId")
    int deleteByUserId(Long userId);

    @Modifying
    @Transactional
    @Query("delete from Attempt a where a.quiz.id = :quizId")
    int deleteByQuizId(Long quizId);

}
