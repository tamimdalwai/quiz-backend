package com.quizplatform.quiz.dto;

import com.quizplatform.quiz.entity.User;
import jakarta.validation.constraints.*;
import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RegisterRequest {
    @NotBlank @Size(min = 2, max = 60) private String name;
    @NotBlank @Email private String email;
    @NotBlank @Size(min = 8) private String password;
    @NotNull private Role role;
}