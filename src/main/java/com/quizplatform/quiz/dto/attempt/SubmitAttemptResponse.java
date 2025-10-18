package com.quizplatform.quiz.dto.attempt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitAttemptResponse {
    private Long attemptId;
    private String status; // SUBMITTED/GRADED
    private Integer score;
    private Integer totalMarks;
}