package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.RegisterRequest;
import com.quizplatform.quiz.dto.UserRequest;
import com.quizplatform.quiz.dto.UserResponse;
import com.quizplatform.quiz.dto.admin.Metrics;
import com.quizplatform.quiz.dto.attempt.AttemptDetailDTO;
import com.quizplatform.quiz.dto.attempt.AttemptRow;
import com.quizplatform.quiz.dto.quizzes.QuizSummaryDTO;
import com.quizplatform.quiz.service.AdminService;
import com.quizplatform.quiz.service.AttemptService;
import com.quizplatform.quiz.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AdminController
 *
 * This controller orchestrates administrative operations related to:
 * - User management (create, update, delete)
 * - Quiz management (publish, delete)
 * - Attempt management (list, view, delete)
 * - Platform metrics and analytics
 *
 * Security: Accessible only by users with ROLE_ADMIN.
 * Implements clean REST principles and consistent logging strategy.
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final QuizService quizService;
    private final AttemptService attemptService;

    // ──────────────────────────── METRICS ──────────────────────────── //

    @GetMapping("/metrics")
    public ResponseEntity<Metrics> fetchPlatformMetrics() {
        log.info("Fetching platform metrics");
        Metrics metrics = adminService.fetchMetrics();
        log.debug("Metrics fetched successfully: {}", metrics);
        return ResponseEntity.ok(metrics);
    }

    // ──────────────────────────── USER MANAGEMENT ──────────────────────────── //

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        log.info("Retrieving list of all users");
        return ResponseEntity.ok(adminService.fetchUsers());
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody RegisterRequest request) {
        log.info("Admin creating new user: {}", request.getEmail());
        UserResponse createdUser = adminService.createUser(request);
        log.debug("User created successfully: {}", createdUser);
        return ResponseEntity.ok(createdUser);
    }

    @GetMapping("/users/students")
    public ResponseEntity<List<UserResponse>> getAllStudents() {
        log.info("Retrieving all student users");
        return ResponseEntity.ok(adminService.fetchStudents());
    }

    @GetMapping("/users/teachers")
    public ResponseEntity<List<UserResponse>> getAllTeachers() {
        log.info("Retrieving all teacher users");
        return ResponseEntity.ok(adminService.fetchTeachers());
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        log.info("Admin updating user with ID: {}", id);
        UserResponse updatedUser = adminService.updateUser(id, request);
        log.debug("User updated successfully: {}", updatedUser);
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.warn("Admin deleting user with ID: {}", id);
        adminService.deleteUser(id);
        log.info("User with ID {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────── QUIZ MANAGEMENT ──────────────────────────── //

    @GetMapping("/quizzes")
    public ResponseEntity<List<QuizSummaryDTO>> getAllQuizzes() {
        log.info("Retrieving all quizzes for admin view");
        return ResponseEntity.ok(quizService.listAllQuizzesForAdmin());
    }

    @PatchMapping("/quizzes/{id}/publish")
    public ResponseEntity<Void> toggleQuizPublication(@AuthenticationPrincipal UserDetails adminUser,
                                                      @PathVariable Long id,
                                                      @RequestParam("value") boolean publish) {
        log.info("Admin [{}] updating publish status for quiz ID: {} -> {}",
                adminUser.getUsername(), id, publish);
        quizService.adminSetPublish(id, publish, adminUser.getUsername());
        log.debug("Quiz {} publish status updated to {}", id, publish);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/quizzes/{id}")
    public ResponseEntity<Void> deleteQuiz(@AuthenticationPrincipal UserDetails adminUser,
                                           @PathVariable Long id) {
        log.warn("Admin [{}] deleting quiz with ID: {}", adminUser.getUsername(), id);
        quizService.deleteQuiz(id, adminUser.getUsername());
        log.info("Quiz {} deleted successfully by {}", id, adminUser.getUsername());
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────── ATTEMPT MANAGEMENT ──────────────────────────── //

    @GetMapping("/attempts")
    public ResponseEntity<List<AttemptRow>> listAttempts(@RequestParam(required = false) Long quizId,
                                                         @RequestParam(required = false) Long userId,
                                                         @RequestParam(required = false) String status) {
        log.info("Listing attempts with filters -> quizId: {}, userId: {}, status: {}", quizId, userId, status);
        List<AttemptRow> attempts = attemptService.listAttempts(quizId, userId, status);
        log.debug("Fetched {} attempts", attempts.size());
        return ResponseEntity.ok(attempts);
    }

    @GetMapping("/attempts/{id}")
    public ResponseEntity<AttemptDetailDTO> getAttemptDetails(@AuthenticationPrincipal UserDetails adminUser,
                                                              @PathVariable Long id) {
        log.info("Admin [{}] retrieving attempt details for attempt ID: {}", adminUser.getUsername(), id);
        AttemptDetailDTO dto = attemptService.getAttempt(adminUser.getUsername(), id);
        log.debug("Attempt details fetched: {}", dto);
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/attempts/{id}")
    public ResponseEntity<Void> deleteAttempt(@PathVariable Long id) {
        log.warn("Admin deleting attempt with ID: {}", id);
        attemptService.deleteAttempt(id);
        log.info("Attempt {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }
}
