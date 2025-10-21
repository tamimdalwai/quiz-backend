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
public class QuizDetailDTO {
    private Long id;
    private String title;
    private String description;
    private Long categoryId;
    private String categoryName;
    private boolean published;
    private Integer durationMinutes;
    private Integer totalMarks;          // Editable by teacher
    private Integer currentTotalMarks;   // Computed from questions
    private List<QuestionDTO> questions;
}
