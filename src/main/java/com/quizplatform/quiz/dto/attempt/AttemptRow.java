package com.quizplatform.quiz.dto.attempt;

import java.time.LocalDateTime;

public record AttemptRow(
        Long id,
        Long quizId,
        String quizTitle,
        Long userId,
        String userName,
        String status,
        Integer score,
        LocalDateTime startedAt,
        LocalDateTime submittedAt
) {}