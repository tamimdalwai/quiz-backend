package com.quizplatform.quiz.dto.quizzes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateQuizRequest {
    private String title;
    private String description;
    private Integer durationMinutes;
    private Integer totalMarks;
    private Boolean published;
}