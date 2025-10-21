// src/main/java/com/quizplatform/quiz/repository/AttemptAnswerRepository.java
package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    List<AttemptAnswer> findByAttemptId(Long attemptId);

    @Modifying
    @Transactional
    @Query("""
         delete from AttemptAnswer aa 
         where aa.attempt.id in (
           select a.id from Attempt a where a.user.id = :userId
         )
         """)
    int deleteByUserIdCascadeAnswers(Long userId);

    // 1) Join-table rows first
    @Modifying
    @Transactional
    @Query(value = """
      delete aao
      from attempt_answer_options aao
      join attempt_answers aa on aa.id = aao.attempt_answer_id
      join attempts a on a.id = aa.attempt_id
      where a.quiz_id = :quizId
      """, nativeQuery = true)
    int deleteJoinByQuizId(Long quizId);

    // 2) Then delete attempt_answers via attempts join (native)
    @Modifying
    @Transactional
    @Query(value = """
      delete aa
      from attempt_answers aa
      join attempts a on a.id = aa.attempt_id
      where a.quiz_id = :quizId
      """, nativeQuery = true)
    int deleteAnswersByQuizId(Long quizId);
}
