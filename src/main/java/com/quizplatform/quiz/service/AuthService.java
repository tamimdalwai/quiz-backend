// src/main/java/com/quizplatform/quiz/service/AuthService.java
package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import com.quizplatform.quiz.security.JwtTokenProvider;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtTokenProvider tokens;
    private final com.quizplatform.quiz.security.CustomUserDetailsService userDetailsService;

    public AuthService(UserRepository repo, PasswordEncoder encoder, JwtTokenProvider tokens,
                       com.quizplatform.quiz.security.CustomUserDetailsService uds) {
        this.repo = repo; this.encoder = encoder; this.tokens = tokens; this.userDetailsService = uds;
    }

    @Transactional
    public void register(RegisterRequest req) {
        if (repo.existsByEmail(req.getEmail())) {
            throw new IllegalStateException("Email already in use");
        }
        User u = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .password(encoder.encode(req.getPassword()))
                .role(req.getRole())
                .build();
        repo.save(u);
    }

    @Transactional(readOnly = true)
    public JwtAuthResponse login(LoginRequest req) {
        UserDetails user = userDetailsService.loadUserByUsername(req.getEmail());
        if (!encoder.matches(req.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        // Build an Authentication-like principal name for token subject
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        user.getUsername(), null, user.getAuthorities());
        String jwt = tokens.generateToken(auth);
        return JwtAuthResponse.builder().accessToken(jwt).build();
    }
}
