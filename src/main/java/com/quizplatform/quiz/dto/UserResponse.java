package com.quizplatform.quiz.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserResponse {
    private Long id;
    private String name;
    private String email;
    private Role role;
    private String studentClass;
    private String department;
    private String profilePictureBase64;// store relative path like "/uploads/123.png"
}
