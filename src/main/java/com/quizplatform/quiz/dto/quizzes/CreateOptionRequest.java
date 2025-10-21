package com.quizplatform.quiz.dto.quizzes;

import com.quizplatform.quiz.entity.Question;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOptionRequest {
    private String text;
    private boolean correct;
    private Integer position;
    private Question.Type type;
    private Integer marks;
    private List<QuestionDTO> questions;
}
