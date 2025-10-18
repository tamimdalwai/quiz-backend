// src/main/java/com/quizplatform/quiz/controller/QuizManageController.java
package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.quizzes.CreateQuizRequest;
import com.quizplatform.quiz.dto.quizzes.UpdateQuizRequest;
import com.quizplatform.quiz.service.QuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/manage/quizzes")
public class QuizManageController {

    private final QuizService service;
    public QuizManageController(QuizService service) { this.service = service; }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping
    public ResponseEntity<Long> create(@AuthenticationPrincipal UserDetails me,
                                       @RequestBody CreateQuizRequest req) {
        Long id = service.createQuiz(me.getUsername(), req);
        return ResponseEntity.ok(id);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PatchMapping("/{id}")
    public ResponseEntity<Void> update(@AuthenticationPrincipal UserDetails me,
                                       @PathVariable Long id,
                                       @RequestBody UpdateQuizRequest req) {
        service.updateQuizMeta(id, req, me.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetails me,
                                       @PathVariable Long id) {
        service.deleteQuiz(id, me.getUsername());
        return ResponseEntity.noContent().build();
    }
}
