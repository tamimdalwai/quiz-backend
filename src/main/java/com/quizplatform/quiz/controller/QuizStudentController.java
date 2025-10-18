// src/main/java/com/quizplatform/quiz/controller/QuizStudentController.java
package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.quizzes.QuizDetailDTO;
import com.quizplatform.quiz.dto.quizzes.QuizSummaryDTO;
import com.quizplatform.quiz.service.QuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
public class QuizStudentController {

    private final QuizService service;
    public QuizStudentController(QuizService service) { this.service = service; }

    // List published quizzes (optionally filter by categoryId)
    @GetMapping
    public ResponseEntity<List<QuizSummaryDTO>> list(@RequestParam(required = false) Long categoryId) {
        return ResponseEntity.ok(service.listPublishedByCategory(categoryId));
    }

    // Get full detail (without correct flags)
    @GetMapping("/{id}")
    public ResponseEntity<QuizDetailDTO> detail(@PathVariable Long id) {
        return ResponseEntity.ok(service.getQuizDetail(id));
    }
}
