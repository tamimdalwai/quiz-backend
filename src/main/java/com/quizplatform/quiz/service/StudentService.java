// src/main/java/com/quizplatform/quiz/service/StudentService.java
package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.dto.quizzes.*;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class StudentService {

    private final QuizRepository quizRepo;
    private final CategoryRepository categoryRepo;
    private final UserRepository userRepo;
    private final QuestionRepository questionRepo;
    private final QuestionOptionRepository optionRepo;
    private final AttemptRepository attemptRepo;
    private final AttemptAnswerRepository attemptAnswerRepo;

    // ───────────────────────────────
    // Fetch Quizzes for Department
    // ───────────────────────────────
    @Transactional(readOnly = true)
    public List<StudentQuizDTO> listQuizzesForStudent(String studentEmail) {
        log.debug("Fetching quizzes for student={}", studentEmail);

        var student = userRepo.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentEmail));

        if (student.getRole() != Role.STUDENT) {
            throw new SecurityException("Only students can view department quizzes");
        }

        String studentDepartment = student.getDepartment();
        String studentClass = student.getStudentClass();

        var quizzes = quizRepo.findPublishedForDepartment(studentDepartment);
        var attempts = attemptRepo.findByUser(student);

        Map<Long, Attempt> attemptByQuizId = attempts.stream()
                .collect(Collectors.toMap(
                        a -> a.getQuiz().getId(),
                        a -> a,
                        (existing, replacement) -> existing
                ));

        return quizzes.stream()
                .map(quiz -> {
                    Attempt attempt = attemptByQuizId.get(quiz.getId());
                    return StudentQuizDTO.builder()
                            .id(quiz.getId())
                            .title(quiz.getTitle())
                            .description(quiz.getDescription())
                            .categoryName(quiz.getCategory().getName())
                            .durationMinutes(quiz.getDurationMinutes())
                            .totalMarks(quiz.getTotalMarks())
                            .attempted(attempt != null)
                            .attemptStatus(attempt != null ? attempt.getStatus().name() : "NOT_ATTEMPTED")
                            .score(attempt != null ? attempt.getScore() : null)
                            .attemptId(attempt != null ? attempt.getId() : null)
                            .build();
                }).toList();
    }

    // ───────────────────────────────
    // Quiz Detail (Safe for unattempted)
    // ───────────────────────────────
    @Transactional(readOnly = true)
    public QuizDetailDTO getQuizDetail(Long id) {
        var quiz = quizRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + id));

        var questionDTOs = questionRepo.findByQuizIdOrderByPositionAsc(id).stream().map(q -> {
            var optionDTOs = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId()).stream()
                    .map(o -> OptionDTO.builder()
                            .id(o.getId())
                            .text(o.getText())
                            .position(o.getPosition())
                            .build())
                    .toList();

            return QuestionDTO.builder()
                    .id(q.getId())
                    .text(q.getText())
                    .type(q.getType().name())
                    .marks(q.getMarks())
                    .position(q.getPosition())
                    .options(optionDTOs)
                    .build();
        }).toList();

        return QuizDetailDTO.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .categoryId(quiz.getCategory().getId())
                .categoryName(quiz.getCategory().getName())
                .published(quiz.isPublished())
                .durationMinutes(quiz.getDurationMinutes())
                .totalMarks(quiz.getTotalMarks())
                .questions(questionDTOs)
                .build();
    }

    // ───────────────────────────────
    // Quiz Detail WITH Answers (Attempted)
    // ───────────────────────────────
    @Transactional(readOnly = true)
    public QuizDetailDTO getQuizDetailWithAnswers(Long attemptId, String studentEmail) {
        log.debug("Fetching attempt details for id={} by student={}", attemptId, studentEmail);

        var student = userRepo.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentEmail));

        var attempt = attemptRepo.findById(attemptId)
                .orElseThrow(() -> new EntityNotFoundException("Attempt not found: " + attemptId));

        if (!attempt.getUser().getId().equals(student.getId())) {
            throw new SecurityException("Unauthorized access: Attempt does not belong to the logged-in student.");
        }

        var quiz = attempt.getQuiz();
        var answers = attemptAnswerRepo.findByAttemptId(attemptId);

        // Map<QuestionId, Set<OptionPosition>>
        Map<Long, Set<Integer>> selectedAnswerPositions = answers.stream()
                .collect(Collectors.toMap(
                        aa -> aa.getQuestion().getId(),
                        aa -> aa.getSelectedOptions().stream()
                                .map(QuestionOption::getPosition)
                                .collect(Collectors.toSet())
                ));

        var questionDTOs = questionRepo.findByQuizIdOrderByPositionAsc(quiz.getId()).stream()
                .map(q -> {
                    var optionDTOs = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId()).stream()
                            .map(o -> OptionDTO.builder()
                                    .id(o.getId())
                                    .text(o.getText())
                                    .position(o.getPosition())
                                    .correct(o.isCorrect())
                                    .build())
                            .toList();

                    List<Integer> correctAnswerPositions = optionDTOs.stream()
                            .filter(OptionDTO::getCorrect)
                            .map(OptionDTO::getPosition)
                            .sorted()
                            .toList();

                    List<Integer> studentSelectedPositions = new ArrayList<>(
                            selectedAnswerPositions.getOrDefault(q.getId(), Set.of())
                    );

                    return QuestionDTO.builder()
                            .id(q.getId())
                            .text(q.getText())
                            .type(q.getType().name())
                            .marks(q.getMarks())
                            .position(q.getPosition())
                            .options(optionDTOs)
                            .correctAnswerPositions(correctAnswerPositions)
                            .selectedAnswerPositions(studentSelectedPositions)
                            .build();
                })
                .toList();

        return QuizDetailDTO.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .categoryId(quiz.getCategory().getId())
                .categoryName(quiz.getCategory().getName())
                .published(quiz.isPublished())
                .durationMinutes(quiz.getDurationMinutes())
                .totalMarks(quiz.getTotalMarks())
                .questions(questionDTOs)
                .build();
    }
}
