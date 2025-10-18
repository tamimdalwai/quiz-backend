package com.quizplatform.quiz.dto.attempt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartAttemptResponse {
    private Long attemptId;
    private Long quizId;
    private String status; // IN_PROGRESS
}