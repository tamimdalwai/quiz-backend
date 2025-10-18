package com.quizplatform.quiz.dto;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class JwtAuthResponse {
    private String accessToken;
    @Builder.Default private String tokenType = "Bearer";
}
