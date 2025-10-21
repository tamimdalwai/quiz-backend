package com.quizplatform.quiz.dto;

import jakarta.validation.constraints.NotNull;

public record DeptCount(
        @NotNull
        String department,
        long totalStudents
) {}
