package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.dto.admin.Metrics;
import com.quizplatform.quiz.repository.AttemptAnswerRepository;
import com.quizplatform.quiz.repository.AttemptRepository;
import com.quizplatform.quiz.repository.QuizRepository;
import com.quizplatform.quiz.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AdminService
 *
 * Handles admin-related operations: user management and metrics reporting.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final AuthService authService;
    private final UserRepository users;
    private final QuizRepository quizzes;
    private final AttemptRepository attempts;
    private final AttemptAnswerRepository answers;

    // ──────────────────────────────── METRICS ──────────────────────────────── //

    /**
     * Fetch platform metrics: student count, teacher count, quiz count, total attempts.
     */
    public Metrics fetchMetrics() {
        long totalStudents = users.countByRole(Role.STUDENT);
        long totalQuizzes = quizzes.count();
        long activeTeachers = users.countByRole(Role.TEACHER);
        long totalAttempts = attempts.count();

        log.info("Metrics fetched: students={}, teachers={}, quizzes={}, attempts={}",
                totalStudents, activeTeachers, totalQuizzes, totalAttempts);

        return new Metrics(totalStudents, totalQuizzes, activeTeachers, totalAttempts);
    }

    // ──────────────────────────────── USERS ──────────────────────────────── //

    /**
     * Fetch all non-admin users.
     */
    public List<UserResponse> fetchUsers() {
        return users.findAll().stream()
                .filter(user -> user.getRole() != Role.ADMIN)
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    /**
     * Fetch all students.
     */
    public List<UserResponse> fetchStudents() {
        return users.findAllByRole(Role.STUDENT).stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    /**
     * Fetch all teachers.
     */
    public List<UserResponse> fetchTeachers() {
        return users.findAllByRole(Role.TEACHER).stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    /**
     * Create a new user using AuthService.
     */
    public UserResponse createUser(RegisterRequest registerRequest) {
        log.info("Creating new user with email={}", registerRequest.getEmail());
        UserResponse userResponse = authService.register(registerRequest);
        log.info("User created successfully: id={}, email={}", userResponse.getId(), userResponse.getEmail());
        return userResponse;
    }

    /**
     * Update an existing user.
     */
    public UserResponse updateUser(Long id, UserRequest userRequest) {
        log.info("Updating user id={}", id);
        try {
            UserResponse updated = authService.update(id, userRequest);
            log.info("User updated successfully: id={}", id);
            return updated;
        } catch (IOException e) {
            log.error("Failed to update user id={}", id, e);
            throw new RuntimeException("Failed to update user", e);
        }
    }

    // ──────────────────────────────── DELETE USER ──────────────────────────────── //

    /**
     * Deletes a user and cascades deletion to related entities.
     * Ensures transactional safety.
     */
    @Transactional
    public void deleteUser(Long id) {
        if (!users.existsById(id)) {
            log.warn("Attempted to delete non-existent user id={}", id);
            throw new RuntimeException("User doesn't exist");
        }

        log.info("Deleting user id={} and cascading related data", id);

        // Delete child entities first
        answers.deleteByUserIdCascadeAnswers(id);
        attempts.deleteByUserId(id);
        quizzes.reassignCreatorToAdmin(id);

        // Delete the user
        users.deleteById(id);
        log.info("User deleted successfully: id={}", id);
    }

    // ──────────────────────────────── HELPER ──────────────────────────────── //

    /**
     * Maps User entity to UserResponse DTO.
     */
    private UserResponse mapToUserResponse(com.quizplatform.quiz.entity.User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}
