// src/main/java/com/quizplatform/quiz/controller/QuizStudentController.java
package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.quizzes.QuizDetailDTO;
import com.quizplatform.quiz.dto.quizzes.StudentQuizDTO;
import com.quizplatform.quiz.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/student/quizzes")
public class QuizStudentController {

    private final StudentService service;

    // Fetch all quizzes available for a student’s department
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/my-dept")
    public ResponseEntity<List<StudentQuizDTO>> listForStudent(@AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(service.listQuizzesForStudent(me.getUsername()));
    }

    // Safe quiz preview (no correct answers exposed)
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/{id}")
    public ResponseEntity<QuizDetailDTO> detail(@PathVariable Long id) {
        return ResponseEntity.ok(service.getQuizDetail(id));
    }

    // View detailed attempted quiz with correct answers + student’s selections
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/attempt/{attemptId}/detail")
    public ResponseEntity<QuizDetailDTO> attemptDetail(
            @PathVariable Long attemptId,
            @AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(service.getQuizDetailWithAnswers(attemptId, me.getUsername()));
    }
}
