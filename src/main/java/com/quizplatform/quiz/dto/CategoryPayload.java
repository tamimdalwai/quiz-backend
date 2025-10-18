package com.quizplatform.quiz.dto;

import jakarta.validation.constraints.NotBlank;

public record CategoryPayload(@NotBlank String name, String description) {}
