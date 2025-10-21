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
public class QuestionDTO {
    private Long id;
    private String text;
    private String type;
    private Integer marks;
    private Integer position;
    private List<OptionDTO> options;
    private List<Integer> correctAnswerPositions;
    private List<Integer> selectedAnswerPositions; // new
}
