// src/main/java/com/quizplatform/quiz/controller/AttemptController.java
package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.attempt.*;
import com.quizplatform.quiz.service.AttemptService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

    private final AttemptService service;
    public AttemptController(AttemptService service) { this.service = service; }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/start/{quizId}")
    public ResponseEntity<StartAttemptResponse> start(@AuthenticationPrincipal UserDetails me,
                                                      @PathVariable Long quizId) {
        return ResponseEntity.ok(service.startAttempt(me.getUsername(), quizId));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/{attemptId}/submit")
    public ResponseEntity<SubmitAttemptResponse> submit(@AuthenticationPrincipal UserDetails me,
                                                        @PathVariable Long attemptId,
                                                        @RequestBody SubmitAttemptRequest req) {
        return ResponseEntity.ok(service.submitAttempt(me.getUsername(), attemptId, req));
    }

    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    @GetMapping("/{attemptId}")
    public ResponseEntity<AttemptDetailDTO> get(@AuthenticationPrincipal UserDetails me,
                                                @PathVariable Long attemptId) {
        return ResponseEntity.ok(service.getAttempt(me.getUsername(), attemptId));
    }
}
