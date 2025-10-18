package com.quizplatform.quiz.dto.attempt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitAnswerItem {
    private Long questionId;
    private List<Long> selectedOptionIds;
}
