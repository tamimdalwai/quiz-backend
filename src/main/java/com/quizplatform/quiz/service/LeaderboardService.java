package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.LeaderboardDTO;
import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.LeaderboardRepository;
import com.quizplatform.quiz.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private final LeaderboardRepository leaderboardRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<LeaderboardDTO> getLeaderboard(String email, int page, int size) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (user.getRole() != Role.TEACHER && user.getRole() != Role.ADMIN) {
            throw new SecurityException("Only Teacher or Admin can view leaderboard");
        }

        var pageable = PageRequest.of(page, size);

        var leaderboardPage = leaderboardRepository.findLeaderboardForDepartmentAndClass(
                user.getDepartment(),
                user.getStudentClass(),
                pageable
        );

        // Use AtomicInteger as mutable counter for ranks
        AtomicInteger rankCounter = new AtomicInteger((int) pageable.getOffset() + 1);

        List<LeaderboardDTO> rankedContent = leaderboardPage.stream()
                .peek(dto -> dto.setRank(rankCounter.getAndIncrement()))
                .toList();

        return rankedContent;
    }
}
