// src/main/java/com/quizplatform/quiz/dto/quiz/QuizDtos.java
package com.quizplatform.quiz.dto.quizzes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class QuizSummaryDTO {
    private Long id;
    private String title;
    private String description;
    private Long categoryId;
    private String categoryName;
    private String createdByEmail;
    private boolean published;
    private Integer durationMinutes;
    private Integer totalMarks;
}



