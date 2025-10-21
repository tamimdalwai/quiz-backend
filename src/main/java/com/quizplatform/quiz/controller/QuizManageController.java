package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.quizzes.*;
import com.quizplatform.quiz.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * QuizManageController
 *
 * Handles quiz management endpoints for teacher and admin users.
 * Supports CRUD operations, metadata updates, question management, and publishing control.
 */
@Slf4j
@RestController
@RequestMapping("/api/manage/quizzes")
@RequiredArgsConstructor
public class QuizManageController {

    private final QuizService quizService;

    // ──────────────────────────────── CREATE ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping
    public ResponseEntity<Long> createQuiz(@AuthenticationPrincipal UserDetails me,
                                           @Valid @RequestBody CreateQuizRequest req) {
        log.info("User '{}' creating quiz: title='{}'", me.getUsername(), req.getTitle());
        Long quizId = quizService.createQuiz(me.getUsername(), req);
        log.info("Quiz created successfully: id={}, title='{}'", quizId, req.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(quizId);
    }

    // ──────────────────────────────── READ ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @GetMapping("/mine")
    public ResponseEntity<List<QuizSummaryDTO>> listMyQuizzes(@AuthenticationPrincipal UserDetails me) {
        log.debug("Fetching quizzes for user '{}'", me.getUsername());
        List<QuizSummaryDTO> quizzes = quizService.listMyQuizzes(me.getUsername());
        log.info("Retrieved {} quizzes for user '{}'", quizzes.size(), me.getUsername());
        return ResponseEntity.ok(quizzes);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<QuizDetailDTO> getQuiz(@PathVariable Long id) {
        log.debug("Fetching quiz details for ID={}", id);
        QuizDetailDTO quizDetail = quizService.getQuizDetail(id);
        log.info("Fetched quiz details: id={}, title='{}'", id, quizDetail.getTitle());
        return ResponseEntity.ok(quizDetail);
    }

    // ──────────────────────────────── UPDATE METADATA ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PatchMapping("/{id}")
    public ResponseEntity<Void> updateQuizMeta(@AuthenticationPrincipal UserDetails me,
                                               @PathVariable Long id,
                                               @Valid @RequestBody UpdateQuizRequest req) {
        log.info("User '{}' updating quiz id={} with title='{}'", me.getUsername(), id, req.getTitle());
        quizService.updateQuizMeta(id, req, me.getUsername());
        log.info("Quiz metadata updated successfully: id={}", id);
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────────── UPDATE QUESTIONS ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PatchMapping("/{id}/questions")
    public ResponseEntity<Void> updateQuizQuestions(@AuthenticationPrincipal UserDetails me,
                                                    @PathVariable Long id,
                                                    @Valid @RequestBody UpdateQuizQuestionsRequest req) {
        log.info("User '{}' updating questions for quiz id={}", me.getUsername(), id);
        quizService.updateQuizQuestions(id, req, me.getUsername());
        log.info("Quiz questions updated successfully: id={}", id);
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────────── PUBLISH/UNPUBLISH ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PatchMapping("/{id}/publish")
    public ResponseEntity<Void> setPublish(@AuthenticationPrincipal UserDetails me,
                                           @PathVariable Long id,
                                           @RequestParam("value") boolean value) {
        log.info("User '{}' changing publish status for quiz id={} to {}", me.getUsername(), id, value);
        quizService.adminSetPublish(id, value, me.getUsername());
        log.info("Publish status updated successfully: id={}, published={}", id, value);
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────────── DELETE ──────────────────────────────── //

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteQuiz(@AuthenticationPrincipal UserDetails me,
                                           @PathVariable Long id) {
        log.warn("User '{}' requested deletion of quiz id={}", me.getUsername(), id);
        quizService.deleteQuiz(id, me.getUsername());
        log.info("Quiz deleted successfully: id={}", id);
        return ResponseEntity.noContent().build();
    }
}
