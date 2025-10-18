package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.UserCreate;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public UserController(UserRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping
    public ResponseEntity<List<User>> list() {
        return ResponseEntity.ok(repo.findAll());
    }

    @PostMapping
    public ResponseEntity<User> create(@Valid @RequestBody UserCreate payload) {
        if (repo.existsByEmail(payload.email())) {
            return ResponseEntity.badRequest().build();
        }
        User u = User.builder()
                .name(payload.name())
                .email(payload.email())
                .password(encoder.encode(payload.password()))
                .role(payload.role())
                .build();
        return ResponseEntity.ok(repo.save(u));
    }
}
