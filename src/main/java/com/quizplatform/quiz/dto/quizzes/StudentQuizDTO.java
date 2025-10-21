package com.quizplatform.quiz.dto.quizzes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentQuizDTO {
    private Long id;
    private String title;
    private String description;
    private String categoryName;
    private Integer durationMinutes;
    private Integer totalMarks;
    private boolean attempted;
    private String attemptStatus; // "NOT_ATTEMPTED", "IN_PROGRESS", "SUBMITTED"
    private Integer score;
    private Long attemptId;
}
