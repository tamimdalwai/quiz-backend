// src/main/java/com/quizplatform/quiz/dto/ProfileResponse.java
package com.quizplatform.quiz.dto;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponse {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String studentClass;
    private String department;
}
