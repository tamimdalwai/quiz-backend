package com.quizplatform.quiz.dto.admin;

import com.quizplatform.quiz.dto.Role;

public // 3) Create user (admin)
record AdminUpsertUser(
        String name,
        String email,
        String password,
        Role role,
        String studentClass,
        String department
) {}