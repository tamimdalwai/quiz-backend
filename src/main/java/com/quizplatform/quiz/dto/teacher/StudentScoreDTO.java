package com.quizplatform.quiz.dto.teacher;

import java.util.List;

public record StudentScoreDTO(
        Long id,
        String name,
        String email,
        String department,
        String className,
        Double avgScore,
        List<String> quizNames,
        List<String> attemptStatuses
) {}
