package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import com.quizplatform.quiz.security.CustomUserDetailsService;
import com.quizplatform.quiz.security.JwtTokenProvider;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Base64;
import java.util.List;

/**
 * AuthService
 *
 * Handles authentication and user management:
 * - Registration
 * - Login (JWT)
 * - Update profile
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;

    // ───────────────────────────── REGISTER USER ───────────────────────────── //

    public List<String> getDepartments(){
        return userRepository.findAll().stream().filter(user ->
            user.getDepartment() != null
        ).map(User::getDepartment).distinct().toList();
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        log.info("Registering new user: email={} role={}", req.getEmail(), req.getRole());

        if (userRepository.existsByEmail(req.getEmail())) {
            throw new IllegalStateException("Email already in use: " + req.getEmail());
        }

        validateRoleFields(req);

        User user = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole())
                .studentClass(req.getRole() == Role.STUDENT ? req.getStudentClass() : null)
                .department(req.getDepartment())
                .build();

        userRepository.save(user);
        log.info("User registered successfully: id={} email={}", user.getId(), user.getEmail());

        return mapToUserResponse(user);
    }

    private void validateRoleFields(RegisterRequest req) {
        switch (req.getRole()) {
            case STUDENT -> {
                if (isEmpty(req.getStudentClass())) {
                    throw new IllegalArgumentException("studentClass is required for STUDENT");
                }
            }
            case TEACHER -> {
                if (isEmpty(req.getDepartment())) {
                    throw new IllegalArgumentException("department is required for TEACHER");
                }
            }
            default -> throw new IllegalArgumentException("Unsupported role: " + req.getRole());
        }
    }

    // ───────────────────────────── LOGIN ───────────────────────────── //

    @Transactional(readOnly = true)
    public JwtAuthResponse login(LoginRequest req) {
        log.info("Attempting login for email={}", req.getEmail());

        UserDetails userDetails = userDetailsService.loadUserByUsername(req.getEmail());
        if (!passwordEncoder.matches(req.getPassword(), userDetails.getPassword())) {
            log.warn("Invalid login attempt: email={}", req.getEmail());
            throw new IllegalArgumentException("Invalid credentials");
        }

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userDetails.getUsername(), null, userDetails.getAuthorities());

        String jwt = tokenProvider.generateToken(auth);
        log.info("Login successful: email={}", req.getEmail());

        return JwtAuthResponse.builder().accessToken(jwt).build();
    }

    // ───────────────────────────── UPDATE USER PROFILE ───────────────────────────── //

    @Transactional
    public UserResponse updateUser(UserDetails userDetails, UserRequest userRequest, MultipartFile profilePicture)
            throws IOException {
        log.info("Updating profile for user={}", userDetails.getUsername());

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userDetails.getUsername()));

        updateUserFields(user, userRequest, profilePicture);

        User updatedUser = userRepository.save(user);
        log.info("Profile updated successfully: id={} email={}", updatedUser.getId(), updatedUser.getEmail());

        return mapToUserResponse(updatedUser);
    }

    // ───────────────────────────── UPDATE USER BY ADMIN ───────────────────────────── //

    @Transactional
    public UserResponse update(Long id, UserRequest userRequest) throws IOException {
        log.info("Updating user by admin: userId={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));

        updateUserFields(user, userRequest, null);

        User updatedUser = userRepository.save(user);
        log.info("User updated successfully by admin: id={} email={}", updatedUser.getId(), updatedUser.getEmail());

        return mapToUserResponse(updatedUser);
    }

    // ───────────────────────────── PRIVATE HELPERS ───────────────────────────── //

    private void updateUserFields(User user, UserRequest userRequest, MultipartFile profilePicture) throws IOException {
        if (!isEmpty(userRequest.getName())) user.setName(userRequest.getName());
        if (!isEmpty(userRequest.getEmail())) user.setEmail(userRequest.getEmail());

        switch (user.getRole()) {
            case STUDENT -> {
                if (!isEmpty(userRequest.getStudentClass())) {
                    user.setStudentClass(userRequest.getStudentClass());
                }
            }
            case TEACHER -> {
                if (!isEmpty(userRequest.getDepartment())) {
                    user.setDepartment(userRequest.getDepartment());
                }
            }
        }

        if (profilePicture != null && !profilePicture.isEmpty()) {
            user.setProfilePicture(profilePicture.getBytes());
        }
    }

    private boolean isEmpty(String value) {
        return value == null || value.isBlank();
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .studentClass(user.getStudentClass())
                .department(user.getDepartment())
                .profilePictureBase64(user.getProfilePicture() != null
                        ? Base64.getEncoder().encodeToString(user.getProfilePicture())
                        : null)
                .build();
    }
}
