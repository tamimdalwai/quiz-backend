package com.quizplatform.quiz.dto.quizzes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateQuizQuestionsRequest {
    @NotNull
    @Size(min = 1)
    private List<UpdateQuestionRequest> questions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateQuestionRequest {
        @NotBlank
        private String text;

        @NotNull
        private String type; // "SINGLE_CHOICE" or "MULTIPLE_CHOICE"

        @NotNull
        private Integer marks;

        private Integer position;

        @NotNull
        @Size(min = 1)
        private List<UpdateOptionRequest> options;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateOptionRequest {
        @NotBlank
        private String text;

        @NotNull
        private Boolean correct;

        private Integer position;
    }
}
