package com.quizplatform.quiz.repository;

import com.quizplatform.quiz.dto.LeaderboardDTO;
import com.quizplatform.quiz.entity.Attempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LeaderboardRepository extends PagingAndSortingRepository<Attempt, Long> {

    @Query(value = "SELECT new com.quizplatform.quiz.dto.LeaderboardDTO(" +
            "0, " + // Rank to be set in service layer
            "u.name, " +
            "a.score, " +
            "q.title, " +
            "c.name, " +
            "a.submittedAt) " +
            "FROM Attempt a " +
            "JOIN a.user u " +
            "JOIN a.quiz q " +
            "JOIN q.category c " +
            "WHERE q.published = true " +
            "AND a.status = 'SUBMITTED' " +
            "ORDER BY a.score DESC, a.submittedAt ASC",
            countQuery = "SELECT count(a) " +
                    "FROM Attempt a " +
                    "JOIN a.user u " +
                    "JOIN a.quiz q " +
                    "WHERE q.published = true " +
                    "AND a.status = 'SUBMITTED'")
    Page<LeaderboardDTO> findLeaderboardForDepartmentAndClass(String department, String studentClass, Pageable pageable);
}
