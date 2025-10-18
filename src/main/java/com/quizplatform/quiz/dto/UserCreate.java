package com.quizplatform.quiz.dto;

public record UserCreate(String name, String email, String password, Role role) {}

