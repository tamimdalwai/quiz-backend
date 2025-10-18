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
public class AttemptDetailDTO {
    private Long attemptId;
    private Long quizId;
    private String status;
    private Integer score;
    private Integer totalMarks;
    private List<AnswerView> answers;
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AnswerView {
        private Long questionId;
        private List<Long> selectedOptionIds;
    }
}

