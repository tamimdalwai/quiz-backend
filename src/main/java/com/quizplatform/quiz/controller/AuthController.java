package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import com.quizplatform.quiz.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * AuthController
 *
 * Manages authentication and authorization endpoints including:
 * - User registration
 * - Login & JWT issuance
 * - Profile retrieval
 * - Profile updates (with optional profile picture)
 *
 * Designed for scalability, maintainability, and audit transparency.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    // ──────────────────────────────── REGISTER ──────────────────────────────── //

    /**
     * Registers a new user in the system.
     *
     * @param request Registration payload.
     * @return HTTP 201 Created upon success.
     */
    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Initiating user registration for email: {}", request.getEmail());
        authService.register(request);
        log.info("Registration successful for email: {}", request.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/departments")
    public ResponseEntity<List<String>> getAllDepartments(){
        return ResponseEntity.ok(authService.getDepartments());
    }


    // ──────────────────────────────── LOGIN ──────────────────────────────── //

    /**
     * Authenticates user credentials and returns JWT token.
     *
     * @param request Login credentials.
     * @return JWTAuthResponse containing JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<JwtAuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("User login attempt for email: {}", request.getEmail());
        JwtAuthResponse jwtResponse = authService.login(request);
        log.debug("JWT token generated successfully for user: {}", request.getEmail());
        return ResponseEntity.ok(jwtResponse);
    }

    // ──────────────────────────────── PROFILE RETRIEVAL ──────────────────────────────── //

    /**
     * Retrieves current authenticated user's profile.
     *
     * @param userDetails Authenticated user details.
     * @return UserResponse containing user information.
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        log.debug("Fetching current user profile for {}", userDetails.getUsername());
        Optional<User> userOpt = userRepository.findByEmail(userDetails.getUsername());

        if (userOpt.isEmpty()) {
            log.warn("User not found in repository for email: {}", userDetails.getUsername());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not found");
        }

        User user = userOpt.get();

        UserResponse response = UserResponse.builder()
                .name(user.getName())
                .email(user.getEmail())
                .studentClass(user.getStudentClass())
                .department(user.getDepartment())
                .role(user.getRole())
                .profilePictureBase64(user.getProfilePicture() != null
                        ? Base64.getEncoder().encodeToString(user.getProfilePicture())
                        : null)
                .build();

        log.info("Successfully fetched profile for user: {}", user.getEmail());
        return ResponseEntity.ok(response);
    }

    // ──────────────────────────────── PROFILE UPDATE ──────────────────────────────── //

    /**
     * Updates user profile information including name, department, and profile picture.
     *
     * @param userDetails    Authenticated user.
     * @param userRequest    Updated user fields (non-null only for changed values).
     * @param profilePicture Optional profile picture as MultipartFile.
     * @return Updated UserResponse.
     */
    @PutMapping(value = "/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestPart("user") UserRequest userRequest,
            @RequestPart(value = "profilePicture", required = false) MultipartFile profilePicture
    ) throws IOException {

        log.info("Profile update initiated for user: {}", userDetails.getUsername());
        if (profilePicture != null && !profilePicture.isEmpty()) {
            log.debug("Profile picture uploaded: size={} bytes", profilePicture.getSize());
        }

        UserResponse updatedUser = authService.updateUser(userDetails, userRequest, profilePicture);
        log.info("Profile update successful for user: {}", updatedUser.getEmail());
        return ResponseEntity.ok(updatedUser);
    }
}
