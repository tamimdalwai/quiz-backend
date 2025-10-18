package com.quizplatform.quiz.dto.quizzes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateQuizRequest {
    private String title;
    private String description;
    private Long categoryId;
    private Integer durationMinutes;
    private Integer totalMarks;
    private List<CreateQuestionRequest> questions;
}