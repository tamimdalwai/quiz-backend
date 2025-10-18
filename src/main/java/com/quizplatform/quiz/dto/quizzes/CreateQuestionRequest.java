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
public class CreateQuestionRequest {
    private String text;
    private String type; // SINGLE_CHOICE or MULTIPLE_CHOICE
    private Integer marks;
    private Integer position;
    private List<CreateOptionRequest> options;
}