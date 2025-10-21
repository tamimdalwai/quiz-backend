package com.quizplatform.quiz.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequest {
    private String name;
    private String email;
    private String studentClass;   // only for STUDENT
    private String department;     // only for TEACHER
}
